package com.rabis.yakamoz.domain.model

// Günün motivasyon cümlesini seçen kural.
// Cümle o günün tarihine göre seçilir: gün içinde aynı kalır, ertesi gün değişir.
// Ardışık günlerde benzer cümleler arka arkaya gelmesin diye sıra bir adım sayısıyla karıştırılır.
object DailyMotivation {

    // Günün cümlesinin listedeki sırasını verir
    fun indexFor(
        // 1 Ocak 1970'ten bu yana geçen gün sayısı (LocalDate.toEpochDay())
        epochDay: Long,
        // Listedeki cümle sayısı
        count: Int
    ): Int {
        // Liste boşsa ilk sırayı ver (çağıran taraf boş listeyi göstermez)
        if (count <= 0) return 0
        // Günü adım sayısıyla çarpıp listenin uzunluğuna göre mod al (negatif sonuç vermez)
        return Math.floorMod(epochDay * STEP, count.toLong()).toInt()
    }

    // Karıştırma adımı. Cümle sayısıyla ortak böleni olmamalı (ör. 30 cümle için 7 uygundur),
    // böylece liste bitmeden aynı cümle tekrar gelmez.
    private const val STEP = 7L
}
