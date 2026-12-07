package com.rabis.yakamoz.core.scene

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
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
import kotlin.math.sin

// HAVA GÖKYÜZÜ sahnesi: üstte koyulaşan gündüz göğü, sağ üst köşede nabız gibi atan güneş,
// çok yavaş dönen güneş ışınları, güneşin çevresinde parlayan ışıltılar ve geçen beyaz bulutlar.
@Composable
internal fun SkyScene(
    // Ortak sahne saati (saniye), sadece çizim sırasında okunur
    time: FloatState,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Gökyüzü sahnesinin renkleri
    val palette = AppTheme.AIR_SKY.scenePalette
    // Gökyüzü temasının zemin rengi
    val background = AppTheme.AIR_SKY.colorScheme.background
    // Güneşin çevresindeki ışıltılar bir kez üretilir
    val sparkles = remember {
        // Işıltı listesi
        createParticles(
            // Sayı
            count = SPARKLE_COUNT,
            // Tohum
            seed = SPARKLE_SEED,
            // En küçük yarıçap (dp)
            minRadiusDp = 0.9f,
            // En büyük yarıçap (dp)
            maxRadiusDp = 2f,
            // Işıltılar yer değiştirmez, hız kullanılmaz
            minTravelSeconds = 1f,
            // Hız kullanılmaz
            maxTravelSeconds = 1f,
            // Parlak ışıltılar
            minAlpha = 0.7f,
            // En parlak hali tam opak
            maxAlpha = 1f,
            // En hızlı parlama
            minTwinkleSeconds = 1.5f,
            // En yavaş parlama
            maxTwinkleSeconds = 4f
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
            minY = 0.1f,
            // En alt konum
            maxY = 0.6f,
            // En küçük boy
            minScale = 0.7f,
            // En büyük boy
            maxScale = 1.3f,
            // Ekranı en hızlı geçme süresi
            minTravelSeconds = 70f,
            // Ekranı en yavaş geçme süresi
            maxTravelSeconds = 140f,
            // En düşük saydamlık
            minAlpha = 0.75f,
            // En yüksek saydamlık
            maxAlpha = 0.95f
        )
    }
    // Sahneyi çizen boş alan
    Spacer(
        // Çizim ayarları
        modifier = modifier.drawWithCache {
            // Gök: üstte koyu mavi, aşağıda zemine karışır
            val skyBrush = Brush.verticalGradient(
                // Renkler: koyu maviden saydama
                colors = listOf(palette.silhouette, Color.Transparent),
                // Ekranın üstünden
                startY = 0f,
                // Ekranın ortasının biraz altına kadar
                endY = size.height * SKY_GRADIENT_END
            )
            // Güneşin merkezi: sağ üst köşe
            val sunCenter = Offset(size.width * SUN_X, size.height * SUN_Y)
            // Güneş parıltısının yarıçapı
            val sunRadius = size.minDimension * SUN_RADIUS
            // Güneş: turuncu merkez, sarı parıltı, dışa doğru saydam
            val sunBrush = Brush.radialGradient(
                // Merkez turuncu
                0f to palette.highlight,
                // Hemen dışı sarı
                0.12f to palette.glow,
                // Ortası yarı saydam sarı
                0.45f to palette.glow.copy(alpha = 0.35f),
                // Kenarı tamamen saydam
                1f to Color.Transparent,
                // Gradyanın merkezi
                center = sunCenter,
                // Gradyanın yarıçapı
                radius = sunRadius
            )
            // Temel bulut genişliği
            val cloudWidth = size.width * CLOUD_WIDTH_RATIO
            // Bulut şekli bir kez oluşturulur
            val cloudPath = Path().also { path -> buildCloudPath(path, cloudWidth) }
            // Güneş ışınlarının kalınlığı
            val rayWidth = 10.dp.toPx()
            // Her karede çalışan çizim
            onDrawBehind {
                // Güncel zaman
                val t = time.floatValue
                // Zemin
                drawRect(color = background)
                // Gök gradyanı
                drawRect(brush = skyBrush)
                // Güneşin nabzı
                val pulse = 0.85f + 0.15f * sin(t * 0.6f)
                // Güneş parıltısı
                drawCircle(brush = sunBrush, radius = sunRadius, center = sunCenter, alpha = pulse)
                // Işınların dönme açısı (derece), çok yavaş
                val rotation = t * RAY_DEGREES_PER_SECOND
                // Güneş ışınları
                for (ray in 0 until RAY_COUNT) {
                    // Bu ışının açısı (radyan)
                    val angle = ((rotation + ray * 360f / RAY_COUNT) * PI / 180f).toFloat()
                    // Yön (yatay)
                    val dirX = cos(angle)
                    // Yön (dikey)
                    val dirY = sin(angle)
                    // Işının güneşe yakın ucu
                    val inner = sunRadius * 0.18f
                    // Işının uzak ucu, her ışın kendi temposunda uzayıp kısalır
                    val outer = sunRadius * (0.5f + 0.15f * wave01(t, 4f, ray.toFloat()))
                    // Işın
                    drawLine(
                        // Soluk sarı
                        color = palette.particleAlt,
                        // Güneşe yakın uç
                        start = Offset(sunCenter.x + dirX * inner, sunCenter.y + dirY * inner),
                        // Uzak uç
                        end = Offset(sunCenter.x + dirX * outer, sunCenter.y + dirY * outer),
                        // Kalınlık
                        strokeWidth = rayWidth,
                        // Yuvarlak uçlar
                        cap = StrokeCap.Round,
                        // Saydamlık
                        alpha = 0.4f
                    )
                }
                // Güneşin çevresindeki ışıltılar (indeksle dönülür, nesne oluşmaz)
                for (index in 0 until sparkles.size) {
                    // Sıradaki ışıltı
                    val sparkle = sparkles[index]
                    // Parlama (0..1)
                    val twinkle = wave01(t, sparkle.twinklePeriod, sparkle.phase)
                    // Saydamlık
                    val alpha = sparkle.maxAlpha * twinkle
                    // Konum: güneşin çevresindeki sağ üst bölge
                    val center = Offset((0.5f + 0.5f * sparkle.x) * size.width, (0.02f + 0.35f * sparkle.y) * size.height)
                    // Yarıçap
                    val radius = sparkle.radiusDp.dp.toPx()
                    // Işın uzunluğu: parlarken uzar
                    val ray = radius * (2f + 3f * twinkle)
                    // Yatay ışın
                    drawLine(color = palette.particle, start = Offset(center.x - ray, center.y), end = Offset(center.x + ray, center.y), strokeWidth = radius * 0.6f, cap = StrokeCap.Round, alpha = alpha)
                    // Dikey ışın
                    drawLine(color = palette.particle, start = Offset(center.x, center.y - ray), end = Offset(center.x, center.y + ray), strokeWidth = radius * 0.6f, cap = StrokeCap.Round, alpha = alpha)
                    // Merkez
                    drawCircle(color = palette.particle, radius = radius, center = center, alpha = alpha)
                }
                // Beyaz bulutlar
                drawClouds(clouds = clouds, cloudPath = cloudPath, baseWidth = cloudWidth, time = t, color = palette.particle)
            }
        }
    )
}

// Işıltı sayısı
private const val SPARKLE_COUNT = 12
// Işıltı deseninin tohumu
private const val SPARKLE_SEED = 31
// Bulut sayısı
private const val CLOUD_COUNT = 4
// Bulut deseninin tohumu
private const val CLOUD_SEED = 9
// Gök gradyanının bittiği yükseklik (ekran yüksekliğine oranla)
private const val SKY_GRADIENT_END = 0.6f
// Güneşin yatay konumu (ekran genişliğine oranla)
private const val SUN_X = 0.86f
// Güneşin dikey konumu (ekran yüksekliğine oranla)
private const val SUN_Y = 0.05f
// Güneş parıltısının yarıçapı (ekranın kısa kenarına oranla)
private const val SUN_RADIUS = 0.6f
// Güneş ışını sayısı
private const val RAY_COUNT = 8
// Işınların saniyedeki dönüşü (derece)
private const val RAY_DEGREES_PER_SECOND = 3f
// Temel bulut genişliğinin ekran genişliğine oranı
private const val CLOUD_WIDTH_RATIO = 0.5f
