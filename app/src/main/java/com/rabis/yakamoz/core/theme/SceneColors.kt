package com.rabis.yakamoz.core.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.rabis.yakamoz.domain.model.AppTheme

// Her temanın yaşayan sahnesinin renkleri.
// Parçacıklar bilerek parlak tutulur. Sahnenin doğrudan üstünde duran yazılar (selamlama, slogan gibi)
// SceneTextScrim ile yumuşak bir koruyucu zeminin üzerine konur. Kontrast betiği bu yazıları,
// koruyucu zeminin en parlak sahne rengiyle karıştığı "en kötü durum" üzerinde kontrol eder.
// Renk değiştirdikten sonra kontrol: python tools/check_contrast.py
@Immutable
data class ScenePalette(
    // Ana parçacık rengi (köz, yakamoz ışığı, toz, yıldız, bulut)
    val particle: Color,
    // İkinci parçacık tonu (renk çeşitliliği için)
    val particleAlt: Color,
    // Geniş ve yumuşak parıltı rengi (alt kenar ateşi, ufuk, güneş)
    val glow: Color,
    // Büyük şekillerin rengi (dalga yansıması, yaprak, bulut silueti, gök gradyanı)
    val silhouette: Color,
    // Ara sıra olayların ve en parlak noktaların rengi (kayan yıldız, akkor çekirdek, güneş merkezi)
    val highlight: Color
)

// ATEŞ: yukarı süzülen köz kıvılcımları ve alt kenarda sıcak parıltı
internal val FireSceneColors = ScenePalette(
    particle = Color(0xFFFFB347), // kehribar köz
    particleAlt = Color(0xFFFF6B4A), // kızıl köz
    glow = Color(0xFFFF5A36), // alt kenardaki sıcak parıltı
    silhouette = Color(0xFFFF8A3D), // turuncu ısı dalgası
    highlight = Color(0xFFFFE6B0) // akkor çekirdek
)

// SU: yakamoz ışıkları ve dalgalanan ışık yansımaları
internal val WaterSceneColors = ScenePalette(
    particle = Color(0xFFB9A8F5), // lavanta yakamoz ışığı
    particleAlt = Color(0xFF8FE3FF), // camgöbeği yakamoz ışığı
    glow = Color(0xFF6F7BFF), // derin indigo parıltı
    silhouette = Color(0xFFA29CFF), // su yüzeyindeki ışık yansıması
    highlight = Color(0xFFE9E1FF) // en parlak ışık çekirdeği
)

// TOPRAK: süzülen toz zerreleri ve ara sıra düşen yaprak
internal val EarthSceneColors = ScenePalette(
    particle = Color(0xFF8A6A4A), // koyu toz zerresi
    particleAlt = Color(0xFFFFF6E6), // güneşte parlayan açık zerre
    glow = Color(0xFFFFF1D6), // köşeden vuran güneş ışığı
    silhouette = Color(0xFFA0522D), // kiremit yaprak
    highlight = Color(0xFF6B7A2E) // zeytin yeşili yaprak
)

// HAVA ALACAKARANLIK: yanıp sönen yıldızlar, kayan bulutlar, kayan yıldız
internal val AirDuskSceneColors = ScenePalette(
    particle = Color(0xFFFFF4E8), // sıcak beyaz yıldız
    particleAlt = Color(0xFFFFC9DA), // pembe yıldız
    glow = Color(0xFFFF8FB1), // ufuktaki gün batımı pembesi
    silhouette = Color(0xFF3A3350), // bulut silueti
    highlight = Color(0xFFFFB38A) // şeftali kayan yıldız
)

// HAVA GÖKYÜZÜ: gündüz göğü, geçen bulutlar ve güneş ışıltısı
internal val AirSkySceneColors = ScenePalette(
    particle = Color(0xFFFFFFFF), // beyaz bulut ve ışıltı
    particleAlt = Color(0xFFFFF3C4), // soluk sarı güneş ışını
    glow = Color(0xFFFFC14D), // güneş parıltısı
    silhouette = Color(0xFFB4D3EA), // göğün üst kısmındaki koyu mavi
    highlight = Color(0xFFF28C28) // güneşin turuncu merkezi
)

// Koruyucu zeminin saydamlığı (0 tamamen saydam, 1 tamamen opak).
// Kontrast betiği bu değeri okur, değiştirirseniz betiği yeniden çalıştırın.
const val SCENE_SCRIM_ALPHA = 0.88f

// Temanın sahne renklerini verir
internal val AppTheme.scenePalette: ScenePalette
    // Temaya göre doğru sahne renklerini seç
    get() = when (this) {
        // Ateş sahnesi
        AppTheme.FIRE -> FireSceneColors
        // Toprak sahnesi
        AppTheme.EARTH -> EarthSceneColors
        // Su sahnesi
        AppTheme.WATER -> WaterSceneColors
        // Hava Alacakaranlık sahnesi
        AppTheme.AIR_DUSK -> AirDuskSceneColors
        // Hava Gökyüzü sahnesi
        AppTheme.AIR_SKY -> AirSkySceneColors
    }
