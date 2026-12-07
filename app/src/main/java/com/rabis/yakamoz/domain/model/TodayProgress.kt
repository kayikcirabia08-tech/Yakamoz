package com.rabis.yakamoz.domain.model

// Bugünkü görev ilerlemesi ("Bugün 2/5")
data class TodayProgress(
    // Bugün tamamlanan görev sayısı
    val done: Int,
    // Bugünün toplam görevi: bugün tamamlananlar, son tarihi bugün olanlar ve gecikmiş görevler
    val total: Int
) {
    // Bugün için hiç görev yok mu
    val isEmpty: Boolean
        // Toplam sıfırsa
        get() = total == 0

    // Bugünün hepsi bitti mi
    val isComplete: Boolean
        // Görev var ve hepsi tamamlandı
        get() = total > 0 && done >= total

    // Tamamlanma oranı (0 ile 1 arası)
    val fraction: Float
        // Görev yoksa 0
        get() = if (total == 0) 0f else done.toFloat() / total
}
