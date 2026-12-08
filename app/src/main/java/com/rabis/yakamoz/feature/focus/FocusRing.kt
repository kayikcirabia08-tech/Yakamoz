package com.rabis.yakamoz.feature.focus

import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.rabis.yakamoz.core.scene.rememberSharedSceneTime
import com.rabis.yakamoz.core.util.rememberAnimationsEnabled
import com.rabis.yakamoz.domain.model.FocusPhase

// Sayacın büyük halkası. Odakta süre geçtikçe boşalır, molada dinlendikçe dolar.
// Pil: halkanın akıcı hareketi ekranın paylaşılan sahne saatiyle (saniyede en fazla 30 kez) çizilir,
// kalan süre sadece çizim aşamasında okunur, ekran her karede yeniden oluşturulmaz.
// "Animasyonları kaldır" açıkken halka sadece saniyede bir (yazı değişince) adım atar.
@Composable
fun FocusRing(
    // Dönem (renk ve dolma yönü)
    phase: FocusPhase,
    // Kalan sürenin toplam süreye oranı (0-1). Çizim sırasında çağrılır, böylece her an güncel olur.
    remainingFraction: () -> Float,
    // Sayaç çalışıyor mu (sadece çalışırken akıcı çizilir)
    running: Boolean,
    // Kalan saniye: değiştikçe halka yeniden çizilir (animasyonlar kapalıyken tek güncelleme yolu)
    secondsLeft: Long,
    // Görünüm ayarları (boyut dışarıdan verilir)
    modifier: Modifier = Modifier
) {
    // Telefonda animasyonlar açık mı
    val animated = rememberAnimationsEnabled()
    // Paylaşılan sahne saati
    val time = rememberSharedSceneTime(animated = animated)
    // Halkanın boş kısmının rengi
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    // Yayın rengi: odakta ana renk, molada üçüncül renk
    val arcColor = if (phase.isBreak) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
    // Akıcı çizilmiyorsa (duraklatılmış, hazır veya animasyonlar kapalı) saniye değişince çizim yenilensin
    key(if (running && animated) SMOOTH_KEY else secondsLeft) {
        // Çizim alanı
        Spacer(
            // Alanın ayarları
            modifier = modifier.drawWithCache {
                // Halka kalınlığı
                val strokeWidth = size.minDimension * STROKE_RATIO
                // Yarıçap (kalınlık taşmasın)
                val radius = (size.minDimension - strokeWidth) / 2f
                // Merkez
                val center = Offset(size.width / 2f, size.height / 2f)
                // Yayı çevreleyen karenin sol üst köşesi
                val topLeft = Offset(center.x - radius, center.y - radius)
                // Yayı çevreleyen karenin boyutu
                val arcSize = Size(radius * 2f, radius * 2f)
                // Boş kısmın çizgisi
                val trackStroke = Stroke(width = strokeWidth)
                // Yayın çizgisi (yuvarlak uçlu)
                val arcStroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                // Her çizimde
                onDrawBehind {
                    // Çalışırken ve animasyon açıkken saati oku: halka saniyede en fazla 30 kez yeniden çizilir
                    if (running && animated) time.floatValue
                    // Kalan oran
                    val remaining = remainingFraction().coerceIn(0f, 1f)
                    // Görünen oran: odakta kalan süre (boşalır), molada geçen süre (dolar)
                    val shown = if (phase.isBreak) 1f - remaining else remaining
                    // Boş kısım
                    drawCircle(trackColor, radius = radius, center = center, style = trackStroke)
                    // Yay yoksa çizme (yuvarlak uç tek nokta bırakmasın)
                    if (shown <= 0f) return@onDrawBehind
                    // Yay, saatin 12 yönünden saat yönünde
                    drawArc(
                        // Renk
                        color = arcColor,
                        // En üstten başla
                        startAngle = START_ANGLE,
                        // Oran kadar
                        sweepAngle = FULL_CIRCLE * shown,
                        // Merkeze çizgi çekme
                        useCenter = false,
                        // Konum
                        topLeft = topLeft,
                        // Boyut
                        size = arcSize,
                        // Çizgi
                        style = arcStroke
                    )
                }
            }
        )
    }
}

// Akıcı çizimde anahtar sabit kalır (yenileme sahne saatinden gelir)
private const val SMOOTH_KEY = -1L

// Halka kalınlığının alana oranı
private const val STROKE_RATIO = 0.06f

// Yayın başladığı açı (en üst)
private const val START_ANGLE = -90f

// Tam daire (derece)
private const val FULL_CIRCLE = 360f
