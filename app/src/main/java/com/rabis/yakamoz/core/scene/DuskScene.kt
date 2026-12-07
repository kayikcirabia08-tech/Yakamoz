package com.rabis.yakamoz.core.scene

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.rabis.yakamoz.core.theme.colorScheme
import com.rabis.yakamoz.core.theme.scenePalette
import com.rabis.yakamoz.domain.model.AppTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

// HAVA ALACAKARANLIK sahnesi: koyu mor gök, altta gün batımı pembesi ufuk, yanıp sönen yıldızlar,
// yavaşça kayan bulut siluetleri ve ara sıra geçen şeftali renkli bir kayan yıldız.
@Composable
internal fun DuskScene(
    // Ortak sahne saati (saniye), sadece çizim sırasında okunur
    time: FloatState,
    // Animasyonlar açık mı (kapalıysa kayan yıldız geçmez)
    animated: Boolean,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Alacakaranlık sahnesinin renkleri
    val palette = AppTheme.AIR_DUSK.scenePalette
    // Alacakaranlık temasının zemin rengi
    val background = AppTheme.AIR_DUSK.colorScheme.background
    // Yıldızlar bir kez üretilir (hareket etmezler, sadece yanıp sönerler)
    val stars = remember {
        // Yıldız listesi
        createParticles(
            // Sayı
            count = STAR_COUNT,
            // Tohum
            seed = STAR_SEED,
            // En küçük yarıçap (dp)
            minRadiusDp = 0.7f,
            // En büyük yarıçap (dp)
            maxRadiusDp = 2f,
            // Yıldızlar yer değiştirmez, hız kullanılmaz
            minTravelSeconds = 1f,
            // Hız kullanılmaz
            maxTravelSeconds = 1f,
            // Parlak yıldızlar
            minAlpha = 0.6f,
            // En parlak hali tam opak
            maxAlpha = 1f,
            // En hızlı yanıp sönme
            minTwinkleSeconds = 2f,
            // En yavaş yanıp sönme
            maxTwinkleSeconds = 6f
        )
    }
    // Bulutlar bir kez üretilir
    val clouds = remember {
        // Bulut listesi
        createClouds(
            // Sayı
            count = CLOUD_COUNT,
            // Tohum
            seed = CLOUD_SEED,
            // En üst konum
            minY = 0.12f,
            // En alt konum
            maxY = 0.5f,
            // En küçük boy
            minScale = 0.8f,
            // En büyük boy
            maxScale = 1.3f,
            // Ekranı en hızlı geçme süresi
            minTravelSeconds = 90f,
            // Ekranı en yavaş geçme süresi
            maxTravelSeconds = 160f,
            // En düşük saydamlık
            minAlpha = 0.6f,
            // En yüksek saydamlık
            maxAlpha = 0.85f
        )
    }
    // Sahneyi çizen boş alan
    Spacer(
        // Çizim ayarları
        modifier = modifier.drawWithCache {
            // Ufkun başladığı yükseklik
            val horizonTop = size.height * HORIZON_START
            // Ufuk parıltısı: yukarıda saydam, altta pembe
            val horizonBrush = Brush.verticalGradient(
                // Renkler: saydamdan pembeye
                colors = listOf(Color.Transparent, palette.glow),
                // Gradyanın başladığı yer
                startY = horizonTop,
                // Gradyanın bittiği yer
                endY = size.height
            )
            // Ufuk alanının boyutu
            val horizonSize = Size(size.width, size.height - horizonTop)
            // Temel bulut genişliği
            val cloudWidth = size.width * CLOUD_WIDTH_RATIO
            // Bulut şekli bir kez oluşturulur
            val cloudPath = Path().also { path -> buildCloudPath(path, cloudWidth) }
            // Kayan yıldızın baş kalınlığı
            val headWidth = 2.5.dp.toPx()
            // Her karede çalışan çizim
            onDrawBehind {
                // Güncel zaman
                val t = time.floatValue
                // Zemin
                drawRect(color = background)
                // Ufuktaki gün batımı parıltısı
                drawRect(brush = horizonBrush, topLeft = Offset(0f, horizonTop), size = horizonSize, alpha = 0.24f + 0.06f * sin(t * 0.25f))
                // Yıldızlar (indeksle dönülür, nesne oluşmaz)
                for (index in 0 until stars.size) {
                    // Sıradaki yıldız
                    val star = stars[index]
                    // Yanıp sönme (0..1)
                    val twinkle = wave01(t, star.twinklePeriod, star.phase)
                    // Saydamlık
                    val alpha = star.maxAlpha * (0.25f + 0.75f * twinkle)
                    // Yıldızın merkezi: ekranın üst bölümünde
                    val center = Offset(star.x * size.width, star.y * STAR_AREA * size.height)
                    // Yarıçap: parlarken biraz büyür
                    val radius = star.radiusDp.dp.toPx() * (0.8f + 0.3f * twinkle)
                    // Renk: çoğu sıcak beyaz, bazıları pembe
                    val color = if (star.variant > PINK_SHARE) palette.particleAlt else palette.particle
                    // Yıldızın kendisi
                    drawCircle(color = color, radius = radius, center = center, alpha = alpha)
                    // En parlak yıldızlarda hale ve artı biçiminde ışın
                    if (star.variant > SPARKLE_SHARE) {
                        // Hale
                        drawCircle(color = color, radius = radius * 4f, center = center, alpha = alpha * 0.22f)
                        // Işın uzunluğu
                        val ray = radius * 4f
                        // Yatay ışın
                        drawLine(color = color, start = Offset(center.x - ray, center.y), end = Offset(center.x + ray, center.y), strokeWidth = radius * 0.45f, alpha = alpha * 0.6f)
                        // Dikey ışın
                        drawLine(color = color, start = Offset(center.x, center.y - ray), end = Offset(center.x, center.y + ray), strokeWidth = radius * 0.45f, alpha = alpha * 0.6f)
                    }
                }
                // Bulut siluetleri yıldızların önünden geçer
                drawClouds(clouds = clouds, cloudPath = cloudPath, baseWidth = cloudWidth, time = t, color = palette.silhouette)
                // Animasyonlar kapalıysa kayan yıldız geçmez
                if (!animated) return@onDrawBehind
                // Kaçıncı kayan yıldız olduğu
                val cycle = floor(t / SHOOTING_CYCLE_SECONDS).toInt()
                // Bu kayan yıldızın başlamasından beri geçen süre
                val local = t - cycle * SHOOTING_CYCLE_SECONDS
                // Geçiş bittiyse sıradakini bekle
                if (local >= SHOOTING_DURATION_SECONDS) return@onDrawBehind
                // Geçişin ilerlemesi (0..1)
                val progress = local / SHOOTING_DURATION_SECONDS
                // Başlangıç noktası, her seferinde farklı
                val startX = (0.3f + 0.6f * hash01(cycle, 11)) * size.width
                // Başlangıç yüksekliği
                val startY = (0.04f + 0.22f * hash01(cycle, 12)) * size.height
                // Yön açısı: sol aşağıya doğru, 145-170 derece arası
                val angle = ((145f + 25f * hash01(cycle, 13)) * PI / 180f).toFloat()
                // Yön (yatay)
                val dirX = cos(angle)
                // Yön (dikey)
                val dirY = sin(angle)
                // Toplam kat edilen yol
                val travel = size.width * 0.5f
                // Başın şu anki konumu (yatay)
                val headX = startX + dirX * travel * progress
                // Başın şu anki konumu (dikey)
                val headY = startY + dirY * travel * progress
                // Başta belirip sonda sönen parlaklık
                val fade = sin(progress * PI.toFloat())
                // Kuyruğun uzunluğu
                val tail = size.width * 0.18f
                // Kuyruk: parlaklığı ve kalınlığı giderek azalan kısa çizgiler (gradyan fırçası oluşturmamak için)
                for (segment in 0 until TAIL_SEGMENTS) {
                    // Parçanın başlangıç oranı
                    val from = segment / TAIL_SEGMENTS.toFloat()
                    // Parçanın bitiş oranı
                    val to = (segment + 1) / TAIL_SEGMENTS.toFloat()
                    // Kuyruk parçası
                    drawLine(
                        // Şeftali rengi
                        color = palette.highlight,
                        // Parçanın başa yakın ucu
                        start = Offset(headX - dirX * tail * from, headY - dirY * tail * from),
                        // Parçanın kuyruğa yakın ucu
                        end = Offset(headX - dirX * tail * to, headY - dirY * tail * to),
                        // Kuyruğa doğru incelir
                        strokeWidth = headWidth * (1f - from),
                        // Yuvarlak uçlar
                        cap = StrokeCap.Round,
                        // Kuyruğa doğru söner
                        alpha = fade * (1f - from)
                    )
                }
                // Başın çevresindeki hale
                drawCircle(color = palette.highlight, radius = headWidth * 3f, center = Offset(headX, headY), alpha = fade * 0.3f)
                // Parlak baş
                drawCircle(color = palette.particle, radius = headWidth * 0.8f, center = Offset(headX, headY), alpha = fade)
            }
        }
    )
}

// Yıldız sayısı
private const val STAR_COUNT = 42
// Yıldız deseninin tohumu
private const val STAR_SEED = 23
// Bulut sayısı
private const val CLOUD_COUNT = 3
// Bulut deseninin tohumu
private const val CLOUD_SEED = 5
// Yıldızların dağıldığı alan (ekranın üstten %65'i)
private const val STAR_AREA = 0.65f
// Pembe yıldızların sınırı
private const val PINK_SHARE = 0.75f
// Işınlı parlak yıldızların sınırı
private const val SPARKLE_SHARE = 0.9f
// Ufuk parıltısının başladığı yükseklik (ekran yüksekliğine oranla)
private const val HORIZON_START = 0.55f
// Temel bulut genişliğinin ekran genişliğine oranı
private const val CLOUD_WIDTH_RATIO = 0.55f
// İki kayan yıldız arasındaki süre (saniye)
private const val SHOOTING_CYCLE_SECONDS = 14f
// Bir kayan yıldızın geçiş süresi (saniye)
private const val SHOOTING_DURATION_SECONDS = 1.2f
// Kuyruk parçası sayısı
private const val TAIL_SEGMENTS = 6
