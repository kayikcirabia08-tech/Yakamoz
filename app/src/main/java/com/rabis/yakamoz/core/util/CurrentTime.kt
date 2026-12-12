package com.rabis.yakamoz.core.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay

// Ekranda zamana bağlı bilgileri ("çalışıyor", "12 dk kaldı") tazelemek için şu anki zamanı verir.
// Sadece belirli aralıklarla güncellenir ve uygulama arka plandayken durur (pil dostu). Okuma harcamaz.
@Composable
fun rememberCurrentTimeMillis(
    // Güncelleme aralığı (milisaniye)
    periodMillis: Long = DEFAULT_PERIOD_MILLIS
): Long {
    // Şu anki zaman
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    // Ekranın yaşam döngüsü
    val lifecycleOwner = LocalLifecycleOwner.current
    // Ekran görünürken döngüyü çalıştır
    LaunchedEffect(lifecycleOwner, periodMillis) {
        // Uygulama öndeyken (STARTED) çalış, arka plana geçince dur
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            // Sonsuz döngü (yaşam döngüsü durunca iptal edilir)
            while (true) {
                // Zamanı güncelle
                now = System.currentTimeMillis()
                // Bir sonraki güncellemeye kadar bekle
                delay(periodMillis)
            }
        }
    }
    // Güncel zaman
    return now
}

// Varsayılan güncelleme aralığı: 30 saniye
private const val DEFAULT_PERIOD_MILLIS = 30_000L
