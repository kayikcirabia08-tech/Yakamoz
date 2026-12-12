package com.rabis.yakamoz.domain.repository

import com.rabis.yakamoz.domain.model.BoardEvent
import com.rabis.yakamoz.domain.model.BoardReminder
import com.rabis.yakamoz.domain.model.BoardResult
import com.rabis.yakamoz.domain.model.BoardState
import com.rabis.yakamoz.domain.model.BoardTodo
import com.rabis.yakamoz.domain.model.Rsvp
import com.rabis.yakamoz.domain.model.TodoCompletion
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

// Ortak odanın panosu: ortak yapılacaklar, etkinlikler ve hatırlatmalar. Kişisel görevlerden tamamen ayrıdır.
interface BoardRepository {

    // Panoyu canlı dinler (sadece pano ekranı açıkken). Okuma: açılışta doküman sayısı kadar, sonra değişen başına 1.
    fun observeBoard(roomId: String, nowMillis: Long): Flow<BoardState>

    // Görev ekler
    suspend fun addTodo(uid: String, roomId: String, title: String): BoardResult

    // Görevin başlığını değiştirir (ekleyen veya kurucu)
    suspend fun editTodo(roomId: String, todoId: String, title: String): BoardResult

    // Görevi tamamlar: puan şartları tutuyorsa 5 puanla, tutmuyorsa puansız
    suspend fun completeTodo(uid: String, roomId: String, todo: BoardTodo): TodoCompletion

    // Tamamlanmış görevi geri alır (tamamlayan, ekleyen veya kurucu; puan geri alınmaz)
    suspend fun undoTodo(uid: String, roomId: String, todoId: String): BoardResult

    // Görevi siler (ekleyen veya kurucu)
    suspend fun deleteTodo(roomId: String, todoId: String): BoardResult

    // Etkinlik ekler
    suspend fun addEvent(uid: String, roomId: String, title: String, place: String, note: String, startsAtMillis: Long): BoardResult

    // Etkinliği düzenler (ekleyen veya kurucu)
    suspend fun editEvent(roomId: String, eventId: String, title: String, place: String, note: String, startsAtMillis: Long): BoardResult

    // Etkinliği siler (ekleyen veya kurucu)
    suspend fun deleteEvent(roomId: String, eventId: String): BoardResult

    // Kullanıcının katılım cevabını yazar
    suspend fun setRsvp(uid: String, roomId: String, eventId: String, rsvp: Rsvp): BoardResult

    // Hatırlatma ekler
    suspend fun addReminder(uid: String, roomId: String, text: String, date: LocalDate?): BoardResult

    // Hatırlatmayı düzenler (ekleyen veya kurucu)
    suspend fun editReminder(roomId: String, reminderId: String, text: String, date: LocalDate?): BoardResult

    // Hatırlatmayı siler (ekleyen veya kurucu)
    suspend fun deleteReminder(roomId: String, reminderId: String): BoardResult

    // Alarm senkronu: odanın gelecekteki etkinliklerini ve hatırlatmalarını sunucudan bir kez okur (okunamazsa null)
    suspend fun fetchAlarmSources(roomId: String, nowMillis: Long): Pair<List<BoardEvent>, List<BoardReminder>>?
}
