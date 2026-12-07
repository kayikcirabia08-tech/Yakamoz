package com.rabis.yakamoz.domain.model

// Günün bölümü. Konteynerlar sekmesindeki selamlama buna göre seçilir.
enum class DayPeriod {
    // 00:00 - 04:59: "Gece kuşu musun?"
    NIGHT_OWL,

    // 05:00 - 11:59: "Günaydın"
    MORNING,

    // 12:00 - 17:59: "İyi günler"
    AFTERNOON,

    // 18:00 - 21:59: "İyi akşamlar"
    EVENING,

    // 22:00 - 23:59: "İyi geceler"
    NIGHT;

    // Enum'a ait yardımcılar
    companion object {
        // Saatten (0-23) günün bölümünü bulur
        fun fromHour(hour: Int): DayPeriod = when (hour) {
            // Gece yarısından sabaha kadar
            in 0..4 -> NIGHT_OWL
            // Sabah
            in 5..11 -> MORNING
            // Öğleden sonra
            in 12..17 -> AFTERNOON
            // Akşam
            in 18..21 -> EVENING
            // Gece
            else -> NIGHT
        }
    }
}
