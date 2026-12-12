package com.rabis.yakamoz.data.repository

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestoreException
import com.rabis.yakamoz.data.mapper.toBoardEvent
import com.rabis.yakamoz.data.mapper.toBoardReminder
import com.rabis.yakamoz.data.mapper.toBoardTodo
import com.rabis.yakamoz.data.remote.FirestoreBoardDataSource
import com.rabis.yakamoz.domain.model.BoardContent
import com.rabis.yakamoz.domain.model.BoardEvent
import com.rabis.yakamoz.domain.model.BoardLimits
import com.rabis.yakamoz.domain.model.BoardReminder
import com.rabis.yakamoz.domain.model.BoardResult
import com.rabis.yakamoz.domain.model.BoardState
import com.rabis.yakamoz.domain.model.BoardTodo
import com.rabis.yakamoz.domain.model.Rsvp
import com.rabis.yakamoz.domain.model.TodoCompletion
import com.rabis.yakamoz.domain.repository.BoardRepository
import com.rabis.yakamoz.domain.repository.PointsRepository
import com.rabis.yakamoz.domain.repository.TaskRewardResult
import com.rabis.yakamoz.domain.usecase.BoardTodoRules
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withTimeout
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

// Pano repository'sinin Firestore'lu uygulaması. Her yazma süre sınırıyla beklenir: internet yoksa yazma telefonda
// sırada kalır ve internet gelince gönderilir, ekrana "internet yok" denir (puanlı tamamlama hariç, o sıraya alınmaz).
@Singleton
class BoardRepositoryImpl @Inject constructor(
    // Firestore pano işlemleri
    private val dataSource: FirestoreBoardDataSource,
    // Puanlı tamamlama
    private val pointsRepository: PointsRepository
) : BoardRepository {

    // Pano: dört sorgu birlikte dinlenir
    override fun observeBoard(roomId: String, nowMillis: Long): Flow<BoardState> = combine(
        // Yapılmamış görevler
        dataSource.listenOpenTodos(roomId),
        // Son 7 günde tamamlananlar
        dataSource.listenDoneTodos(roomId, nowMillis - TimeUnit.DAYS.toMillis(BoardLimits.DONE_WINDOW_DAYS)),
        // Son 24 saatten sonraki etkinlikler
        dataSource.listenEvents(roomId, nowMillis - TimeUnit.HOURS.toMillis(BoardLimits.EVENT_PAST_HOURS)),
        // Hatırlatmalar
        dataSource.listenReminders(roomId)
    ) { open, done, events, reminders ->
        // Hata veren ilk sorgu
        val failure = listOf(open, done, events, reminders).firstNotNullOfOrNull { it.exceptionOrNull() }
        // Hata varsa
        if (failure != null) {
            // Günlüğe yaz (index eksikse linki burada görünür)
            Log.w(TAG, "Board listen failed", failure)
            // Okunamadı
            BoardState.Failed
        } else {
            // Hepsi hazır
            BoardState.Ready(
                // İçerik
                BoardContent(
                    // Yapılmamışlar, eskiden yeniye
                    openTodos = open.getOrThrow().mapNotNull { it.toBoardTodo() }.filter { !it.done }.sortedBy { it.createdAtMillis ?: Long.MAX_VALUE },
                    // Tamamlananlar, yeniden eskiye
                    doneTodos = done.getOrThrow().mapNotNull { it.toBoardTodo() }.filter { it.done }.sortedByDescending { it.doneAtMillis ?: 0L },
                    // Etkinlikler, yakın olan önce
                    events = events.getOrThrow().mapNotNull { it.toBoardEvent() }.sortedBy { it.startsAtMillis },
                    // Hatırlatmalar: tarihli olanlar tarih sırasıyla önce, sonra tarihsizler eklenme sırasıyla
                    reminders = reminders.getOrThrow().mapNotNull { it.toBoardReminder() }
                        // Sıralama
                        .sortedWith(compareBy<BoardReminder, java.time.LocalDate?>(nullsLast(naturalOrder())) { it.date }.thenBy { it.createdAtMillis ?: Long.MAX_VALUE })
                )
            )
        }
    }
        // İlk sonuç gelene kadar yükleniyor
        .onStart { emit(BoardState.Loading) }
        // Aynı durum tekrar gelmesin
        .distinctUntilChanged()

    // Görev ekle
    override suspend fun addTodo(uid: String, roomId: String, title: String): BoardResult = write { dataSource.addTodo(roomId, uid, title) }

    // Görev düzenle
    override suspend fun editTodo(roomId: String, todoId: String, title: String): BoardResult = write { dataSource.editTodo(roomId, todoId, title) }

    // Görev tamamla
    override suspend fun completeTodo(uid: String, roomId: String, todo: BoardTodo): TodoCompletion {
        // Puan şartları tutuyorsa önce puanlı transaction denenir
        if (BoardTodoRules.canEarnPoints(todo, uid, System.currentTimeMillis())) {
            // Puanlı deneme
            val reward = pointsRepository.completeBoardTodoWithReward(uid, roomId, todo.id)
            // Puan verildiyse görev de tamamlandı
            if (reward == TaskRewardResult.REWARDED) return TodoCompletion(BoardResult.SUCCESS, rewarded = true)
        }
        // Puansız tamamlama (puan hakkı yanmaz, şartlar sonra da tutmaz çünkü görev tamamlanmış olur)
        return TodoCompletion(write { dataSource.setTodoDone(roomId, todo.id, uid, done = true) }, rewarded = false)
    }

    // Geri al
    override suspend fun undoTodo(uid: String, roomId: String, todoId: String): BoardResult =
        // Puansız geri alma
        write { dataSource.setTodoDone(roomId, todoId, uid, done = false) }

    // Görev sil
    override suspend fun deleteTodo(roomId: String, todoId: String): BoardResult = write { dataSource.deleteTodo(roomId, todoId) }

    // Etkinlik ekle
    override suspend fun addEvent(uid: String, roomId: String, title: String, place: String, note: String, startsAtMillis: Long): BoardResult =
        // Yazma
        write { dataSource.addEvent(roomId, uid, title, place, note, startsAtMillis) }

    // Etkinlik düzenle
    override suspend fun editEvent(roomId: String, eventId: String, title: String, place: String, note: String, startsAtMillis: Long): BoardResult =
        // Yazma
        write { dataSource.editEvent(roomId, eventId, title, place, note, startsAtMillis) }

    // Etkinlik sil
    override suspend fun deleteEvent(roomId: String, eventId: String): BoardResult = write { dataSource.deleteEvent(roomId, eventId) }

    // Katılım cevabı
    override suspend fun setRsvp(uid: String, roomId: String, eventId: String, rsvp: Rsvp): BoardResult =
        // Yazma
        write { dataSource.setRsvp(roomId, eventId, uid, rsvp.name) }

    // Hatırlatma ekle
    override suspend fun addReminder(uid: String, roomId: String, text: String, date: java.time.LocalDate?): BoardResult =
        // Yazma (tarih "2026-12-20" biçiminde)
        write { dataSource.addReminder(roomId, uid, text, date?.toString()) }

    // Hatırlatma düzenle
    override suspend fun editReminder(roomId: String, reminderId: String, text: String, date: java.time.LocalDate?): BoardResult =
        // Yazma
        write { dataSource.editReminder(roomId, reminderId, text, date?.toString()) }

    // Hatırlatma sil
    override suspend fun deleteReminder(roomId: String, reminderId: String): BoardResult = write { dataSource.deleteReminder(roomId, reminderId) }

    // Alarm kaynakları
    override suspend fun fetchAlarmSources(roomId: String, nowMillis: Long): Pair<List<BoardEvent>, List<BoardReminder>>? = try {
        // Süre sınırıyla oku
        withTimeout(TIMEOUT_MILLIS) {
            // Etkinlikler ve hatırlatmalar
            dataSource.fetchUpcomingEvents(roomId, nowMillis).mapNotNull { it.toBoardEvent() } to
                // Hatırlatmalar
                dataSource.fetchReminders(roomId).mapNotNull { it.toBoardReminder() }
        }
    } catch (error: TimeoutCancellationException) {
        // Zaman aşımı
        null
    } catch (error: CancellationException) {
        // İptal: yay
        throw error
    } catch (error: Exception) {
        // Okunamadı
        Log.w(TAG, "Board alarm fetch failed", error)
        // Yok
        null
    }

    // Bir yazmayı süre sınırıyla dener ve sonucu çevirir
    private suspend fun write(block: suspend () -> Unit): BoardResult = try {
        // Bekle
        withTimeout(TIMEOUT_MILLIS) { block() }
        // Yapıldı
        BoardResult.SUCCESS
    } catch (error: TimeoutCancellationException) {
        // İnternet yok: yazma telefonda sırada
        BoardResult.NETWORK
    } catch (error: CancellationException) {
        // İptal: yay
        throw error
    } catch (error: FirebaseFirestoreException) {
        // Günlüğe yaz
        Log.w(TAG, "Board write failed", error)
        // Ağ hatası mı
        if (error.code == FirebaseFirestoreException.Code.UNAVAILABLE) BoardResult.NETWORK else BoardResult.FAILED
    } catch (error: Exception) {
        // Günlüğe yaz
        Log.w(TAG, "Board write failed", error)
        // Diğer
        BoardResult.FAILED
    }

    // Sabitler
    private companion object {
        // Logcat etiketi
        const val TAG = "BoardRepository"
        // Bir işlem için en uzun bekleme
        const val TIMEOUT_MILLIS = 15_000L
    }
}
