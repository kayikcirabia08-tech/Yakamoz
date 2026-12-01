package com.rabis.yakamoz.core.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.rabis.yakamoz.domain.model.Element

// Her elementin kendine ait, temadan bağımsız renkleri.
// Ateş kartı hangi tema seçili olursa olsun ateş renginde görünür.
// Kontrast kontrolü: python tools/check_contrast.py (container ile onContainer çifti ölçülür)
@Immutable
data class ElementPalette(
    // Kart ve rozet zemini
    val container: Color,
    // Zemin üzerindeki yazı ve sembol rengi
    val onContainer: Color
)

// ATEŞ: koyu köz kırmızısı zemin, açık şeftali yazı
internal val FireElementColors = ElementPalette(
    container = Color(0xFF8C2A1C), // köz kırmızısı zemin
    onContainer = Color(0xFFFFE1D9) // zemin üzerindeki açık yazı (6.9:1)
)

// SU: derin lacivert zemin, açık mavi yazı
internal val WaterElementColors = ElementPalette(
    container = Color(0xFF23338C), // derin lacivert zemin
    onContainer = Color(0xFFE0E4FF) // zemin üzerindeki açık yazı (8.7:1)
)

// TOPRAK: koyu kahve zemin, açık kum yazı
internal val EarthElementColors = ElementPalette(
    container = Color(0xFF5C3A21), // koyu kahve zemin
    onContainer = Color(0xFFF6E3CF) // zemin üzerindeki açık yazı (8.1:1)
)

// HAVA: açık gök mavisi zemin, koyu lacivert yazı
internal val AirElementColors = ElementPalette(
    container = Color(0xFFCFE6F5), // açık gök mavisi zemin
    onContainer = Color(0xFF0F3550) // zemin üzerindeki koyu yazı (9.9:1)
)

// Elementin renk çiftini döndürür
val Element.palette: ElementPalette
    // Elemente göre doğru renkleri seç
    get() = when (this) {
        // Ateş renkleri
        Element.FIRE -> FireElementColors
        // Su renkleri
        Element.WATER -> WaterElementColors
        // Toprak renkleri
        Element.EARTH -> EarthElementColors
        // Hava renkleri
        Element.AIR -> AirElementColors
    }
