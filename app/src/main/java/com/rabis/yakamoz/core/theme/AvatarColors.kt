package com.rabis.yakamoz.core.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.rabis.yakamoz.domain.model.Element

// Avatarın (element ruhunun) renkleri. Avatar hangi tema seçili olursa olsun elementinin renginde görünür.
// Süsleme amaçlıdır, üzerinde yazı durmaz, kontrast kontrolü yapılmaz.
@Immutable
data class SpiritPalette(
    // Gövdenin ana rengi
    val body: Color,
    // Gövdenin içindeki parlak çekirdek ve hale rengi
    val core: Color,
    // Gövdenin alt kısmındaki gölge rengi
    val shade: Color
)

// Ateş ruhu: turuncu alev, sarı çekirdek
internal val FireSpiritColors = SpiritPalette(
    body = Color(0xFFFF7A45), // turuncu alev
    core = Color(0xFFFFD36B), // sarı çekirdek
    shade = Color(0xFFE0452B) // kızıl gölge
)

// Su ruhu: mavi damla, açık mavi parıltı
internal val WaterSpiritColors = SpiritPalette(
    body = Color(0xFF5AA9FF), // mavi damla
    core = Color(0xFFC4E6FF), // açık mavi parıltı
    shade = Color(0xFF3A78D6) // koyu mavi gölge
)

// Toprak ruhu: sıcak kahve tohum, açık kum parıltı
internal val EarthSpiritColors = SpiritPalette(
    body = Color(0xFFC08A55), // sıcak kahve tohum
    core = Color(0xFFF1D3A6), // açık kum parıltı
    shade = Color(0xFF946238) // koyu kahve gölge
)

// Hava ruhu: beyaz bulut, gök mavisi gölge
internal val AirSpiritColors = SpiritPalette(
    body = Color(0xFFEFF6FF), // beyaz bulut
    core = Color(0xFFFFFFFF), // bembeyaz parıltı
    shade = Color(0xFFB9D3EE) // gök mavisi gölge
)

// Tüm ruhların ortak yüz ve süs renkleri
internal val SpiritEyeColor = Color(0xFF2B2140) // gözler ve ağız
internal val SpiritEyeHighlight = Color(0xFFFFFFFF) // gözdeki parlama noktası
internal val SpiritCheekColor = Color(0xFFFF8FA3) // yanak pembeliği
internal val SpiritHeartColor = Color(0xFFFF5C8A) // dokununca çıkan kalp
internal val SpiritSparkleColor = Color(0xFFFFF4C2) // etrafında dönen minik yakamoz ışıltıları
internal val SpiritLeafColor = Color(0xFF6CC46A) // filiz ve yaprak aksesuarı
internal val SpiritLeafShade = Color(0xFF479A4A) // yaprağın damarı
internal val SpiritBowColor = Color(0xFFFF7EB3) // fiyonk
internal val SpiritStarColor = Color(0xFFFFD34D) // yıldız aksesuarı
internal val SpiritGlassesColor = Color(0xFF3A2F55) // gözlük çerçevesi
internal val SpiritHeadphoneBand = Color(0xFF4A4470) // kulaklık bandı
internal val SpiritHeadphoneCup = Color(0xFF8C7CF0) // kulaklık kulaklıkları
internal val SpiritTint = Color(0xFFFFFFFF) // açık tonlar için karıştırılan renk
internal val SpiritDeepTint = Color(0xFF1A1030) // koyu ton için karıştırılan renk

// Elementin ruh renklerini döndürür
val Element.spiritPalette: SpiritPalette
    // Elemente göre doğru renkleri seç
    get() = when (this) {
        // Ateş
        Element.FIRE -> FireSpiritColors
        // Su
        Element.WATER -> WaterSpiritColors
        // Toprak
        Element.EARTH -> EarthSpiritColors
        // Hava
        Element.AIR -> AirSpiritColors
    }
