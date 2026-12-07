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
import androidx.compose.ui.unit.dp
import com.rabis.yakamoz.core.theme.colorScheme
import com.rabis.yakamoz.core.theme.scenePalette
import com.rabis.yakamoz.domain.model.AppTheme
import kotlin.math.sin
import kotlin.math.sqrt

// ATEŞ sahnesi: koyu kömür zemin, alt kenarda titreşen sıcak parıltı ve yukarı süzülen köz kıvılcımları.
// Kıvılcımlar alttan doğar, yükseldikçe küçülüp söner, bazıları hızlı hızlı titrer.
@Composable
internal fun FireScene(
    // Ortak sahne saati (saniye), sadece çizim sırasında okunur
    time: FloatState,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Ateş sahnesinin renkleri
    val palette = AppTheme.FIRE.scenePalette
    // Ateş temasının zemin rengi
    val background = AppTheme.FIRE.colorScheme.background
    // Kıvılcımlar bir kez üretilir
    val embers = remember {
        // Kıvılcım listesi
        createParticles(
            // Sayı
            count = EMBER_COUNT,
            // Tohum
            seed = EMBER_SEED,
            // En küçük yarıçap (dp)
            minRadiusDp = 1.4f,
            // En büyük yarıçap (dp)
            maxRadiusDp = 3.2f,
            // Ekranı 14-28 saniyede geçerler (yakamoz ışıklarından hızlı)
            minTravelSeconds = 14f,
            // Ekranı en yavaş geçme süresi
            maxTravelSeconds = 28f,
            // Parlak kıvılcımlar
            minAlpha = 0.75f,
            // En parlak hali tam opak
            maxAlpha = 1f,
            // Hızlı titreme (saniyenin altında)
            minTwinkleSeconds = 0.5f,
            // En yavaş titreme
            maxTwinkleSeconds = 2f
        )
    }
    // Sahneyi çizen boş alan
    Spacer(
        // Çizim ayarları
        modifier = modifier.drawWithCache {
            // Parıltının başladığı yükseklik
            val glowTop = size.height * (1f - GLOW_HEIGHT_RATIO)
            // Alt kenardaki parıltı: yukarıda saydam, altta sıcak kırmızı (sadece boyut değişince oluşturulur)
            val glowBrush = Brush.verticalGradient(
                // Renkler: saydamdan sıcak kırmızıya
                colors = listOf(Color.Transparent, palette.glow),
                // Gradyanın başladığı yer
                startY = glowTop,
                // Gradyanın bittiği yer
                endY = size.height
            )
            // Parıltı alanının boyutu
            val glowSize = Size(size.width, size.height - glowTop)
            // Her karede çalışan çizim
            onDrawBehind {
                // Güncel zaman (sadece burada okunur, ekran yeniden kurulmaz)
                val t = time.floatValue
                // Zemin
                drawRect(color = background)
                // Köz nefesi: iki farklı hızdaki sinüsün toplamı düzensiz bir titreşim verir
                val flicker = (0.6f + 0.25f * sin(t * 1.3f) + 0.15f * sin(t * 3.7f + 1f)).coerceIn(0f, 1f)
                // Alt kenardaki sıcak parıltı
                drawRect(brush = glowBrush, topLeft = Offset(0f, glowTop), size = glowSize, alpha = GLOW_MAX_ALPHA * flicker)
                // Her kıvılcımı çiz (indeksle dönülür, nesne oluşmaz)
                for (index in 0 until embers.size) {
                    // Sıradaki kıvılcım
                    val ember = embers[index]
                    // Dikey konum: yukarı çıkar, üstten çıkınca alttan tekrar doğar (0 üst, 1 alt)
                    val y = fract(ember.y - t * ember.speed)
                    // Yaşam: altta 1, tepede 0. Yükseldikçe küçülür ve söner.
                    val life = sqrt(y)
                    // Yatay konum: salınır ve yükseldikçe hafifçe bir yana kayar
                    val x = ember.x + sin(t * ember.swaySpeed + ember.phase) * ember.sway +
                        (1f - y) * EMBER_DRIFT * (ember.variant - 0.5f)
                    // Titreşim
                    val flickerAlpha = FLICKER_MIN + (1f - FLICKER_MIN) * wave01(t, ember.twinklePeriod, ember.phase)
                    // Alt kenarda doğarken aniden belirmesin
                    val birthFade = ((1f - y) / BIRTH_FADE).coerceAtMost(1f)
                    // Bu karedeki saydamlık
                    val alpha = ember.maxAlpha * flickerAlpha * life * birthFade
                    // Yarıçap: yükseldikçe küçülür
                    val radius = ember.radiusDp.dp.toPx() * (MIN_SIZE + (1f - MIN_SIZE) * life)
                    // Kıvılcımın merkezi
                    val center = Offset(x * size.width, y * size.height)
                    // Renk: kehribar veya kızıl
                    val color = if (ember.variant < AMBER_SHARE) palette.particle else palette.particleAlt
                    // Geniş ve soluk hale
                    drawCircle(color = color, radius = radius * HALO_SCALE, center = center, alpha = alpha * HALO_ALPHA)
                    // Parlak çekirdek
                    drawCircle(color = color, radius = radius, center = center, alpha = alpha)
                    // En sıcak kıvılcımların akkor merkezi
                    if (ember.variant < WHITE_HOT_SHARE) {
                        // Küçük akkor nokta
                        drawCircle(color = palette.highlight, radius = radius * 0.5f, center = center, alpha = alpha)
                    }
                }
            }
        }
    )
}

// Kıvılcım sayısı
private const val EMBER_COUNT = 30
// Desenin her açılışta aynı olması için sabit tohum
private const val EMBER_SEED = 17
// Parıltının ekran yüksekliğine oranı
private const val GLOW_HEIGHT_RATIO = 0.4f
// Parıltının en yüksek saydamlığı
private const val GLOW_MAX_ALPHA = 0.5f
// Kıvılcımın yükselirken yana kayma miktarı
private const val EMBER_DRIFT = 0.12f
// Titreşimin en sönük anı
private const val FLICKER_MIN = 0.55f
// Doğarken belirme bölgesi (ekranın alt %6'sı)
private const val BIRTH_FADE = 0.06f
// Tepedeki en küçük boy oranı
private const val MIN_SIZE = 0.4f
// Kehribar renkli kıvılcımların oranı
private const val AMBER_SHARE = 0.55f
// Akkor merkezli kıvılcımların oranı
private const val WHITE_HOT_SHARE = 0.2f
// Halenin çekirdeğe göre boyu
private const val HALO_SCALE = 3.5f
// Halenin çekirdeğe göre saydamlığı
private const val HALO_ALPHA = 0.22f
