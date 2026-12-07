package com.rabis.yakamoz.core.scene

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.random.Random

// Sahnelerde ve kutlama efektinde kullanılan şekiller (yaprak, bulut).
// Şekiller sadece ekran boyutu değişince bir kez oluşturulur, her karede sadece taşınır ve döndürülür.

// Verilen yolu, merkezi (0, 0) olan ve x ekseni boyunca uzanan bir yaprak şekline çevirir
internal fun buildLeafPath(
    // Doldurulacak yol (önceden oluşturulmuş, yeniden kullanılır)
    path: Path,
    // Yaprağın uzunluğu (piksel)
    length: Float
) {
    // Yaprağın yarı uzunluğu
    val half = length / 2f
    // Yaprağın yarı genişliği
    val width = length * LEAF_WIDTH_RATIO
    // Yolu boşalt
    path.reset()
    // Yaprağın sap ucundan başla
    path.moveTo(-half, 0f)
    // Üst kenar: sivri uca doğru kavis
    path.cubicTo(-half * 0.4f, -width, half * 0.4f, -width, half, 0f)
    // Alt kenar: sap ucuna geri kavis
    path.cubicTo(half * 0.4f, width, -half * 0.4f, width, -half, 0f)
    // Şekli kapat
    path.close()
}

// Verilen yolu, sol üst köşesi (0, 0) olan bir bulut şekline çevirir. Yüksekliği genişliğin yarısı kadardır.
internal fun buildCloudPath(
    // Doldurulacak yol (önceden oluşturulmuş, yeniden kullanılır)
    path: Path,
    // Bulutun genişliği (piksel)
    width: Float
) {
    // Kısa yazım için genişlik
    val w = width
    // Yolu boşalt
    path.reset()
    // Sol alttaki küçük kabarıklık
    path.addOval(Rect(0f, 0.22f * w, 0.42f * w, 0.5f * w))
    // Ortadaki en yüksek kabarıklık
    path.addOval(Rect(0.16f * w, 0.02f * w, 0.58f * w, 0.44f * w))
    // Sağ ortadaki kabarıklık
    path.addOval(Rect(0.4f * w, 0.1f * w, 0.8f * w, 0.46f * w))
    // Sağ alttaki küçük kabarıklık
    path.addOval(Rect(0.58f * w, 0.24f * w, w, 0.5f * w))
    // Altı düzleştiren gövde
    path.addRoundRect(RoundRect(0.12f * w, 0.3f * w, 0.88f * w, 0.5f * w, CornerRadius(0.1f * w)))
}

// Sahnede yatay olarak kayan tek bir bulutun sabit özellikleri
internal class SceneCloud(
    // Başlangıç yatay konumu (0..1)
    val x: Float,
    // Dikey konumu (ekran yüksekliğine oranla)
    val y: Float,
    // Boyu (1 temel bulut genişliği)
    val scale: Float,
    // Saniyede ekranın ne kadarı kadar kaydığı
    val speed: Float,
    // Saydamlığı
    val alpha: Float
)

// Bulutları sabit bir tohumla bir kez üretir
internal fun createClouds(
    // Bulut sayısı
    count: Int,
    // Rastgele sayı tohumu
    seed: Int,
    // En üst konum (ekran yüksekliğine oranla)
    minY: Float,
    // En alt konum (ekran yüksekliğine oranla)
    maxY: Float,
    // En küçük boy
    minScale: Float,
    // En büyük boy
    maxScale: Float,
    // Ekranı en hızlı geçme süresi (saniye)
    minTravelSeconds: Float,
    // Ekranı en yavaş geçme süresi (saniye)
    maxTravelSeconds: Float,
    // En düşük saydamlık
    minAlpha: Float,
    // En yüksek saydamlık
    maxAlpha: Float
): Array<SceneCloud> {
    // Sabit tohumlu rastgele sayı üreteci
    val random = Random(seed)
    // İki sınır arasında rastgele değer üreten küçük yardımcı
    fun between(min: Float, max: Float): Float = min + random.nextFloat() * (max - min)
    // İstenen sayıda bulut üret
    return Array(count) { index ->
        // Tek bir bulutun değerleri
        SceneCloud(
            // Bulutlar ekrana eşit aralıklarla dağılsın, üst üste binmesin
            x = (index + random.nextFloat() * 0.5f) / count,
            // Dikey konum
            y = between(minY, maxY),
            // Boy
            scale = between(minScale, maxScale),
            // Hız
            speed = 1f / between(minTravelSeconds, maxTravelSeconds),
            // Saydamlık
            alpha = between(minAlpha, maxAlpha)
        )
    }
}

// Bulutları soldan sağa kaydırarak çizer. Sağdan çıkan bulut soldan tekrar girer.
internal fun DrawScope.drawClouds(
    // Çizilecek bulutlar
    clouds: Array<SceneCloud>,
    // Temel bulut şekli (genişliği baseWidth)
    cloudPath: Path,
    // Temel bulut genişliği (piksel)
    baseWidth: Float,
    // Geçen süre (saniye)
    time: Float,
    // Bulut rengi
    color: Color
) {
    // Her bulutu sırayla çiz (indeksle dönülür, nesne oluşmaz)
    for (index in 0 until clouds.size) {
        // Sıradaki bulut
        val cloud = clouds[index]
        // Bu bulutun gerçek genişliği
        val cloudWidth = baseWidth * cloud.scale
        // Yatay konum: ekranın solundan tamamen dışarıdan başlayıp sağından tamamen çıkana kadar
        val left = fract(cloud.x + time * cloud.speed) * (size.width + cloudWidth) - cloudWidth
        // Dikey konum
        val top = cloud.y * size.height
        // Bulutu taşı, boyutlandır ve çiz (withTransform nesne oluşturmaz)
        withTransform({
            // Bulutun yerine taşı
            translate(left = left, top = top)
            // Bulutun boyuna getir, sol üst köşeden büyüt
            scale(scaleX = cloud.scale, scaleY = cloud.scale, pivot = Offset.Zero)
        }) {
            // Bulut şeklini doldur
            drawPath(path = cloudPath, color = color, alpha = cloud.alpha)
        }
    }
}

// Yaprağın genişliğinin uzunluğuna oranı
private const val LEAF_WIDTH_RATIO = 0.3f
