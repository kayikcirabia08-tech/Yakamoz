package com.rabis.yakamoz.core.room

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import kotlin.math.min

// İzometrik çizim: oda üç boyutlu bir dünya gibi tanımlanır ama gerçek 3D kullanılmaz.
// Dünyadaki her nokta (x, y, z) basit bir formülle ekrandaki bir noktaya çevrilir:
// x ekranda sağ aşağı, y sol aşağı, z yukarı gider. Böylece oda çapraz yukarıdan bakılıyormuş gibi görünür.
// Örnek: zemindeki (0,0,0) köşesi odanın en arkasındaki köşedir, (10,10,0) bize en yakın köşedir.
internal class IsoProjection(
    // Dünyanın (0,0,0) noktasının ekrandaki yatay konumu
    private val originX: Float,
    // Dünyanın (0,0,0) noktasının ekrandaki dikey konumu
    private val originY: Float,
    // Dünyadaki bir birimin ekrandaki uzunluğu (piksel)
    val unit: Float
) {
    // Dünyadaki noktayı ekrandaki noktaya çevirir
    fun point(x: Float, y: Float, z: Float): Offset = Offset(
        // Yatay: x sağa, y sola
        originX + (x - y) * COS30 * unit,
        // Dikey: x ve y aşağı, z yukarı
        originY + (x + y) * SIN30 * unit - z * unit
    )

    // Dört dünya noktasından kapalı bir yüzey yolu oluşturur
    fun quad(
        // Birinci köşe
        a: Offset,
        // İkinci köşe
        b: Offset,
        // Üçüncü köşe
        c: Offset,
        // Dördüncü köşe
        d: Offset
    ): Path = Path().apply {
        // Birinci köşeden başla
        moveTo(a.x, a.y)
        // İkinci köşe
        lineTo(b.x, b.y)
        // Üçüncü köşe
        lineTo(c.x, c.y)
        // Dördüncü köşe
        lineTo(d.x, d.y)
        // Kapat
        close()
    }

    // Dünyanın başlangıç noktası (dx, dy, 0) noktasına kaydırılmış aynı ölçekli bir dönüşüm döndürür.
    // Ortak odada her masa istasyonu kendi köşesine göre çizilsin diye kullanılır.
    fun offsetBy(dx: Float, dy: Float): IsoProjection {
        // Yeni başlangıç noktasının ekrandaki yeri
        val origin = point(dx, dy, 0f)
        // Aynı ölçekle yeni dönüşüm
        return IsoProjection(originX = origin.x, originY = origin.y, unit = unit)
    }

    // Verilen noktadan başlayan ve verilen oranda küçültülmüş yeni dönüşüm (ortak odada küçük masa istasyonları için)
    fun scaledAt(x: Float, y: Float, scale: Float): IsoProjection {
        // Yeni başlangıç noktasının ekrandaki yeri
        val origin = point(x, y, 0f)
        // Aynı yönde, küçük birimle
        return IsoProjection(originX = origin.x, originY = origin.y, unit = unit * scale)
    }

    // Sınıfa ait yardımcılar
    companion object {
        // Odanın tamamını verilen alana ortalanmış ve sığdırılmış şekilde yerleştirir
        fun fit(width: Float, height: Float): IsoProjection {
            // Odanın ekrandaki genişliği (birim cinsinden)
            val unitsWide = (ROOM_SIZE + WALL_THICKNESS) * 2f * COS30
            // Odanın ekrandaki yüksekliği (birim cinsinden)
            val unitsTall = ROOM_SIZE + WALL_HEIGHT + 2f * WALL_THICKNESS
            // Alana sığan en büyük birim
            val unit = min(width / unitsWide, height / unitsTall)
            // Oda dikeyde ortalansın diye başlangıç noktasının yüksekliği
            val originY = height / 2f - (ROOM_SIZE - WALL_HEIGHT) * unit / 2f
            // Yatayda tam ortada
            return IsoProjection(originX = width / 2f, originY = originY, unit = unit)
        }
    }
}

// Odanın tek renkli bir yüzeyi (çizim sırasıyla listede durur)
internal class RoomFace(
    // Yüzeyin şekli
    val path: Path,
    // Yüzeyin rengi
    val color: Color
)

// Listeye izometrik bir kutu ekler: üst yüzü ve bize bakan iki yan yüzü.
// Arkadaki üç yüz zaten görünmediği için çizilmez.
internal fun MutableList<RoomFace>.addBox(
    // İzometrik dönüşüm
    p: IsoProjection,
    // Kutunun en küçük x'i
    x0: Float,
    // Kutunun en küçük y'si
    y0: Float,
    // Kutunun tabanı
    z0: Float,
    // Kutunun en büyük x'i
    x1: Float,
    // Kutunun en büyük y'si
    y1: Float,
    // Kutunun tepesi
    z1: Float,
    // Üst yüzün rengi
    top: Color,
    // Sol ön yüzün (y en büyük) rengi
    front: Color,
    // Sağ ön yüzün (x en büyük) rengi
    side: Color
) {
    // Sol ön yüz
    add(RoomFace(p.quad(p.point(x0, y1, z1), p.point(x1, y1, z1), p.point(x1, y1, z0), p.point(x0, y1, z0)), front))
    // Sağ ön yüz
    add(RoomFace(p.quad(p.point(x1, y0, z1), p.point(x1, y1, z1), p.point(x1, y1, z0), p.point(x1, y0, z0)), side))
    // Üst yüz
    add(RoomFace(p.quad(p.point(x0, y0, z1), p.point(x1, y0, z1), p.point(x1, y1, z1), p.point(x0, y1, z1)), top))
}

// 30 derecenin kosinüsü (izometrik eğim)
internal const val COS30 = 0.8660254f

// 30 derecenin sinüsü (izometrik eğim)
internal const val SIN30 = 0.5f

// Zeminin bir kenarının uzunluğu (dünya birimi)
internal const val ROOM_SIZE = 10f

// Duvarların yüksekliği (dünya birimi)
internal const val WALL_HEIGHT = 7.5f

// Duvarların ve zeminin kalınlığı (dünya birimi)
internal const val WALL_THICKNESS = 0.4f
