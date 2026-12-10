package com.rabis.yakamoz.domain.model

// Kullanıcının çalışma serisi: üst üste kaç gün puan kazandıran bir odak seansı yaptığı.
// users/{uid} içindeki streakDays ve streakLastDay alanlarından okunur, sadece seans kapatılırken güncellenir.
data class Streak(
    // Serinin uzunluğu (gün)
    val days: Int,
    // Serinin son sayılan günü: Türkiye saatine göre gün numarası (PointLimits.dayIndex). Hiç seri olmadıysa null.
    val lastDay: Long?
) {
    // Sınıfa ait sabit değerler
    companion object {
        // Henüz hiç seri yok (alanları olmayan profiller de böyle okunur)
        val None = Streak(days = 0, lastDay = null)
    }
}

// Serinin ekranda nasıl görüneceği (StreakRules.status ile hesaplanır)
sealed interface StreakStatus {
    // Henüz hiç seri başlamadı
    data object None : StreakStatus

    // Seri sürüyor. doneToday: bugün de sayıldı mı (false ise dün sayıldı, bugün bir odakla devam eder)
    data class Active(val days: Int, val doneToday: Boolean) : StreakStatus

    // Seri ara verdi: son sayılan gün dünden eski. Ekranda 0 görünür ve yeniden başlamaya teşvik edilir.
    data object Paused : StreakStatus
}
