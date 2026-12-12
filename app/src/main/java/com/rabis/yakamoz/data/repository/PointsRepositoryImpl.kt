package com.rabis.yakamoz.data.repository

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestoreException
import com.rabis.yakamoz.data.remote.CloseOutcome
import com.rabis.yakamoz.data.remote.FirestorePointsDataSource
import com.rabis.yakamoz.data.remote.OpenOutcome
import com.rabis.yakamoz.domain.model.FocusSpan
import com.rabis.yakamoz.domain.model.PointLimits
import com.rabis.yakamoz.domain.model.SessionOutcome
import com.rabis.yakamoz.domain.repository.PointsRepository
import com.rabis.yakamoz.domain.repository.SessionCloseResult
import com.rabis.yakamoz.domain.repository.TaskRewardResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import javax.inject.Singleton

// PointsRepository'nin gerçek uygulaması.
// Gün numarası telefonun saatinden tahmin edilir. Kural günü sunucu saatinden hesapladığı için tahmin gece yarısına
// çok yakınsa (veya telefonun saati yanlışsa) tutmayabilir ve kural yazmayı reddeder; o zaman komşu günlerle bir kez daha
// denenir. Reddedilen transaction hiçbir şey yazmaz, bu yüzden tekrar denemek güvenlidir.
@Singleton
class PointsRepositoryImpl @Inject constructor(
    // Firestore transaction'ları
    private val dataSource: FirestorePointsDataSource
) : PointsRepository {

    // Seansı açar (gerekirse önce eski seansı puansız kapatır)
    override suspend fun openSession(uid: String, plannedMinutes: Int, taskId: String?): String? = safely(default = null) {
        // Yeni seansın kimliği
        val sessionId = dataSource.newSessionId(uid)
        // İlk deneme
        when (val first = dataSource.tryOpenSession(uid, sessionId, plannedMinutes, taskId)) {
            // Açıldı
            OpenOutcome.Opened -> sessionId
            // Eski bir seans açık kalmış
            is OpenOutcome.Stale -> {
                // Önce onu puansız kapat
                withDayRetry { day, _ -> dataSource.closeSession(uid, first.sessionId, SessionOutcome.ABANDONED, 0, 0L, day) }
                // Sonra tekrar dene; yine açılamazsa vazgeç
                if (dataSource.tryOpenSession(uid, sessionId, plannedMinutes, taskId) == OpenOutcome.Opened) sessionId else null
            }
        }
    }

    // Seansı kapatır ve puanı ekler
    override suspend fun closeSession(
        // Kullanıcı
        uid: String,
        // Seans
        sessionId: String,
        // Sonuç
        outcome: SessionOutcome,
        // Hak edilen puan
        earnedPoints: Int,
        // Açıldığından beri geçen süre
        sinceOpenMillis: Long
    ): SessionCloseResult = safely(default = SessionCloseResult.Failed) {
        // Günü tahmin ederek kapat
        // Şu an (telefon saati)
        val now = System.currentTimeMillis()
        // Ateşböceği adayı: puan beklenen seansta ortak odalardaki üyelerden önbellekle bulunur (okuma yok)
        val firefly = if (earnedPoints > 0) dataSource.findFireflyCandidate(uid, FocusSpan(now - sinceOpenMillis, now), now) else null
        // Kapat. Saate bağlı unvanlar ve Ateşböceği ilk turlarda denenir; kural reddederse ikinci turda bunlar olmadan yazılır.
        when (val result = withDayRetry { day, clockTitles ->
            // Kapatma denemesi
            dataSource.closeSession(uid, sessionId, outcome, earnedPoints, sinceOpenMillis, day, clockTitles, firefly.takeIf { clockTitles })
        }) {
            // Kapandı
            is CloseOutcome.Closed -> SessionCloseResult.Closed(points = result.points, cappedByDay = result.cappedByDay)
            // Zaten kapalıydı
            CloseOutcome.NotOpen -> SessionCloseResult.AlreadyClosed
        }
    }

    // Görevi puanla tamamlamayı dener
    override suspend fun completeTaskWithReward(uid: String, containerId: String, itemId: String): TaskRewardResult =
        // Hata olursa FAILED
        safely(default = TaskRewardResult.FAILED) {
            // Günü tahmin ederek dene
            val rewarded = withDayRetry { day, clockTitles -> dataSource.completeTaskWithReward(uid, containerId, itemId, day, clockTitles) }
            // Sonuç
            if (rewarded) TaskRewardResult.REWARDED else TaskRewardResult.NOT_ELIGIBLE
        }

    // Pano görevini puanla tamamlamayı dener
    override suspend fun completeBoardTodoWithReward(uid: String, roomId: String, todoId: String): TaskRewardResult =
        // Hata olursa FAILED
        safely(default = TaskRewardResult.FAILED) {
            // Günü tahmin ederek dene
            val rewarded = withDayRetry { day, clockTitles -> dataSource.completeBoardTodoWithReward(uid, roomId, todoId, day, clockTitles) }
            // Sonuç
            if (rewarded) TaskRewardResult.REWARDED else TaskRewardResult.NOT_ELIGIBLE
        }

    // İşlemi telefonun saatine göre bugünle dener; kural reddederse dün ve yarınla birer kez daha dener.
    // Hepsi reddedilirse telefon saatine bağlı unvanlar (Çınar, Yılbaşı Kuşu) olmadan bir tur daha dener,
    // böylece saati yanlış bir telefonda bu unvanlar yüzünden puan kaybedilmez.
    private suspend fun <T> withDayRetry(block: suspend (day: Long, clockTitles: Boolean) -> T): T {
        // Telefonun saatine göre bugün
        val today = PointLimits.dayIndex(System.currentTimeMillis())
        // Denenecek günler: önce bugün, sonra gece yarısına göre komşular
        val candidates = listOf(today, today - 1, today + 1)
        // Son hata
        var lastError: FirebaseFirestoreException? = null
        // Önce saate bağlı unvanlarla, sonra onlarsız
        for (clockTitles in listOf(true, false)) for (day in candidates) {
            // Dene
            try {
                // Başarılıysa sonucu döndür
                return block(day, clockTitles)
            } catch (e: FirebaseFirestoreException) {
                // Sadece kural reddi tekrar denenir, diğer hatalar (ör. internet yok) hemen yukarı gider
                if (e.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) throw e
                // Hatayı sakla
                lastError = e
            }
        }
        // Hiçbiri olmadı
        throw lastError ?: IllegalStateException("no day candidate")
    }

    // İşlemi süre sınırıyla çalıştırır; hata veya zaman aşımında varsayılanı döner ve Logcat'e yazar
    private suspend fun <T> safely(default: T, block: suspend () -> T): T = try {
        // En fazla TIMEOUT_MILLIS bekle (sunucuya ulaşılamıyorsa kullanıcı sonsuza kadar beklemesin)
        withTimeout(TIMEOUT_MILLIS) { block() }
    } catch (e: CancellationException) {
        // Zaman aşımı da bir iptal türüdür: çağıran hâlâ çalışıyorsa varsayılanı döndür, gerçekten iptal edildiyse ilet
        if (e is TimeoutCancellationException) default.also { Log.w(TAG, "Points write timed out") } else throw e
    } catch (e: Exception) {
        // İnternet yok, kural reddi veya başka bir hata
        Log.w(TAG, "Points write failed", e)
        // Varsayılan
        default
    }

    // Sabitler
    private companion object {
        // Logcat etiketi
        const val TAG = "PointsRepository"
        // Bir puan işlemi için en uzun bekleme (milisaniye)
        const val TIMEOUT_MILLIS = 15_000L
    }
}
