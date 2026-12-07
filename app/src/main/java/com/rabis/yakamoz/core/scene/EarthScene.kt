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
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import com.rabis.yakamoz.core.theme.colorScheme
import com.rabis.yakamoz.core.theme.scenePalette
import com.rabis.yakamoz.domain.model.AppTheme
import kotlin.math.floor
import kotlin.math.sin

// TOPRAK sahnesi: kraft kağıdı zemin, sol üst köşeden vuran güneş ışığı, ışıkta süzülen toz zerreleri
// ve ara sıra yukarıdan sallanıp dönerek düşen bir yaprak.
@Composable
internal fun EarthScene(
    // Ortak sahne saati (saniye), sadece çizim sırasında okunur
    time: FloatState,
    // Animasyonlar açık mı (kapalıysa yaprak düşmez)
    animated: Boolean,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Toprak sahnesinin renkleri
    val palette = AppTheme.EARTH.scenePalette
    // Toprak temasının zemin rengi
    val background = AppTheme.EARTH.colorScheme.background
    // Toz zerreleri bir kez üretilir
    val motes = remember {
        // Zerre listesi
        createParticles(
            // Sayı
            count = MOTE_COUNT,
            // Tohum
            seed = MOTE_SEED,
            // En küçük yarıçap (dp)
            minRadiusDp = 0.9f,
            // En büyük yarıçap (dp)
            maxRadiusDp = 2.6f,
            // Çok yavaş süzülürler
            minTravelSeconds = 50f,
            // Ekranı en yavaş geçme süresi
            maxTravelSeconds = 110f,
            // En düşük saydamlık
            minAlpha = 0.45f,
            // En yüksek saydamlık
            maxAlpha = 0.9f
        )
    }
    // Sahneyi çizen boş alan
    Spacer(
        // Çizim ayarları
        modifier = modifier.drawWithCache {
            // Sol üst köşeden vuran güneş ışığı
            val sunlight = Brush.radialGradient(
                // Renkler: köşede sıcak krem, dışa doğru saydam
                colors = listOf(palette.glow, Color.Transparent),
                // Sol üst köşe
                center = Offset.Zero,
                // Işığın yarıçapı
                radius = size.maxDimension * SUNLIGHT_RADIUS
            )
            // Yaprağın uzunluğu (piksel)
            val leafLength = LEAF_LENGTH.toPx()
            // Yaprak şekli bir kez oluşturulur
            val leafPath = Path().also { path -> buildLeafPath(path, leafLength) }
            // Her karede çalışan çizim
            onDrawBehind {
                // Güncel zaman
                val t = time.floatValue
                // Zemin
                drawRect(color = background)
                // Güneş ışığı yavaşça nefes alır
                drawRect(brush = sunlight, alpha = 0.75f + 0.2f * sin(t * 0.35f))
                // Toz zerreleri (indeksle dönülür, nesne oluşmaz)
                for (index in 0 until motes.size) {
                    // Sıradaki zerre
                    val mote = motes[index]
                    // Dikey konum: çok yavaş yükselir
                    val y = fract(mote.y - t * mote.speed * 0.5f)
                    // Yatay konum: kendi yönünde süzülür ve salınır
                    val x = fract(mote.x + t * mote.speed * (mote.variant - 0.5f) + sin(t * mote.swaySpeed + mote.phase) * mote.sway)
                    // Parıltı (0..1)
                    val twinkle = wave01(t, mote.twinklePeriod, mote.phase)
                    // Zerrenin merkezi
                    val center = Offset(x * size.width, y * size.height)
                    // Yarıçap
                    val radius = mote.radiusDp.dp.toPx()
                    // Kenarlarda sönme
                    val fade = edgeFade(y, EDGE_FADE) * edgeFade(x, EDGE_FADE)
                    // Işıkta parlayan açık zerre mi, koyu toz mu
                    if (mote.variant > LIGHT_MOTE_SHARE) {
                        // Açık zerrenin saydamlığı
                        val alpha = mote.maxAlpha * (0.4f + 0.6f * twinkle) * fade
                        // Hale
                        drawCircle(color = palette.particleAlt, radius = radius * 3f, center = center, alpha = alpha * 0.35f)
                        // Çekirdek
                        drawCircle(color = palette.particleAlt, radius = radius, center = center, alpha = alpha)
                    } else {
                        // Koyu tozun saydamlığı
                        val alpha = mote.maxAlpha * (0.6f + 0.4f * twinkle) * fade
                        // Tek nokta
                        drawCircle(color = palette.particle, radius = radius, center = center, alpha = alpha)
                    }
                }
                // Animasyonlar kapalıysa yaprak düşmez
                if (!animated) return@onDrawBehind
                // Kaçıncı yaprak olduğu
                val cycle = floor(t / LEAF_CYCLE_SECONDS).toInt()
                // Bu yaprağın düşmeye başlamasından beri geçen süre
                val local = t - cycle * LEAF_CYCLE_SECONDS
                // Düşüş bittiyse sıradaki yaprağı bekle
                if (local >= LEAF_FALL_SECONDS) return@onDrawBehind
                // Düşüşün ilerlemesi (0..1)
                val progress = local / LEAF_FALL_SECONDS
                // Yaprağın başladığı yatay konum, her yaprakta farklı
                val startX = 0.1f + 0.8f * hash01(cycle, 1)
                // Rüzgârın yönü: sağa veya sola
                val direction = if (hash01(cycle, 2) > 0.5f) 1f else -1f
                // Sallanma
                val swing = sin(progress * TWO_PI * 1.6f)
                // Yatay konum: rüzgârla kayar ve sallanır
                val leafX = startX + direction * progress * 0.15f + swing * 0.06f
                // Dikey konum: ekranın üstünden altına
                val leafY = -0.05f + progress * 1.1f
                // Dönme açısı (derece)
                val rotation = direction * progress * 120f + swing * 40f
                // Renk: kiremit veya zeytin yeşili
                val leafColor = if (hash01(cycle, 3) > 0.5f) palette.silhouette else palette.highlight
                // Başta ve sonda yumuşakça belirip kaybolsun
                val alpha = 0.95f * edgeFade(progress, 0.08f)
                // Yaprağı yerine taşı ve döndür (withTransform nesne oluşturmaz)
                withTransform({
                    // Yaprağın konumuna taşı
                    translate(left = leafX * size.width, top = leafY * size.height)
                    // Kendi merkezi etrafında döndür
                    rotate(degrees = rotation, pivot = Offset.Zero)
                }) {
                    // Yaprak
                    drawPath(path = leafPath, color = leafColor, alpha = alpha)
                    // Yaprağın orta damarı ve sapı
                    drawLine(
                        // Zemin renginde ince çizgi
                        color = background,
                        // Sap ucu (yaprağın dışına taşar)
                        start = Offset(-leafLength * 0.6f, 0f),
                        // Damarın bittiği yer
                        end = Offset(leafLength * 0.38f, 0f),
                        // Çizgi kalınlığı
                        strokeWidth = leafLength * 0.06f,
                        // Saydamlık
                        alpha = alpha * 0.7f
                    )
                }
            }
        }
    )
}

// Toz zerresi sayısı
private const val MOTE_COUNT = 28
// Desenin her açılışta aynı olması için sabit tohum
private const val MOTE_SEED = 11
// Güneş ışığının yarıçapı (ekranın uzun kenarına oranla)
private const val SUNLIGHT_RADIUS = 0.9f
// Kenarlarda zerrenin söndüğü bölge
private const val EDGE_FADE = 0.06f
// Bu değerden büyük çeşitlilikteki zerreler açık ve parlak çizilir
private const val LIGHT_MOTE_SHARE = 0.55f
// Yaprağın uzunluğu
private val LEAF_LENGTH = 22.dp
// İki yaprak arasındaki süre (saniye)
private const val LEAF_CYCLE_SECONDS = 16f
// Bir yaprağın düşüş süresi (saniye)
private const val LEAF_FALL_SECONDS = 10f
