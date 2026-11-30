package com.rabis.yakamoz.core.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Material renk şemasında bulunmayan, Yakamoz'a özel ek renkler.
// Ekranlarda YakamozTheme.extendedColors.accent şeklinde kullanılır.
// @Immutable: Compose'a bu nesnenin değişmeyeceğini söyler, gereksiz yeniden çizimi önler.
@Immutable
data class YakamozExtendedColors(
    // Temanın imza vurgu rengi (puan, seri gibi öne çıkan yerler için)
    val accent: Color,
    // Vurgu renginin üzerindeki yazı ve ikon rengi
    val onAccent: Color,
    // Vurgu renginin yumuşak kutu tonu (rozet, etiket zemini gibi)
    val accentContainer: Color,
    // Vurgu kutusunun üzerindeki yazı ve ikon rengi
    val onAccentContainer: Color,
    // Başarı rengi (tamamlanan görev gibi)
    val success: Color,
    // Başarı renginin üzerindeki yazı rengi
    val onSuccess: Color,
    // Uyarı rengi (yaklaşan bitiş zamanı gibi)
    val warning: Color,
    // Uyarı renginin üzerindeki yazı rengi
    val onWarning: Color
)

// ATEŞ teması ek renkleri
internal val FireExtendedColors = YakamozExtendedColors(
    accent = Color(0xFFF2A541), // kehribar vurgu
    onAccent = Color(0xFF2E1A00), // kehribar üzerinde beyaz okunmaz, koyu kahve yazı
    accentContainer = Color(0xFF5C3B0A), // koyu kehribar kutu
    onAccentContainer = Color(0xFFFFDDB0), // koyu kutu üzerindeki açık yazı
    success = Color(0xFF8FD19E), // açık yeşil başarı rengi
    onSuccess = Color(0xFF06301A), // başarı rengi üzerindeki koyu yazı
    warning = Color(0xFFF7D46B), // sarı uyarı rengi
    onWarning = Color(0xFF3A2C00) // uyarı rengi üzerindeki koyu yazı
)

// TOPRAK teması ek renkleri
internal val EarthExtendedColors = YakamozExtendedColors(
    accent = Color(0xFFA0522D), // kiremit / sienna vurgu
    onAccent = Color(0xFFFFFFFF), // sienna üzerinde beyaz yazı (5.6:1)
    accentContainer = Color(0xFFF6D3C0), // açık sienna kutu
    onAccentContainer = Color(0xFF3D1503), // açık kutu üzerindeki koyu yazı
    success = Color(0xFF3F7A45), // yeşil başarı rengi
    onSuccess = Color(0xFFFFFFFF), // başarı rengi üzerindeki beyaz yazı
    warning = Color(0xFF8A5F00), // hardal uyarı rengi
    onWarning = Color(0xFFFFFFFF) // uyarı rengi üzerindeki beyaz yazı
)

// SU teması ek renkleri
internal val WaterExtendedColors = YakamozExtendedColors(
    accent = Color(0xFFB9A8F5), // soft lavanta vurgu
    onAccent = Color(0xFF22174D), // lavanta üzerinde beyaz okunmaz (2.1:1), koyu mor yazı (7.7:1)
    accentContainer = Color(0xFF3D3370), // koyu lavanta kutu
    onAccentContainer = Color(0xFFE9E1FF), // koyu kutu üzerindeki açık yazı
    success = Color(0xFF86D7A4), // açık yeşil başarı rengi
    onSuccess = Color(0xFF00391C), // başarı rengi üzerindeki koyu yazı
    warning = Color(0xFFF5C76E), // sarı uyarı rengi
    onWarning = Color(0xFF3D2B00) // uyarı rengi üzerindeki koyu yazı
)

// HAVA ALACAKARANLIK teması ek renkleri
internal val AirDuskExtendedColors = YakamozExtendedColors(
    accent = Color(0xFFFFB38A), // şeftali vurgu
    onAccent = Color(0xFF3D1A05), // şeftali üzerinde beyaz okunmaz, koyu kahve yazı
    accentContainer = Color(0xFF6B3A1F), // koyu şeftali kutu
    onAccentContainer = Color(0xFFFFDCC8), // koyu kutu üzerindeki açık yazı
    success = Color(0xFF86D7A4), // açık yeşil başarı rengi
    onSuccess = Color(0xFF00391C), // başarı rengi üzerindeki koyu yazı
    warning = Color(0xFFF5C76E), // sarı uyarı rengi
    onWarning = Color(0xFF3D2B00) // uyarı rengi üzerindeki koyu yazı
)

// HAVA GÖKYÜZÜ teması ek renkleri
internal val AirSkyExtendedColors = YakamozExtendedColors(
    accent = Color(0xFFF28C28), // güneş turuncusu vurgu
    onAccent = Color(0xFF3A1C00), // turuncu üzerinde beyaz okunmaz (2.5:1), koyu kahve yazı
    accentContainer = Color(0xFFFFDDBF), // açık turuncu kutu
    onAccentContainer = Color(0xFF3A1C00), // açık kutu üzerindeki koyu yazı
    success = Color(0xFF2F7A45), // yeşil başarı rengi
    onSuccess = Color(0xFFFFFFFF), // başarı rengi üzerindeki beyaz yazı
    warning = Color(0xFF8A5E00), // hardal uyarı rengi
    onWarning = Color(0xFFFFFFFF) // uyarı rengi üzerindeki beyaz yazı
)

// Ek renkleri ekran ağacının her yerine ulaştıran taşıyıcı.
// YakamozTheme içinde seçili temanın renkleriyle doldurulur, varsayılanı Ateş temasıdır.
internal val LocalExtendedColors = staticCompositionLocalOf { FireExtendedColors }
