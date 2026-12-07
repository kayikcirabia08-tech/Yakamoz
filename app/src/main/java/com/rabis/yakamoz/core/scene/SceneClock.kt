package com.rabis.yakamoz.core.scene

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

// Yaşayan sahnelerin ortak saati: sahnenin başından beri geçen süre (saniye).
// Pil için şu önlemler alınır:
// - Saniyede en fazla 30 kez güncellenir (sahneler yavaş olduğu için fark edilmez)
// - Değer sadece çizim aşamasında okunmalıdır, böylece ekran her karede yeniden kurulmaz, sadece yeniden çizilir
// - Uygulama arka plandayken veya ekran kapalıyken döngü tamamen durur, öne gelince kaldığı yerden devam eder
// animated false ise (telefonda animasyonlar kapalı) saat hiç başlamaz ve sahne hareketsiz kalır.
@Composable
fun rememberSceneTime(
    // Sahne hareket etsin mi
    animated: Boolean
): FloatState {
    // Geçen süre. Başlangıçta 0, animasyon kapalıysa hep 0 kalır.
    val time = remember { mutableFloatStateOf(0f) }
    // Ekranın yaşam döngüsü (ön planda mı, arka planda mı)
    val lifecycleOwner = LocalLifecycleOwner.current
    // Animasyon döngüsü: animasyon ayarı veya yaşam döngüsü sahibi değişince yeniden başlar
    LaunchedEffect(animated, lifecycleOwner) {
        // Animasyonlar kapalıysa döngüyü hiç başlatma
        if (!animated) return@LaunchedEffect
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
    // Saati döndür
    return time
}

// Ekranın tamamında paylaşılan sahne saati. Ana iskelet tek bir saat kurup buraya koyar; arka plandaki sahne,
// odanın penceresi ve avatar aynı saati kullanır. Böylece kaç sahne çizilirse çizilsin saniyede en fazla 30 güncelleme olur.
// Sağlanmadıysa (ör. giriş ekranları) null'dur ve her sahne kendi saatini kurar.
val LocalSceneTime = staticCompositionLocalOf<FloatState?> { null }

// Paylaşılan saat varsa onu, yoksa kendi saatini döndürür.
// Paylaşılan saat varken kendi saati hiç başlamaz (pil harcamaz).
@Composable
fun rememberSharedSceneTime(
    // Sahne hareket etsin mi
    animated: Boolean
): FloatState {
    // Ekranın paylaşılan saati (yoksa null)
    val shared = LocalSceneTime.current
    // Kendi saati: sadece paylaşılan saat yoksa çalışır
    val own = rememberSceneTime(animated = animated && shared == null)
    // Paylaşılan saat öncelikli
    return shared ?: own
}

// İki kare arasındaki bekleme (33 ms, yaklaşık 30 kare/saniye)
private const val FRAME_INTERVAL_MILLIS = 33L

// Milisaniyeyi saniyeye çevirme katsayısı
private const val MILLIS_PER_SECOND = 1000f
