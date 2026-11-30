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
    }
}
