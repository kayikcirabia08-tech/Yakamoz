package com.rabis.yakamoz.core.avatar

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Path
import com.rabis.yakamoz.domain.model.Element
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// Ruhun çizildiği kare. Şekiller 0-1 arası birim koordinatlarla tanımlanır: (0,0) sol üst, (1,1) sağ alt.
// Bu sınıf birim koordinatları ekrandaki piksele çevirir, böylece aynı şekil her boyutta çizilebilir.
internal class BodyFrame(
    // Karenin sol kenarı (piksel)
    private val left: Float,
    // Karenin üst kenarı (piksel)
    val top: Float,
    // Karenin kenar uzunluğu (piksel)
    val size: Float
) {
    // Birim yatay konumu piksele çevirir
    fun x(u: Float): Float = left + u * size

    // Birim dikey konumu piksele çevirir
    fun y(v: Float): Float = top + v * size

    // Birim noktayı piksel noktaya çevirir
    fun at(u: Float, v: Float): Offset = Offset(x(u), y(v))

    // Birim uzunluğu piksele çevirir
    fun len(f: Float): Float = f * size
}

// Elementin gövde şeklini oluşturur (çizim önbelleğinde bir kez çağrılır, her karede değil)
internal fun buildBodyPath(element: Element, f: BodyFrame): Path = Path().apply {
    // Elemente göre şekil
    when (element) {
        // Ateş: iki yanında küçük alev dilleri olan, ucu yukarıda bir alev
        Element.FIRE -> {
            // Alevin tepe ucu
            moveTo(f.x(0.50f), f.y(0.02f))
            // Sağa doğru inen kenar
            cubicTo(f.x(0.58f), f.y(0.16f), f.x(0.66f), f.y(0.26f), f.x(0.72f), f.y(0.36f))
            // Sağdaki küçük alev dilinin ucu
            quadraticTo(f.x(0.78f), f.y(0.30f), f.x(0.80f), f.y(0.20f))
            // Sağ yanak
            cubicTo(f.x(0.92f), f.y(0.36f), f.x(0.96f), f.y(0.56f), f.x(0.92f), f.y(0.72f))
            // Sağ alt kavis
            cubicTo(f.x(0.88f), f.y(0.90f), f.x(0.70f), f.y(1.00f), f.x(0.50f), f.y(1.00f))
            // Sol alt kavis
            cubicTo(f.x(0.30f), f.y(1.00f), f.x(0.12f), f.y(0.90f), f.x(0.08f), f.y(0.72f))
            // Sol yanaktan soldaki alev dilinin ucuna
            cubicTo(f.x(0.04f), f.y(0.56f), f.x(0.10f), f.y(0.40f), f.x(0.22f), f.y(0.28f))
            // Alev dilinden içeri
            quadraticTo(f.x(0.26f), f.y(0.38f), f.x(0.30f), f.y(0.40f))
            // Tepeye geri dön
            cubicTo(f.x(0.36f), f.y(0.28f), f.x(0.44f), f.y(0.16f), f.x(0.50f), f.y(0.02f))
            // Şekli kapat
            close()
        }
        // Su: ucu yukarıda bir damla
        Element.WATER -> {
            // Damlanın ucu
            moveTo(f.x(0.50f), f.y(0.02f))
            // Sağ kenar
            cubicTo(f.x(0.58f), f.y(0.18f), f.x(0.92f), f.y(0.46f), f.x(0.92f), f.y(0.68f))
            // Sağ alt kavis
            cubicTo(f.x(0.92f), f.y(0.88f), f.x(0.74f), f.y(1.00f), f.x(0.50f), f.y(1.00f))
            // Sol alt kavis
            cubicTo(f.x(0.26f), f.y(1.00f), f.x(0.08f), f.y(0.88f), f.x(0.08f), f.y(0.68f))
            // Sol kenar
            cubicTo(f.x(0.08f), f.y(0.46f), f.x(0.42f), f.y(0.18f), f.x(0.50f), f.y(0.02f))
            // Şekli kapat
            close()
        }
        // Toprak: yuvarlak bir tohum (filizi ayrıca çizilir)
        Element.EARTH -> addOval(Rect(f.x(0.08f), f.y(0.30f), f.x(0.92f), f.y(1.00f)))
        // Hava: alt kısmı yuvarlak dikdörtgen, üstü üç kabarık daireden oluşan bulut
        Element.AIR -> {
            // Bulutun düz tabanı
            addRoundRect(RoundRect(Rect(f.x(0.06f), f.y(0.52f), f.x(0.94f), f.y(1.00f)), CornerRadius(f.len(0.24f))))
            // Sol kabarıklık
            addOval(circle(f.at(0.30f, 0.58f), f.len(0.22f)))
            // Orta (en büyük) kabarıklık
            addOval(circle(f.at(0.54f, 0.44f), f.len(0.28f)))
            // Sağ kabarıklık
            addOval(circle(f.at(0.76f, 0.60f), f.len(0.19f)))
        }
    }
}

// Gövdenin içindeki parlak kısım: ateşte iç alev, suda parlama, toprakta açık renkli karın. Havada yok.
internal fun buildCorePath(element: Element, f: BodyFrame): Path? = when (element) {
    // Ateş: gövdenin alt yarısında küçük bir iç alev
    Element.FIRE -> Path().apply {
        // İç alevin ucu
        moveTo(f.x(0.50f), f.y(0.40f))
        // Sağ kenar
        cubicTo(f.x(0.58f), f.y(0.54f), f.x(0.74f), f.y(0.66f), f.x(0.72f), f.y(0.80f))
        // Sağ alt
        cubicTo(f.x(0.70f), f.y(0.92f), f.x(0.60f), f.y(0.96f), f.x(0.50f), f.y(0.96f))
        // Sol alt
        cubicTo(f.x(0.40f), f.y(0.96f), f.x(0.30f), f.y(0.92f), f.x(0.28f), f.y(0.80f))
        // Sol kenar
        cubicTo(f.x(0.26f), f.y(0.66f), f.x(0.42f), f.y(0.54f), f.x(0.50f), f.y(0.40f))
        // Şekli kapat
        close()
    }
    // Su: sol üstte eğik bir parlama
    Element.WATER -> Path().apply { addOval(Rect(f.x(0.20f), f.y(0.44f), f.x(0.32f), f.y(0.64f))) }
    // Toprak: alt ortada açık renkli karın
    Element.EARTH -> Path().apply { addOval(Rect(f.x(0.24f), f.y(0.58f), f.x(0.76f), f.y(0.98f))) }
    // Hava: parlak kısım yok
    Element.AIR -> null
}

// Toprak ruhunun başındaki iki yapraklı filiz (sap ayrıca çizgi olarak çizilir)
internal fun buildSproutLeaves(f: BodyFrame): Path = Path().apply {
    // Sol yaprak
    addLeaf(base = f.at(0.50f, 0.17f), tip = f.at(0.26f, 0.06f), halfWidth = f.len(0.07f))
    // Sağ yaprak
    addLeaf(base = f.at(0.50f, 0.15f), tip = f.at(0.76f, 0.03f), halfWidth = f.len(0.08f))
}

// Yola, tabanından ucuna uzanan sivri bir yaprak ekler
internal fun Path.addLeaf(
    // Yaprağın bağlandığı nokta
    base: Offset,
    // Yaprağın ucu
    tip: Offset,
    // Yaprağın en geniş yerindeki yarı genişliği
    halfWidth: Float
) {
    // Tabandan uca yön
    val dx = tip.x - base.x
    // Tabandan uca yön (dikey)
    val dy = tip.y - base.y
    // Uzunluk
    val length = hypot(dx, dy)
    // Uzunluk sıfırsa çizilecek bir şey yok
    if (length == 0f) return
    // Yöne dik birim vektör, yarı genişlik kadar
    val nx = -dy / length * halfWidth
    // Yöne dik birim vektör (dikey)
    val ny = dx / length * halfWidth
    // Yaprağın orta noktası
    val mx = (base.x + tip.x) / 2f
    // Yaprağın orta noktası (dikey)
    val my = (base.y + tip.y) / 2f
    // Tabandan başla
    moveTo(base.x, base.y)
    // Bir kenardan uca kıvrıl
    quadraticTo(mx + nx * 2f, my + ny * 2f, tip.x, tip.y)
    // Diğer kenardan tabana dön
    quadraticTo(mx - nx * 2f, my - ny * 2f, base.x, base.y)
    // Şekli kapat
    close()
}

// Merkezi (0,0) olan bir kalp şekli oluşturur (çizilirken istenen yere taşınır)
internal fun buildHeartPath(size: Float): Path = Path().apply {
    // Kalbin alt ucu
    moveTo(0f, size * 0.35f)
    // Sol yarım
    cubicTo(-size * 0.55f, -size * 0.05f, -size * 0.30f, -size * 0.55f, 0f, -size * 0.22f)
    // Sağ yarım
    cubicTo(size * 0.30f, -size * 0.55f, size * 0.55f, -size * 0.05f, 0f, size * 0.35f)
    // Şekli kapat
    close()
}

// Beş köşeli yıldız şekli oluşturur
internal fun buildStarPath(
    // Yıldızın merkezi
    center: Offset,
    // Köşelerin merkeze uzaklığı
    outerRadius: Float,
    // İç girintilerin merkeze uzaklığı
    innerRadius: Float
): Path = Path().apply {
    // On nokta: sırayla dış köşe ve iç girinti
    for (i in 0 until STAR_POINTS * 2) {
        // Bu noktanın merkeze uzaklığı
        val radius = if (i % 2 == 0) outerRadius else innerRadius
        // Bu noktanın açısı (tepeden başlar)
        val angle = -PI / 2 + i * PI / STAR_POINTS
        // Noktanın yatay konumu
        val px = center.x + (radius * cos(angle)).toFloat()
        // Noktanın dikey konumu
        val py = center.y + (radius * sin(angle)).toFloat()
        // İlk noktaysa oradan başla, değilse çizgi çek
        if (i == 0) moveTo(px, py) else lineTo(px, py)
    }
    // Şekli kapat
    close()
}

// Merkezi ve yarıçapı verilen dairenin dikdörtgenini döndürür
private fun circle(center: Offset, radius: Float): Rect =
    // Merkezden yarıçap kadar her yöne
    Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius)

// Yıldızın köşe sayısı
private const val STAR_POINTS = 5
