package com.rabis.yakamoz.feature.auth

import android.os.SystemClock
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.util.rememberAnimationsEnabled
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

// Ekranda yavaşça yukarı süzülen, parlayıp sönen yakamoz ışıkları.
// Renkleri temanın accent renginden gelir. Pil için şu önlemler alınır:
// - Saniyede en fazla 30 kare çizilir (ışıklar çok yavaş olduğu için fark edilmez)
// - Zaman değeri sadece çizim aşamasında okunur, ekran her karede yeniden kurulmaz
// - Uygulama arka plandayken veya ekran kapalıyken döngü tamamen durur
// - Her karede yeni nesne oluşturulmaz, sadece daireler çizilir
// Telefonda animasyonlar kapalıysa ışıklar hareketsiz bir desen olarak kalır.
@Composable
fun YakamozLights(
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Işıkların rengi: temanın vurgu rengi
    val color = YakamozTheme.extendedColors.accent
    // Telefonun animasyon ayarı
    val animationsEnabled = rememberAnimationsEnabled()
    // Işıkların başlangıç değerleri bir kez üretilir, ekran yeniden çizilse de değişmez
    val lights = remember { createLights() }
    // Animasyonun saniye cinsinden zamanı. Sadece çizim aşamasında okunur.
    val time = remember { mutableFloatStateOf(0f) }
    // Ekranın yaşam döngüsü (ön planda mı, arka planda mı)
    val lifecycleOwner = LocalLifecycleOwner.current
    // Animasyon döngüsü: animasyon ayarı veya yaşam döngüsü sahibi değişince yeniden başlar
    LaunchedEffect(animationsEnabled, lifecycleOwner) {
        // Animasyonlar kapalıysa döngüyü hiç başlatma, ışıklar olduğu yerde kalır
        if (!animationsEnabled) return@LaunchedEffect
        // Döngü sadece ekran görünürken (STARTED) çalışsın, arka plana geçince dursun
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            // Kaldığı yerden devam etmek için başlangıç anını geçen süre kadar geriye al
            val startMillis = SystemClock.uptimeMillis() - (time.floatValue * MILLIS_PER_SECOND).toLong()
            // Ekran görünür kaldığı sürece dön
            while (true) {
                // Bir sonraki kareye kadar bekle (yaklaşık 30 kare/saniye)
                delay(FRAME_INTERVAL_MILLIS)
                // Geçen süreyi saniyeye çevirip kaydet, bu sadece yeniden çizimi tetikler
                time.floatValue = (SystemClock.uptimeMillis() - startMillis) / MILLIS_PER_SECOND
            }
        }
    }
    // Işıkları çizen boş alan. drawBehind içindeki kod sadece çizim aşamasında çalışır.
    Spacer(
        // Alanın görünüm ayarları
        modifier = modifier
            // Tüm alanı kapla
            .fillMaxSize()
            // Arka plana ışıkları çiz
            .drawBehind {
                // Güncel zamanı oku (zaman değişince sadece bu çizim tekrarlanır)
                val t = time.floatValue
                // Her ışığı sırayla çiz. Dizi üzerinde indeksle dönülür, böylece her karede yeni nesne oluşmaz.
                for (index in 0 until lights.size) {
                    // Sıradaki ışık
                    val light = lights[index]
                    // Dikey konum: zamanla yukarı çıkar, üstten çıkınca alttan tekrar girer (0..1 arası)
                    val rawY = light.startY - t * light.riseSpeed
                    // Ondalık kısmı alarak 0..1 aralığında tut
                    val y = rawY - floor(rawY)
                    // Yatay konum: başlangıç yerinin etrafında hafifçe sağa sola salınır
                    val x = light.startX + sin(t * light.swaySpeed + light.phase) * light.swayAmount
                    // Parıltı: 0 ile 1 arasında yavaşça artıp azalan değer
                    val twinkle = HALF + HALF * sin(t * TWO_PI / light.twinklePeriod + light.phase)
                    // Ekranın üst ve alt kenarında ışık yavaşça kaybolsun, aniden belirmesin
                    val edgeFade = minOf(y / EDGE_FADE, (1f - y) / EDGE_FADE, 1f)
                    // Bu karedeki saydamlık: en düşük parlaklık + parıltı payı, kenarda sönümlenmiş
                    val alpha = light.maxAlpha * (MIN_TWINKLE + (1f - MIN_TWINKLE) * twinkle) * edgeFade
                    // Işığın ekrandaki merkezi (Offset bellek ayırmayan bir değer tipidir)
                    val center = Offset(x * size.width, y * size.height)
                    // Çekirdek yarıçapını piksele çevir
                    val radius = light.radius.toPx()
                    // Geniş ve soluk hale (parıltı etkisi)
                    drawCircle(color = color, radius = radius * GLOW_SCALE, center = center, alpha = alpha * GLOW_ALPHA)
                    // Küçük ve parlak çekirdek
                    drawCircle(color = color, radius = radius, center = center, alpha = alpha)
                }
            }
    )
}

// Tek bir yakamoz ışığının sabit özellikleri. Konumlar ekranın genişlik/yüksekliğine oranla (0..1) tutulur.
private class Light(
    // Başlangıç yatay konumu (0 sol kenar, 1 sağ kenar)
    val startX: Float,
    // Başlangıç dikey konumu (0 üst kenar, 1 alt kenar)
    val startY: Float,
    // Çekirdeğin yarıçapı
    val radius: Dp,
    // Saniyede ekran yüksekliğinin ne kadarı kadar yukarı çıktığı
    val riseSpeed: Float,
    // Sağa sola salınma genişliği (ekran genişliğine oranla)
    val swayAmount: Float,
    // Salınma hızı (radyan/saniye)
    val swaySpeed: Float,
    // Bir parlayıp sönme döngüsünün süresi (saniye)
    val twinklePeriod: Float,
    // Işıklar aynı anda parlamasın diye her birine farklı başlangıç açısı
    val phase: Float,
    // Işığın ulaşabileceği en yüksek saydamlık
    val maxAlpha: Float
)

// Işıkları sabit bir tohumla üretir. Tohum sabit olduğu için desen her açılışta aynıdır.
private fun createLights(): Array<Light> {
    // Sabit tohumlu rastgele sayı üreteci
    val random = Random(LIGHT_SEED)
    // İstenen sayıda ışık üret
    return Array(LIGHT_COUNT) {
        // Tek bir ışığın değerleri
        Light(
            // Ekranın herhangi bir yerinde başla
            startX = random.nextFloat(),
            // Ekranın herhangi bir yüksekliğinde başla
            startY = random.nextFloat(),
            // 1.5dp ile 3.5dp arası çekirdek
            radius = (MIN_RADIUS_DP + random.nextFloat() * (MAX_RADIUS_DP - MIN_RADIUS_DP)).dp,
            // Ekranı 40 ile 90 saniye arasında bir sürede baştan sona geç
            riseSpeed = 1f / (MIN_RISE_SECONDS + random.nextFloat() * (MAX_RISE_SECONDS - MIN_RISE_SECONDS)),
            // Ekran genişliğinin %1'i ile %3'ü arasında salın
            swayAmount = MIN_SWAY + random.nextFloat() * (MAX_SWAY - MIN_SWAY),
            // Yavaş salınım
            swaySpeed = MIN_SWAY_SPEED + random.nextFloat() * (MAX_SWAY_SPEED - MIN_SWAY_SPEED),
            // 3 ile 7 saniye arasında bir parlama döngüsü
            twinklePeriod = MIN_TWINKLE_SECONDS + random.nextFloat() * (MAX_TWINKLE_SECONDS - MIN_TWINKLE_SECONDS),
            // Rastgele başlangıç açısı
            phase = random.nextFloat() * TWO_PI,
            // Yazıların okunurluğunu bozmamak için saydamlık 0.35 ile 0.7 arasında sınırlı
            maxAlpha = MIN_ALPHA + random.nextFloat() * (MAX_ALPHA - MIN_ALPHA)
        )
    }
}

// Ekrandaki ışık sayısı
private const val LIGHT_COUNT = 20
// Desenin her açılışta aynı olması için sabit tohum
private const val LIGHT_SEED = 7
// İki kare arasındaki bekleme (33 ms, yaklaşık 30 kare/saniye)
private const val FRAME_INTERVAL_MILLIS = 33L
// Milisaniyeyi saniyeye çevirme katsayısı
private const val MILLIS_PER_SECOND = 1000f
// Tam tur (2π)
private const val TWO_PI = (2 * PI).toFloat()
// Sinüsü 0..1 aralığına taşımak için kullanılan yarım
private const val HALF = 0.5f
// Işık en sönük anında bile en yüksek parlaklığının bu kadarını korur
private const val MIN_TWINKLE = 0.25f
// Ekranın üst ve alt kenarında ışığın söndüğü bölgenin yüksekliği (ekranın %8'i)
private const val EDGE_FADE = 0.08f
// Hale yarıçapının çekirdeğe oranı
private const val GLOW_SCALE = 4f
// Halenin çekirdeğe göre saydamlık oranı
private const val GLOW_ALPHA = 0.18f
// Çekirdek yarıçapının alt sınırı (dp)
private const val MIN_RADIUS_DP = 1.5f
// Çekirdek yarıçapının üst sınırı (dp)
private const val MAX_RADIUS_DP = 3.5f
// Ekranı baştan sona geçme süresinin alt sınırı (saniye)
private const val MIN_RISE_SECONDS = 40f
// Ekranı baştan sona geçme süresinin üst sınırı (saniye)
private const val MAX_RISE_SECONDS = 90f
// Salınma genişliğinin alt sınırı
private const val MIN_SWAY = 0.01f
// Salınma genişliğinin üst sınırı
private const val MAX_SWAY = 0.03f
// Salınma hızının alt sınırı (radyan/saniye)
private const val MIN_SWAY_SPEED = 0.2f
// Salınma hızının üst sınırı (radyan/saniye)
private const val MAX_SWAY_SPEED = 0.5f
// Parlama döngüsünün alt sınırı (saniye)
private const val MIN_TWINKLE_SECONDS = 3f
// Parlama döngüsünün üst sınırı (saniye)
private const val MAX_TWINKLE_SECONDS = 7f
// En yüksek saydamlığın alt sınırı
private const val MIN_ALPHA = 0.35f
// En yüksek saydamlığın üst sınırı
private const val MAX_ALPHA = 0.7f
