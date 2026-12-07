package com.rabis.yakamoz.core.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.rabis.yakamoz.domain.model.Element

// Görev tamamlama kutlamasının renkleri. Kutlama kullanıcının elementine göre çizilir
// ve temadan bağımsızdır: Su temasındaki bir Ateş kullanıcısı kızıl kıvılcımlar görür.
// Renkler hem açık hem koyu temalarda görünsün diye orta tonlardan seçildi.
// Süsleme amaçlıdır, üzerinde yazı durmaz, bu yüzden kontrast betiği bu dosyayı kontrol etmez.
@Immutable
data class CelebrationPalette(
    // Parçacıkların ana rengi
    val primary: Color,
    // Parçacıkların ikinci rengi
    val secondary: Color,
    // Parlak vurgu (kıvılcım çekirdeği, damla parıltısı gibi)
    val highlight: Color
)

// ATEŞ: kıvılcım patlaması
internal val FireCelebrationColors = CelebrationPalette(
    primary = Color(0xFFFF5A2E), // kızıl kıvılcım
    secondary = Color(0xFFFFA62B), // turuncu kıvılcım
    highlight = Color(0xFFFFE08A) // akkor çekirdek
)

// SU: damla sıçraması
internal val WaterCelebrationColors = CelebrationPalette(
    primary = Color(0xFF2F9BE0), // su mavisi damla
    secondary = Color(0xFF6C7BF0), // indigo damla
    highlight = Color(0xFFD8F1FF) // damladaki parıltı
)

// TOPRAK: yaprak savrulması
internal val EarthCelebrationColors = CelebrationPalette(
    primary = Color(0xFFB5562B), // kiremit yaprak
    secondary = Color(0xFF7A8C3A), // zeytin yeşili yaprak
    highlight = Color(0xFFE8B04B) // sarı yaprak
)

// HAVA: rüzgâr girdabı
internal val AirCelebrationColors = CelebrationPalette(
    primary = Color(0xFF3FA9E0), // gök mavisi rüzgâr
    secondary = Color(0xFF9C8CF5), // lila rüzgâr
    highlight = Color(0xFFE6F6FF) // beyazımsı esinti
)

// Elementin kutlama renklerini verir
val Element.celebrationColors: CelebrationPalette
    // Elemente göre doğru renkleri seç
    get() = when (this) {
        // Ateş renkleri
        Element.FIRE -> FireCelebrationColors
        // Su renkleri
        Element.WATER -> WaterCelebrationColors
        // Toprak renkleri
        Element.EARTH -> EarthCelebrationColors
        // Hava renkleri
        Element.AIR -> AirCelebrationColors
    }
