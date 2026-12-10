package com.rabis.yakamoz.data.remote

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.rabis.yakamoz.domain.model.DayCounters
import com.rabis.yakamoz.domain.model.PointLimits
import com.rabis.yakamoz.data.mapper.readStreak
import com.rabis.yakamoz.domain.model.SessionOutcome
import com.rabis.yakamoz.domain.usecase.SessionPointsRules
import com.rabis.yakamoz.domain.usecase.StreakRules
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

// Puan kazandıran transaction'lar. Her biri önce profili (ve gerekirse görevi) sunucudan okur, sonra iki dokümanı birlikte yazar.
// Alan adları ve değerler firestore.rules içindeki isSessionStart, isSessionClose, isTaskReward ve sessions kurallarıyla
// birebir uyumlu olmalı. Hataları yakalamaz, yakalama işi repository'nindir.
// Okuma maliyeti: her transaction'da okunan doküman başına 1 (seans 1, görev 2) ve kuralların get/getAfter çağrıları.
@Singleton
class FirestorePointsDataSource @Inject constructor(
    // Hilt'in verdiği Firestore nesnesi
    private val firestore: FirebaseFirestore
) {

    // Yeni seans için kimlik üretir (okuma ve yazma yapmaz). Transaction tekrar denense de aynı kimlik kullanılır.
    fun newSessionId(uid: String): String = sessions(uid).document().id

    // Seansı açmayı dener: profilde açık seans yoksa seansı ve profildeki openSession alanını birlikte yazar.
    suspend fun tryOpenSession(uid: String, sessionId: String, plannedMinutes: Int, taskId: String?): OpenOutcome {
        // Profilin adresi
        val userReference = user(uid)
        // Seansın adresi
        val sessionReference = sessions(uid).document(sessionId)
        // Transaction: okuma ve yazmalar bir bütündür
        return firestore.runTransaction { transaction ->
            // Profili sunucudan oku
            val profile = transaction.get(userReference)
            // Kapatılamamış eski bir seans varsa yazma, önce o kapatılmalı
            val open = profile.getString(FIELD_OPEN_SESSION)
            // Açık seans var mı
            if (open != null) return@runTransaction OpenOutcome.Stale(open)
            // Seans dokümanı (kuraldaki 6 alan)
            transaction.set(
                // Seans adresi
                sessionReference,
                // Alanlar
                mapOf(
                    // Planlanan süre (dakika)
                    FIELD_PLANNED_MINUTES to plannedMinutes.toLong(),
                    // Başlangıç sunucu saatiyle
                    FIELD_STARTED_AT to FieldValue.serverTimestamp(),
                    // Henüz bitmedi
                    FIELD_ENDED_AT to null,
                    // Henüz puan yok
                    FIELD_POINTS to 0L,
                    // Henüz sonuç yok
                    FIELD_OUTCOME to null,
                    // Üzerinde çalışılan görev
                    FIELD_TASK_ID to taskId
                )
            )
            // Profil bu seansı göstersin
            transaction.update(userReference, FIELD_OPEN_SESSION, sessionId)
            // Açıldı
            OpenOutcome.Opened
        }.await()
    }

    // Açık seansı kapatır ve puanı ekler. day: işlemin Türkiye günü (kuraldaki today() ile aynı olmalı).
    suspend fun closeSession(
        // Kullanıcı
        uid: String,
        // Seans
        sessionId: String,
        // Sonuç
        outcome: SessionOutcome,
        // Hak edilen puan
        earnedPoints: Int,
        // Seans açıldığından beri geçen süre
        sinceOpenMillis: Long,
        // Gün numarası
        day: Long
    ): CloseOutcome {
        // Profilin adresi
        val userReference = user(uid)
        // Seansın adresi
        val sessionReference = sessions(uid).document(sessionId)
        // Transaction
        return firestore.runTransaction { transaction ->
            // Profili sunucudan oku
            val profile = transaction.get(userReference)
            // Bu seans artık açık değilse (zaten kapatıldıysa) bir şey yazma
            if (profile.getString(FIELD_OPEN_SESSION) != sessionId) return@runTransaction CloseOutcome.NotOpen
            // Bugünün sayaçları
            val counters = profile.dayCounters().on(day)
            // Tavandan önceki üst sınır (hak edilen ve geçen süre)
            val beforeCap = SessionPointsRules.awardedPoints(earnedPoints, sinceOpenMillis, counters.copy(focusPoints = 0))
            // Verilecek puan
            val points = SessionPointsRules.awardedPoints(earnedPoints, sinceOpenMillis, counters)
            // Seansı kapat
            transaction.update(
                // Seans adresi
                sessionReference,
                // Alanlar
                mapOf(
                    // Bitiş sunucu saatiyle
                    FIELD_ENDED_AT to FieldValue.serverTimestamp(),
                    // Puan
                    FIELD_POINTS to points.toLong(),
                    // Sonuç
                    FIELD_OUTCOME to outcome.name
                )
            )
            // Profilde yazılacak alanlar (üç sayaç da her zaman yazılır, kural hepsini bekler)
            val profileUpdate = mutableMapOf<String, Any?>(
                // Açık seans kalmadı
                FIELD_OPEN_SESSION to null,
                // Toplam puan tam bu seansın puanı kadar artar
                FIELD_TOTAL_POINTS to profile.number(FIELD_TOTAL_POINTS, 0L) + points,
                // Gün
                FIELD_POINTS_DAY to day,
                // Günün odak puanı
                FIELD_DAY_FOCUS_POINTS to (counters.focusPoints + points).toLong(),
                // Günün görev puanı (değişmez, yeni günse 0)
                FIELD_DAY_TASK_POINTS to counters.taskPoints.toLong()
            )
            // Seans puan kazandırdıysa bugün seride sayılır (puansız seans seriye dokunmaz, kural da buna izin vermez)
            if (points > 0) {
                // Serinin yeni hali (aynı gün değişmez, dün sayıldıysa uzar, değilse 1'den başlar)
                val streak = StreakRules.afterScoringFocus(current = profile.readStreak(), today = day)
                // Serinin uzunluğu
                profileUpdate[FirestoreProfileDataSource.FIELD_STREAK_DAYS] = streak.days.toLong()
                // Serinin son sayılan günü (bugün)
                profileUpdate[FirestoreProfileDataSource.FIELD_STREAK_LAST_DAY] = day
            }
            // Profili güncelle
            transaction.update(userReference, profileUpdate)
            // Kapandı
            CloseOutcome.Closed(points = points, cappedByDay = points < beforeCap)
        }.await()
    }

    // Görevi tamamlar ve ilk kez tamamlanıyorsa 5 puan verir. Şartlar tutmazsa hiçbir şey yazmaz.
    suspend fun completeTaskWithReward(uid: String, containerId: String, itemId: String, day: Long): Boolean {
        // Profilin adresi
        val userReference = user(uid)
        // Görevin adresi
        val itemReference = firestore.collection(FirestoreContainerDataSource.CONTAINERS).document(containerId)
            // Ögeler alt koleksiyonu
            .collection(FirestoreContainerDataSource.ITEMS).document(itemId)
        // Transaction
        return firestore.runTransaction { transaction ->
            // Görevi sunucudan oku (transaction'da tüm okumalar yazmalardan önce)
            val item = transaction.get(itemReference)
            // Profili sunucudan oku
            val profile = transaction.get(userReference)
            // Bugünün sayaçları
            val counters = profile.dayCounters().on(day)
            // Puan alabilir mi
            val eligible = item.exists()
                // Görev olmalı
                && item.getString(FirestoreContainerDataSource.FIELD_TYPE) == FirestoreContainerDataSource.TYPE_TASK
                // Kendi görevi
                && item.getString(FirestoreContainerDataSource.FIELD_OWNER_ID) == uid
                // Henüz yapılmamış
                && item.getBoolean(FirestoreContainerDataSource.FIELD_DONE) == false
                // Daha önce puan almamış
                && item.getBoolean(FIELD_POINTS_AWARDED) != true
                // Günlük görev tavanı dolmamış
                && counters.taskPoints + PointLimits.TASK_REWARD <= PointLimits.DAILY_TASK_CAP
            // Alamıyorsa hiçbir şey yazma
            if (!eligible) return@runTransaction false
            // Görevi tamamla ve puan alındı diye işaretle
            transaction.update(
                // Görev adresi
                itemReference,
                // Alanlar
                mapOf(
                    // Tamamlandı
                    FirestoreContainerDataSource.FIELD_DONE to true,
                    // Tamamlanma sunucu saatiyle
                    FirestoreContainerDataSource.FIELD_DONE_AT to FieldValue.serverTimestamp(),
                    // Güncelleme sunucu saatiyle
                    FirestoreContainerDataSource.FIELD_UPDATED_AT to FieldValue.serverTimestamp(),
                    // Bir daha puan vermez
                    FIELD_POINTS_AWARDED to true
                )
            )
            // Profile 5 puan ekle
            transaction.update(
                // Profil adresi
                userReference,
                // Alanlar
                mapOf(
                    // Toplam puan
                    FIELD_TOTAL_POINTS to profile.number(FIELD_TOTAL_POINTS, 0L) + PointLimits.TASK_REWARD,
                    // Gün
                    FIELD_POINTS_DAY to day,
                    // Günün odak puanı (değişmez, yeni günse 0)
                    FIELD_DAY_FOCUS_POINTS to counters.focusPoints.toLong(),
                    // Günün görev puanı
                    FIELD_DAY_TASK_POINTS to (counters.taskPoints + PointLimits.TASK_REWARD).toLong(),
                    // Puan veren görev (kural bu görevi bulup kontrol eder)
                    FIELD_LAST_TASK_REWARD to mapOf(REWARD_CONTAINER_ID to containerId, REWARD_ITEM_ID to itemId)
                )
            )
            // Verildi
            true
        }.await()
    }

    // Profildeki günlük sayaçlar (alan yoksa veya bozuksa sıfır)
    private fun DocumentSnapshot.dayCounters(): DayCounters = DayCounters(
        // Gün
        day = number(FIELD_POINTS_DAY, -1L),
        // Odak puanı
        focusPoints = number(FIELD_DAY_FOCUS_POINTS, 0L).toInt(),
        // Görev puanı
        taskPoints = number(FIELD_DAY_TASK_POINTS, 0L).toInt()
    )

    // Sayı alanını okur; yoksa veya sayı değilse varsayılanı döner
    private fun DocumentSnapshot.number(field: String, default: Long): Long = (get(field) as? Number)?.toLong() ?: default

    // Profilin adresi
    private fun user(uid: String) = firestore.collection(FirestoreProfileDataSource.USERS).document(uid)

    // Kullanıcının seans koleksiyonu
    private fun sessions(uid: String) = user(uid).collection(SESSIONS)

    // Alan adları
    private companion object {
        // Seans koleksiyonu
        const val SESSIONS = "sessions"
        // Profildeki açık seans
        const val FIELD_OPEN_SESSION = "openSession"
        // Profildeki toplam puan
        const val FIELD_TOTAL_POINTS = FirestoreProfileDataSource.FIELD_TOTAL_POINTS
        // Profildeki gün numarası
        const val FIELD_POINTS_DAY = "pointsDay"
        // Profildeki günün odak puanı
        const val FIELD_DAY_FOCUS_POINTS = "dayFocusPoints"
        // Profildeki günün görev puanı
        const val FIELD_DAY_TASK_POINTS = "dayTaskPoints"
        // Profildeki son puan veren görev
        const val FIELD_LAST_TASK_REWARD = "lastTaskReward"
        // Son puan veren görevin konteyneri
        const val REWARD_CONTAINER_ID = "containerId"
        // Son puan veren görevin kimliği
        const val REWARD_ITEM_ID = "itemId"
        // Görevdeki puan alındı alanı
        const val FIELD_POINTS_AWARDED = "pointsAwarded"
        // Seanstaki planlanan süre
        const val FIELD_PLANNED_MINUTES = "plannedMinutes"
        // Seanstaki başlangıç
        const val FIELD_STARTED_AT = "startedAt"
        // Seanstaki bitiş
        const val FIELD_ENDED_AT = "endedAt"
        // Seanstaki puan
        const val FIELD_POINTS = "points"
        // Seanstaki sonuç
        const val FIELD_OUTCOME = "outcome"
        // Seanstaki görev
        const val FIELD_TASK_ID = "taskId"
    }
}

// Seans açma denemesinin sonucu
sealed interface OpenOutcome {
    // Açıldı
    data object Opened : OpenOutcome

    // Kapatılamamış eski bir seans var, önce o kapatılmalı
    data class Stale(val sessionId: String) : OpenOutcome
}

// Seans kapatma denemesinin sonucu
sealed interface CloseOutcome {
    // Kapandı
    data class Closed(val points: Int, val cappedByDay: Boolean) : CloseOutcome

    // Seans açık değildi
    data object NotOpen : CloseOutcome
}
