package com.rabis.yakamoz.core.room

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.theme.roomLights

// Odanın renkleri. Hepsi seçili temadan türetilir, böylece oda temayla birlikte değişir.
// Odanın üstünde yazı durmadığı için bu renkler kontrastı etkilemez.
@Immutable
internal data class RoomPalette(
    // Zemin
    val floor: Color,
    // Zeminin kalınlık kenarı
    val floorEdge: Color,
    // Zemin tahtalarının çizgisi
    val floorLine: Color,
    // Yuvarlak halı
    val rug: Color,
    // Halının iç halkası
    val rugInner: Color,
    // Sol duvarın iç yüzü
    val wallLeft: Color,
    // Sağ duvarın iç yüzü (pencereli duvar)
    val wallRight: Color,
    // Duvarların üst kenarı ve pencere çerçevesi
    val wallCap: Color,
    // Duvarların kesit kenarı
    val wallEdge: Color,
    // Duvardaki tablonun çerçevesi
    val posterFrame: Color,
    // Duvardaki tablonun resmi
    val posterArt: Color,
    // Masanın üst yüzü
    val woodTop: Color,
    // Masanın yan yüzü
    val wood: Color,
    // Sandalye
    val chair: Color,
    // Birinci kitap
    val bookA: Color,
    // İkinci kitap
    val bookB: Color,
    // Üçüncü kitap
    val bookC: Color,
    // Saksı
    val pot: Color,
    // Bitkinin yaprakları
    val leaf: Color,
    // Lamba şapkası
    val lampShade: Color,
    // Lambanın ayağı ve gövdesi
    val lampMetal: Color,
    // Yanan lambanın sıcak ışığı
    val lampLight: Color,
    // Pencereden giren gün ışığı
    val daylight: Color,
    // Gölgeler için karıştırılan koyu renk
    val shadow: Color
) {
    // Rengi gölge rengine doğru koyulaştırır (kutuların yan yüzleri için)
    fun darken(color: Color, amount: Float): Color = lerp(color, shadow, amount)
}

// Seçili temanın oda renklerini oluşturur (tema değişmedikçe aynı nesneyi kullanır)
@Composable
internal fun rememberRoomPalette(): RoomPalette {
    // Material renkleri
    val cs = MaterialTheme.colorScheme
    // Ek renkler (vurgu, başarı)
    val ex = YakamozTheme.extendedColors
    // Temanın ışık renkleri
    val lights = YakamozTheme.appTheme.roomLights
    // Renkler değişmedikçe aynı paleti kullan
    return remember(cs, ex, lights) {
        // Paleti oluştur
        RoomPalette(
            // Zemin: düşük kart tonu
            floor = cs.surfaceContainerLow,
            // Zemin kenarı: biraz koyu
            floorEdge = lerp(cs.surfaceContainerLow, cs.scrim, EDGE_DARKEN),
            // Tahta çizgileri: silik çerçeve rengi
            floorLine = cs.outlineVariant,
            // Halı: ikincil kutu tonu
            rug = cs.secondaryContainer,
            // Halının iç halkası: biraz yazı rengine kaydırılmış
            rugInner = lerp(cs.secondaryContainer, cs.onSecondaryContainer, RUG_INNER_MIX),
            // Sol duvar: yüksek kart tonu
            wallLeft = cs.surfaceContainerHigh,
            // Sağ duvar: en yüksek kart tonu (iki duvar farklı ışık alıyormuş gibi)
            wallRight = cs.surfaceContainerHighest,
            // Duvar üst kenarı: açık bir şerit
            wallCap = lerp(cs.surfaceContainerHighest, cs.onSurface, CAP_LIGHTEN),
            // Duvar kesiti: koyu
            wallEdge = lerp(cs.surfaceContainerHigh, cs.scrim, EDGE_DARKEN),
            // Tablo çerçevesi: ana rengin kutu tonu
            posterFrame = cs.primaryContainer,
            // Tablo resmi: vurgu rengi
            posterArt = ex.accent,
            // Masa üstü: üçüncül kutu tonu, biraz açık
            woodTop = lerp(cs.tertiaryContainer, cs.onTertiaryContainer, WOOD_TOP_MIX),
            // Masa yanı: üçüncül kutu tonu
            wood = cs.tertiaryContainer,
            // Sandalye: ana renk
            chair = cs.primary,
            // Kitap: üçüncül renk
            bookA = cs.tertiary,
            // Kitap: vurgu rengi
            bookB = ex.accent,
            // Kitap: ikincil renk
            bookC = cs.secondary,
            // Saksı: vurgu kutu tonu
            pot = ex.accentContainer,
            // Yapraklar: başarı yeşili
            leaf = ex.success,
            // Lamba şapkası: ikincil renk
            lampShade = cs.secondary,
            // Lamba gövdesi: çerçeve rengi
            lampMetal = cs.outline,
            // Lamba ışığı
            lampLight = lights.lamp,
            // Gün ışığı
            daylight = lights.daylight,
            // Gölge: temanın karartma rengi
            shadow = cs.scrim
        )
    }
}

// Kenarların koyulaşma oranı
private const val EDGE_DARKEN = 0.25f

// Halı iç halkasının renk karışımı
private const val RUG_INNER_MIX = 0.14f

// Duvar üst kenarının açılma oranı
private const val CAP_LIGHTEN = 0.18f

// Masa üstünün açılma oranı
private const val WOOD_TOP_MIX = 0.15f
