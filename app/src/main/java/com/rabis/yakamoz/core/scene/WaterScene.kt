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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.rabis.yakamoz.core.theme.colorScheme
import com.rabis.yakamoz.core.theme.scenePalette
import com.rabis.yakamoz.domain.model.AppTheme
import kotlin.math.sin

// SU sahnesi: gece laciverti zemin, üstte yavaşça dalgalanan ışık yansımaları
// ve ekran boyunca yukarı süzülen, parlayıp sönen yakamoz ışıkları (giriş ekranındaki ışıklar).
@Composable
internal fun WaterScene(
    // Ortak sahne saati (saniye), sadece çizim sırasında okunur
    time: FloatState,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Su sahnesinin renkleri
    val palette = AppTheme.WATER.scenePalette
    // Su temasının zemin rengi
    val background = AppTheme.WATER.colorScheme.background
    // Yakamoz ışıkları bir kez üretilir
    val lights = remember {
        // Işık listesi
        createParticles(
            // Sayı
            count = LIGHT_COUNT,
            // Tohum
            seed = LIGHT_SEED,
            // En küçük yarıçap (dp)
            minRadiusDp = 1.5f,
            // En büyük yarıçap (dp)
            maxRadiusDp = 3.5f,
            // Ekranı 40-90 saniyede geçerler
            minTravelSeconds = 40f,
            // Ekranı en yavaş geçme süresi
            maxTravelSeconds = 90f,
            // Parlak ışıklar
            minAlpha = 0.5f,
            // En parlak hali
            maxAlpha = 0.95f
        )
    }
    // Sahneyi çizen boş alan
    Spacer(
        // Çizim ayarları
        modifier = modifier.drawWithCache {
            // Üstten vuran yumuşak indigo parıltı (ay ışığı gibi)
            val topGlow = Brush.radialGradient(
                // Renkler: merkezde indigo, dışa doğru saydam
                colors = listOf(palette.glow, Color.Transparent),
                // Ekranın üst ortası
                center = Offset(size.width / 2f, 0f),
                // Parıltının yarıçapı
                radius = size.maxDimension * TOP_GLOW_RADIUS
            )
            // Yansıma çizgisi için yeniden kullanılan yol (her karede sıfırlanır, yeni nesne oluşmaz)
            val reflectionPath = Path()
            // İnce ve parlak çizgi
            val thinStroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
            // Geniş ve soluk hale çizgisi
            val wideStroke = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
            // Her karede çalışan çizim
            onDrawBehind {
                // Güncel zaman
                val t = time.floatValue
                // Zemin
                drawRect(color = background)
                // Üstteki parıltı yavaşça nefes alır
                drawRect(brush = topGlow, alpha = 0.22f + 0.08f * sin(t * 0.4f))
                // Üç yansıma çizgisi
                for (line in 0 until REFLECTION_LINES) {
                    // Çizginin ortalama yüksekliği
                    val baseY = size.height * (0.1f + line * 0.08f)
                    // Dalga yüksekliği
                    val amplitude = size.height * 0.01f
                    // Yolu boşalt
                    reflectionPath.reset()
                    // Önceki nokta çizgide miydi (çizgi parça parça, ışık kırıntısı gibi görünsün)
                    var previousVisible = false
                    // Çizgiyi soldan sağa küçük parçalarla oluştur
                    for (segment in 0..REFLECTION_SEGMENTS) {
                        // Yatay konum (0..1)
                        val xRatio = segment / REFLECTION_SEGMENTS.toFloat()
                        // Dikey konum: yavaşça kayan dalga
                        val y = baseY + amplitude * sin(xRatio * TWO_PI * (1.5f + line * 0.4f) + t * (0.5f + line * 0.15f) + line)
                        // Bu parça görünür mü: parçalar zamanla yavaşça yer değiştirir
                        val visible = sin(xRatio * 9f + line * 2f + t * 0.3f) > 0.15f
                        // Görünürse önceki noktaya bağla, değilse kalemi kaldır
                        if (visible && previousVisible) {
                            // Çizgiyi devam ettir
                            reflectionPath.lineTo(xRatio * size.width, y)
                        } else {
                            // Kalemi bu noktaya taşı
                            reflectionPath.moveTo(xRatio * size.width, y)
                        }
                        // Bu parçanın durumunu sonraki için sakla
                        previousVisible = visible
                    }
                    // Işıltı: her çizgi kendi temposunda parlar
                    val shimmer = wave01(t, 5f + line * 1.7f, line * 1.3f)
                    // Geniş ve soluk hale
                    drawPath(path = reflectionPath, color = palette.silhouette, alpha = 0.06f + 0.06f * shimmer, style = wideStroke)
                    // İnce ve parlak çizgi
                    drawPath(path = reflectionPath, color = palette.silhouette, alpha = 0.3f + 0.4f * shimmer, style = thinStroke)
                }
                // Yakamoz ışıkları (indeksle dönülür, nesne oluşmaz)
                for (index in 0 until lights.size) {
                    // Sıradaki ışık
                    val light = lights[index]
                    // Dikey konum: yukarı süzülür, üstten çıkınca alttan girer
                    val y = fract(light.y - t * light.speed)
                    // Yatay konum: hafifçe sağa sola salınır
                    val x = light.x + sin(t * light.swaySpeed + light.phase) * light.sway
                    // Parıltı (0..1)
                    val twinkle = wave01(t, light.twinklePeriod, light.phase)
                    // Saydamlık: en sönük anında bile biraz görünür, üst ve alt kenarda söner
                    val alpha = light.maxAlpha * (MIN_TWINKLE + (1f - MIN_TWINKLE) * twinkle) * edgeFade(y, EDGE_FADE)
                    // Işığın merkezi
                    val center = Offset(x * size.width, y * size.height)
                    // Yarıçap
                    val radius = light.radiusDp.dp.toPx()
                    // Renk: çoğu lavanta, bazıları camgöbeği
                    val color = if (light.variant < CYAN_SHARE) palette.particleAlt else palette.particle
                    // Geniş ve soluk hale
                    drawCircle(color = color, radius = radius * HALO_SCALE, center = center, alpha = alpha * HALO_ALPHA)
                    // Parlak çekirdek
                    drawCircle(color = color, radius = radius, center = center, alpha = alpha)
                    // En parlak ışıkların beyazımsı merkezi
                    if (light.variant > BRIGHT_SHARE) {
                        // Küçük parlak nokta
                        drawCircle(color = palette.highlight, radius = radius * 0.45f, center = center, alpha = alpha)
                    }
                }
            }
        }
    )
}

// Yakamoz ışığı sayısı
private const val LIGHT_COUNT = 22
// Desenin her açılışta aynı olması için sabit tohum
private const val LIGHT_SEED = 7
// Yansıma çizgisi sayısı
private const val REFLECTION_LINES = 3
// Bir yansıma çizgisinin kaç küçük parçadan oluştuğu
private const val REFLECTION_SEGMENTS = 40
// Üst parıltının yarıçapı (ekranın uzun kenarına oranla)
private const val TOP_GLOW_RADIUS = 0.7f
// Işığın en sönük anında koruduğu parlaklık oranı
private const val MIN_TWINKLE = 0.3f
// Üst ve alt kenarda ışığın söndüğü bölge
private const val EDGE_FADE = 0.08f
// Camgöbeği ışıkların oranı
private const val CYAN_SHARE = 0.3f
// Beyazımsı merkezli ışıkların sınırı
private const val BRIGHT_SHARE = 0.8f
// Halenin çekirdeğe göre boyu
private const val HALO_SCALE = 4f
// Halenin çekirdeğe göre saydamlığı
private const val HALO_ALPHA = 0.2f
