package com.rabis.yakamoz.core.room

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Odadaki eşyaların ortak şekil yardımcıları: yatay daire, duvar düzleminde daire ve dörtgen, silindir.
// Hepsi dünya koordinatı alır ve izometrik dönüşümle ekrana çevirir.

// Yatay bir düzlemde (zemin, masa üstü) verilen merkez ve yarıçapta daire. Ekranda elips görünür.
internal fun horizontalCircle(p: IsoProjection, cx: Float, cy: Float, z: Float, radius: Float): Path =
    // Çevredeki noktaları dünya koordinatında üret
    polygon { angle -> p.point(cx + radius * cos(angle), cy + radius * sin(angle), z) }

// Sol duvar düzleminde (x sabit) daire: merkez (y, z)
internal fun leftWallCircle(p: IsoProjection, x: Float, cy: Float, cz: Float, radius: Float): Path =
    // Çevredeki noktaları duvar düzleminde üret
    polygon { angle -> p.point(x, cy + radius * cos(angle), cz + radius * sin(angle)) }

// Sağ duvara paralel düzlemde (y sabit) daire: merkez (x, z). Masa saatinin kadranı gibi öne bakan yüzler için.
internal fun frontCircle(p: IsoProjection, y: Float, cx: Float, cz: Float, radius: Float): Path =
    // Çevredeki noktaları düzlemde üret
    polygon { angle -> p.point(cx + radius * cos(angle), y, cz + radius * sin(angle)) }

// Sol duvar düzleminde (x sabit) dörtgen: y0-y1 arası, z0-z1 arası
internal fun leftWallRect(p: IsoProjection, x: Float, y0: Float, y1: Float, z0: Float, z1: Float): Path =
    // Dört köşe
    p.quad(p.point(x, y0, z1), p.point(x, y1, z1), p.point(x, y1, z0), p.point(x, y0, z0))

// Sağ duvara paralel düzlemde (y sabit) dörtgen: x0-x1 arası, z0-z1 arası
internal fun frontRect(p: IsoProjection, y: Float, x0: Float, x1: Float, z0: Float, z1: Float): Path =
    // Dört köşe
    p.quad(p.point(x0, y, z1), p.point(x1, y, z1), p.point(x1, y, z0), p.point(x0, y, z0))

// Ekranda verilen merkez ve yarıçaplarda elips
internal fun screenOval(center: Offset, halfWidth: Float, halfHeight: Float): Path = Path().apply {
    // Elipsin çevrelediği dikdörtgen
    addOval(Rect(center.x - halfWidth, center.y - halfHeight, center.x + halfWidth, center.y + halfHeight))
}

// Listeye dik duran bir silindir ekler (kupa, mum, kaide): gövde ve üst yüz
internal fun MutableList<RoomFace>.addCylinder(
    // İzometrik dönüşüm
    p: IsoProjection,
    // Merkezin x'i
    cx: Float,
    // Merkezin y'si
    cy: Float,
    // Taban yüksekliği
    z0: Float,
    // Tepe yüksekliği
    z1: Float,
    // Yarıçap (dünya birimi)
    radius: Float,
    // Gövde rengi
    side: Color,
    // Üst yüz rengi
    top: Color
) {
    // Tabanın ekrandaki merkezi
    val bottom = p.point(cx, cy, z0)
    // Tepenin ekrandaki merkezi
    val peak = p.point(cx, cy, z1)
    // Yatay dairenin ekrandaki yarı genişliği
    val halfWidth = radius * ISO_CIRCLE_WIDTH * p.unit
    // Yatay dairenin ekrandaki yarı yüksekliği
    val halfHeight = radius * ISO_CIRCLE_HEIGHT * p.unit
    // Gövde: iki elips arasındaki dikdörtgen ve alttaki elips
    add(
        RoomFace(
            // Gövde yolu
            Path().apply {
                // Tepe ile taban arasındaki dikdörtgen
                addRect(Rect(peak.x - halfWidth, peak.y, bottom.x + halfWidth, bottom.y))
                // Tabanın yuvarlak alt kenarı
                addOval(Rect(bottom.x - halfWidth, bottom.y - halfHeight, bottom.x + halfWidth, bottom.y + halfHeight))
            },
            // Gövde rengi
            side
        )
    )
    // Üst yüz
    add(RoomFace(screenOval(peak, halfWidth, halfHeight), top))
}

// Açıya göre nokta üreten bir fonksiyondan kapalı çokgen oluşturur
private inline fun polygon(point: (Float) -> Offset): Path = Path().apply {
    // Çevredeki her nokta için
    for (i in 0..CIRCLE_SEGMENTS) {
        // Noktanın açısı
        val angle = (i * 2.0 * PI / CIRCLE_SEGMENTS).toFloat()
        // Noktanın ekrandaki konumu
        val o = point(angle)
        // İlk noktaysa oradan başla, değilse çizgi çek
        if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y)
    }
    // Kapat
    close()
}

// Yatay bir dairenin ekrandaki yarı genişlik oranı (cos30 x kök 2)
internal const val ISO_CIRCLE_WIDTH = 1.2247f

// Yatay bir dairenin ekrandaki yarı yükseklik oranı (sin30 x kök 2)
internal const val ISO_CIRCLE_HEIGHT = 0.7071f

// Yan yüzlerin koyulaşma oranı
internal const val SIDE_DARKEN = 0.15f

// Kenar yüzlerin koyulaşma oranı
internal const val EDGE_DARKEN = 0.28f

// Dairenin kaç parçayla çizileceği
private const val CIRCLE_SEGMENTS = 32
