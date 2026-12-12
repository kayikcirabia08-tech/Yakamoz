package com.rabis.yakamoz.core.room

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import com.rabis.yakamoz.core.sticker.StickerArt
import com.rabis.yakamoz.core.sticker.UNIT_BOX
import com.rabis.yakamoz.core.sticker.buildStickerArt
import com.rabis.yakamoz.core.sticker.drawStickerArt
import com.rabis.yakamoz.core.sticker.drawStickerFrame
import com.rabis.yakamoz.domain.model.Title

// Mantar pano: sağ duvarda, pencerenin yanında. Vitrindeki unvan çıkartmaları panoya iğneyle tutturulmuş görünür.
// Çıkartmalar duvar düzlemine yatırılarak (izometrik eğimle) çizilir ve odada hareket etmez.

// Panonun çerçevesini ve mantar yüzeyini eşya listesine ekler
internal fun addCorkBoard(faces: MutableList<RoomFace>, p: IsoProjection, c: RoomPalette) {
    // Ahşap çerçeve (duvardan çok az önde)
    faces += RoomFace(frontRect(p, BOARD_Y, BOARD_X0, BOARD_X1, BOARD_Z0, BOARD_Z1), c.wood)
    // Mantar yüzey (çerçevenin içinde)
    faces += RoomFace(
        // Kenar payı kadar içeride
        frontRect(p, BOARD_Y, BOARD_X0 + BOARD_FRAME, BOARD_X1 - BOARD_FRAME, BOARD_Z0 + BOARD_FRAME, BOARD_Z1 - BOARD_FRAME),
        // Mantar rengi: açık ahşap tonu
        c.woodTop
    )
}

// Panoya iğnelenmiş bir çıkartma: unvan, çizimi ve duvar düzlemine yatıran dönüşüm
internal class PinnedSticker(
    // Unvan (çerçevenin nadirliği için)
    val title: Title,
    // Çizim (100 piksellik kutuda)
    val art: StickerArt,
    // Kutudan duvar düzlemine dönüşüm
    val matrix: Matrix,
    // İğnenin ekrandaki yeri ve yarıçapı
    val pin: Pair<Offset, Float>
)

// Vitrindeki unvanları panodaki yerlerine yerleştirir (en fazla üç)
internal fun buildPinnedStickers(p: IsoProjection, showcase: List<Title>): List<PinnedSticker> =
    // Her unvan bir yuvaya
    showcase.take(STICKER_SLOTS.size).mapIndexed { index, title ->
        // Yuvanın merkezi (duvar birimi)
        val (cx, cz) = STICKER_SLOTS[index]
        // Çıkartmanın sol üst köşesi
        val origin = p.point(cx - STICKER_SIZE / 2f, BOARD_Y, cz + STICKER_SIZE / 2f)
        // Kutudaki bir pikselin sağa doğru karşılığı (duvarda x yönü)
        val right = p.point(cx - STICKER_SIZE / 2f + STICKER_SIZE / UNIT_BOX, BOARD_Y, cz + STICKER_SIZE / 2f) - origin
        // Kutudaki bir pikselin aşağı doğru karşılığı (duvarda z aşağı)
        val down = p.point(cx - STICKER_SIZE / 2f, BOARD_Y, cz + STICKER_SIZE / 2f - STICKER_SIZE / UNIT_BOX) - origin
        // Dönüşüm: x' = right.x*u + down.x*v + origin.x, y' = right.y*u + down.y*v + origin.y
        val matrix = Matrix().apply {
            // Birinci sütun (u)
            values[Matrix.ScaleX] = right.x
            values[Matrix.SkewY] = right.y
            // İkinci sütun (v)
            values[Matrix.SkewX] = down.x
            values[Matrix.ScaleY] = down.y
            // Kaydırma
            values[Matrix.TranslateX] = origin.x
            values[Matrix.TranslateY] = origin.y
        }
        // İğne: çıkartmanın üst kenarının ortası
        val pin = p.point(cx, BOARD_Y, cz + STICKER_SIZE * PIN_HEIGHT_RATIO) to p.unit * PIN_RADIUS
        // Hazır çıkartma
        PinnedSticker(title = title, art = buildStickerArt(title, UNIT_BOX), matrix = matrix, pin = pin)
    }

// Panodaki çıkartmaları ve iğnelerini çizer (hareketsiz, odada animasyon yok)
internal fun DrawScope.drawPinnedStickers(stickers: List<PinnedSticker>, pinColor: Color) {
    // Her çıkartma
    stickers.forEach { sticker ->
        // Duvar düzlemine yatırarak
        withTransform({ transform(sticker.matrix) }) {
            // Nadirlik çerçevesi (halesiz, hareketsiz)
            drawStickerFrame(sticker.title.rarity, UNIT_BOX, t = 0f, earned = true, silhouette = false, halo = null)
            // Çizim
            drawStickerArt(sticker.art)
        }
        // İğne
        drawCircle(pinColor, radius = sticker.pin.second, center = sticker.pin.first)
    }
}

// Panonun duvardan uzaklığı (sağ duvar y = 0 düzlemi)
private const val BOARD_Y = 0.03f
// Panonun yatay sınırları (pencerenin sağında, pencere x = 3..7)
private const val BOARD_X0 = 7.5f
private const val BOARD_X1 = 9.7f
// Panonun dikey sınırları
private const val BOARD_Z0 = 3.6f
private const val BOARD_Z1 = 5.8f
// Çerçeve kalınlığı
private const val BOARD_FRAME = 0.15f
// Çıkartmanın duvardaki boyu (birim)
private const val STICKER_SIZE = 0.85f
// Üç çıkartmanın merkezleri (x, z)
private val STICKER_SLOTS = listOf(8.05f to 5.15f, 9.15f to 5.15f, 8.6f to 4.25f)
// İğnenin çıkartma merkezine göre yüksekliği (boyun oranı)
private const val PIN_HEIGHT_RATIO = 0.42f
// İğnenin yarıçapı (birim)
private const val PIN_RADIUS = 0.07f
