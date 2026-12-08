package com.rabis.yakamoz.domain.model

// Puan sisteminin sabitleri. firestore.rules içindeki dailyFocusCap, dailyTaskCap ve taskReward ile birebir aynı olmalı.
object PointLimits {
    // Günlük odak puanı tavanı (10 saat)
    const val DAILY_FOCUS_CAP = 600

    // Günlük görev puanı tavanı (10 görev)
    const val DAILY_TASK_CAP = 50

    // Görev başına puan
    const val TASK_REWARD = 5

    // Erken bitirilen seansın puan alması için gereken en az süre (dakika)
    const val EARLY_MIN_MINUTES = 10

    // Türkiye saatinin UTC'den farkı (UTC+3, 2016'dan beri yaz saati yok). Kuraldaki today() ile aynı.
    const val TURKEY_OFFSET_MILLIS = 3 * 60 * 60 * 1000L

    // Bir günün milisaniye karşılığı
    const val DAY_MILLIS = 24 * 60 * 60 * 1000L

    // Verilen anın Türkiye saatine göre gün numarası (1970-01-01'den beri geçen gün)
    fun dayIndex(epochMillis: Long): Long = Math.floorDiv(epochMillis + TURKEY_OFFSET_MILLIS, DAY_MILLIS)
}

// Bir odak seansının nasıl kapandığı. Firestore'a adıyla yazılır, kurallardaki listeyle aynı olmalı.
enum class SessionOutcome {
    // Süre doldu ve "Evet, çalıştım" dendi
    COMPLETED,

    // Bitir ile erken bitirildi
    EARLY,

    // Süre doldu ama "Pek sayılmaz" dendi
    NOT_WORKED,

    // Kapatılamadan kaldı (ör. bitişte internet yoktu), sonradan puansız kapatıldı
    ABANDONED
}

// Profildeki günlük puan sayaçları (Türkiye gününe göre)
data class DayCounters(
    // Sayaçların ait olduğu gün numarası (yoksa -1)
    val day: Long,
    // O günün odak puanı
    val focusPoints: Int,
    // O günün görev puanı
    val taskPoints: Int
) {
    // Verilen güne göre sayaçlar: gün değiştiyse ikisi de sıfırdan başlar
    fun on(today: Long): DayCounters = if (day == today) this else DayCounters(day = today, focusPoints = 0, taskPoints = 0)
}

// Odak bitince ekranda gösterilecek puan bilgisi
sealed interface PointsFeedback {
    // Her bilginin kendine ait kimliği (aynı puan iki kez gelse de ayrı gösterilsin)
    val id: Long

    // Puan kazanıldı ("+25 puan"). capped: günlük tavana takıldı.
    data class Awarded(override val id: Long, val points: Int, val capped: Boolean) : PointsFeedback

    // Günlük tavan dolu, bu seans puan almadı
    data class DailyCapReached(override val id: Long) : PointsFeedback

    // Erken bitirilen seans 10 dakikadan kısaydı
    data class TooShort(override val id: Long) : PointsFeedback

    // Bitişte internet yoktu, bu seans puan alamadı
    data class Offline(override val id: Long) : PointsFeedback
}
