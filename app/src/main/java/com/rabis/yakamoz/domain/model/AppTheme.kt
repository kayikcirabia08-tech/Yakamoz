package com.rabis.yakamoz.domain.model

// Kullanıcının seçebileceği beş görünüm teması.
// Bu tema sadece görünümdür, kullanıcının elementinden (kimliğinden) bağımsız seçilir.
// Hava elementinin biri koyu, biri açık olmak üzere iki teması vardır.
enum class AppTheme {
    // Ateş: koyu kömür zemin, köz kırmızısı
    FIRE,

    // Toprak: kraft kağıdı zemin, koyu kahve
    EARTH,

    // Su: Midnight, koyu lacivert zemin
    WATER,

    // Hava Alacakaranlık: koyu mor zemin, gün batımı pembesi
    AIR_DUSK,

    // Hava Gökyüzü: soluk gök mavisi zemin, koyu gök mavisi
    AIR_SKY;

    // Enum'a ait sabit değerler
    companion object {
        // Kullanıcı henüz tema seçmediyse kullanılacak varsayılan tema
        val DEFAULT = FIRE

        // Bir elementin kendi temasını bulur. Hava için günün saatine bakılır: gündüz Gökyüzü, akşam ve gece Alacakaranlık.
        fun forElement(element: Element, hour: Int): AppTheme = when (element) {
            // Ateş elementi Ateş teması
            Element.FIRE -> FIRE
            // Su elementi Su teması
            Element.WATER -> WATER
            // Toprak elementi Toprak teması
            Element.EARTH -> EARTH
            // Hava elementi: saate göre iki temadan biri
            Element.AIR -> when (DayPeriod.fromHour(hour)) {
                // Sabah ve öğleden sonra gündüz göğü
                DayPeriod.MORNING, DayPeriod.AFTERNOON -> AIR_SKY
                // Akşam ve gece alacakaranlık
                DayPeriod.EVENING, DayPeriod.NIGHT, DayPeriod.NIGHT_OWL -> AIR_DUSK
            }
        }
    }
}
