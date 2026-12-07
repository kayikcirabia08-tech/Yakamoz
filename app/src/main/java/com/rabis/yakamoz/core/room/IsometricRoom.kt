package com.rabis.yakamoz.core.room

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import com.rabis.yakamoz.core.avatar.ElementSpirit
import com.rabis.yakamoz.core.avatar.SPIRIT_HEIGHT_RATIO
import com.rabis.yakamoz.domain.model.Avatar
import com.rabis.yakamoz.domain.model.AvatarMood
import com.rabis.yakamoz.domain.model.Element
import kotlin.math.roundToInt

// Kullanıcının izometrik odası: iki duvar ve zemin, duvarda pencere, pencerenin önünde masa ve sandalye,
// masada lamba, saksı çiçeği ve kitaplar, sandalyede kullanıcının avatarı. Hepsi kodla çizilir, resim dosyası yoktur.
// Renkler seçili temadan gelir. Günün saatine göre gündüz pencereden ışık girer, gece lamba yanar.
//
// Katmanlar (arkadan öne):
// 1) Zemin, tahta çizgileri, halı, duvarlar ve gündüz ışığı (sabit, boyut/tema/ışık değişince bir kez kurulur)
// 2) Pencereden görünen yaşayan sahne
// 3) Pencere çerçevesi, tablo, masa, lamba, saksı, kitaplar, sandalye ve gece karartması (sabit)
// 4) Avatar (nefes alır, göz kırpar, dokununca tepki verir)
// 5) Lambanın sıcak ışığı (sadece akşam ve gece)
//
// Pil: sabit katmanlar her karede yeniden çizilmez. Hareketli tek parçalar pencere sahnesi ve avatardır,
// ikisi de ekranın paylaşılan saatini kullanır.
@Composable
fun IsometricRoom(
    // Kullanıcının elementi (avatarın şekli)
    element: Element,
    // Kullanıcının avatarı
    avatar: Avatar,
    // Dışarıdan verilebilecek görünüm ayarları (boyut dışarıdan verilir)
    modifier: Modifier = Modifier,
    // Avatarın hali
    mood: AvatarMood = AvatarMood.IDLE
) {
    // Temadan türetilen oda renkleri
    val palette = rememberRoomPalette()
    // Günün saatine göre ışık
    val light = rememberRoomLight()
    // Kullanılabilir alanı öğrenmek için kısıtları okuyan kutu
    BoxWithConstraints(modifier = modifier) {
        // Piksel ve dp çevirisi için ekran yoğunluğu
        val density = LocalDensity.current
        // Alanın genişliği (piksel)
        val widthPx = constraints.maxWidth.toFloat()
        // Alanın yüksekliği (piksel)
        val heightPx = constraints.maxHeight.toFloat()
        // Odayı alana sığdıran dönüşüm (boyut değişmedikçe aynı)
        val projection = remember(widthPx, heightPx) { IsoProjection.fit(widthPx, heightPx) }
        // Katman 1: zemin, halı, duvarlar ve gündüz ışığı
        Spacer(
            // Tüm alan
            modifier = Modifier
                // Tüm alanı kapla
                .fillMaxSize()
                // Şekiller sadece boyut, tema veya ışık değişince kurulur
                .drawWithCache {
                    // Odanın kabuğu
                    val shell = buildRoomShell(projection, palette)
                    // Tahta çizgilerinin kalınlığı
                    val plankStroke = Stroke(width = projection.unit * PLANK_STROKE_UNITS)
                    // Pencereden düşen ışık lekesi (gece yok)
                    val sunPatch = if (light == RoomLight.NIGHT) null else buildSunPatch(projection)
                    // Işığın rengi: gündüz beyazımsı, akşam turuncu lamba tonu
                    val sunColor = if (light == RoomLight.DAY) palette.daylight else palette.lampLight
                    // Işığın parlaklığı
                    val sunAlpha = if (light == RoomLight.DAY) DAYLIGHT_ALPHA else EVENING_LIGHT_ALPHA
                    // Işık pencereye yakın parlak, uzakta saydam
                    val sunBrush = Brush.linearGradient(
                        // Parlaktan saydama
                        colors = listOf(sunColor.copy(alpha = sunAlpha), sunColor.copy(alpha = 0f)),
                        // Pencere tarafı
                        start = projection.point(5.5f, 2.5f, 0f),
                        // Uzak taraf
                        end = projection.point(6.7f, 7.2f, 0f)
                    )
                    // Her çizimde
                    onDrawBehind {
                        // Zemin
                        shell.floor.forEach { drawPath(it.path, it.color) }
                        // Tahta çizgileri
                        drawPath(shell.planks, palette.floorLine, style = plankStroke)
                        // Halı ve duvarlar
                        shell.walls.forEach { drawPath(it.path, it.color) }
                        // Pencereden düşen ışık
                        sunPatch?.let { drawPath(it, sunBrush) }
                    }
                }
        )
        // Katman 2: pencereden görünen sahne
        RoomWindowScene(projection = projection)
        // Katman 3: eşyalar ve gece karartması
        Spacer(
            // Tüm alan
            modifier = Modifier
                // Tüm alanı kapla
                .fillMaxSize()
                // Şekiller sadece boyut, tema veya ışık değişince kurulur
                .drawWithCache {
                    // Eşyalar (lamba yanıyorsa ampul ışık renginde)
                    val furniture = buildFurniture(projection, palette, lampOn = light.lampOn)
                    // Odanın dış çizgisi (karartma dışarı taşmasın)
                    val silhouette = buildRoomSilhouette(projection)
                    // Karartma miktarı: gündüz yok, akşam az, gece belirgin
                    val dimAlpha = when (light) {
                        // Gündüz
                        RoomLight.DAY -> 0f
                        // Akşam
                        RoomLight.EVENING -> EVENING_DIM_ALPHA
                        // Gece
                        RoomLight.NIGHT -> NIGHT_DIM_ALPHA
                    }
                    // Her çizimde
                    onDrawBehind {
                        // Eşyalar sırasıyla
                        furniture.forEach { drawPath(it.path, it.color) }
                        // Karartma (sadece odanın içinde)
                        if (dimAlpha > 0f) drawPath(silhouette, palette.shadow, alpha = dimAlpha)
                    }
                }
        )
        // Katman 4: avatar sandalyede
        // Oturağın ekrandaki yeri (avatarın tabanı buraya oturur)
        val seat = projection.point(SEAT_X, SEAT_Y, SEAT_Z)
        // Avatar alanının genişliği (piksel)
        val avatarWidthPx = projection.unit * AVATAR_WIDTH_UNITS
        // Avatar alanının yüksekliği (piksel, üstte kalp için boşluk dahil)
        val avatarHeightPx = avatarWidthPx * SPIRIT_HEIGHT_RATIO
        // Avatar
        ElementSpirit(
            // Element
            element = element,
            // Seçenekler
            avatar = avatar,
            // Hali
            mood = mood,
            // Konumu ve boyutu
            modifier = Modifier
                // Tabanı oturağın ortasına gelecek şekilde yerleştir
                .offset { IntOffset((seat.x - avatarWidthPx / 2f).roundToInt(), (seat.y - avatarHeightPx).roundToInt()) }
                // Boyut
                .size(with(density) { avatarWidthPx.toDp() }, with(density) { avatarHeightPx.toDp() })
        )
        // Katman 5: lambanın sıcak ışığı (akşam ve gece)
        if (light.lampOn) {
            // Işık katmanı
            Spacer(
                // Tüm alan
                modifier = Modifier
                    // Tüm alanı kapla
                    .fillMaxSize()
                    // Işık şekli sadece boyut veya ışık değişince kurulur
                    .drawWithCache {
                        // Odanın dış çizgisi (ışık dışarı taşmasın)
                        val silhouette = buildRoomSilhouette(projection)
                        // Işığın merkezi: lamba şapkasının altı
                        val center = projection.point(LAMP_X, LAMP_Y, LAMP_SHADE_BOTTOM_Z)
                        // Işığın yayıldığı yarıçap
                        val radius = projection.unit * LAMP_GLOW_RADIUS
                        // Işığın parlaklığı: gece daha güçlü
                        val glowAlpha = if (light == RoomLight.NIGHT) NIGHT_GLOW_ALPHA else EVENING_GLOW_ALPHA
                        // Merkezde sıcak, kenarda saydam
                        val glow = Brush.radialGradient(
                            // Renkler
                            colors = listOf(palette.lampLight.copy(alpha = glowAlpha), palette.lampLight.copy(alpha = 0f)),
                            // Merkez
                            center = center,
                            // Yarıçap
                            radius = radius
                        )
                        // Her çizimde
                        onDrawBehind {
                            // Sadece odanın içinde
                            clipPath(silhouette) {
                                // Işık dairesi
                                drawCircle(glow, radius = radius, center = center)
                            }
                        }
                    }
            )
        }
    }
}

// Tahta çizgilerinin kalınlığı (dünya birimi)
private const val PLANK_STROKE_UNITS = 0.05f
