package com.rabis.yakamoz.core.util

import android.content.ContentResolver
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

// Telefonda animasyonlar açık mı, kapalı mı söyler ve ayar değişince kendiliğinden güncellenir.
// "Animasyonları kaldır" (Erişilebilirlik) veya "Animatör süre ölçeği: kapalı" (Geliştirici seçenekleri)
// açıkken false döner. Süsleme amaçlı sürekli animasyonlar bu değer false ise durmalıdır.
@Composable
fun rememberAnimationsEnabled(): Boolean {
    // Sistem ayarlarına erişmek için bağlam
    val context = LocalContext.current
    // Ayarları okuyan sistem nesnesi
    val resolver = context.contentResolver
    // Animasyon durumunu ekranın hatırladığı bir değer olarak tut, ilk değeri hemen oku
    var enabled by remember(resolver) { mutableStateOf(readAnimationsEnabled(resolver)) }
    // Ekran açık kaldığı sürece ayar değişikliklerini dinle
    DisposableEffect(resolver) {
        // Ayar değişince çağrılacak dinleyici (ana iş parçacığında çalışır)
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            // Animasyon ayarı değişti
            override fun onChange(selfChange: Boolean) {
                // Yeni değeri oku ve ekranı güncelle
                enabled = readAnimationsEnabled(resolver)
            }
        }
        // Animatör süre ölçeği ayarının adresi
        val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        // Dinleyiciyi bu ayar için kaydet
        resolver.registerContentObserver(uri, false, observer)
        // Ekran kapanınca dinleyiciyi kaldır, bellek sızıntısı olmasın
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    // Güncel değeri döndür
    return enabled
}

// Animatör süre ölçeğini doğrudan sistem ayarından okur. Ölçek 0 ise animasyonlar kapalıdır.
private fun readAnimationsEnabled(resolver: ContentResolver): Boolean =
    // Ayar hiç yazılmamışsa varsayılan ölçek 1'dir (animasyonlar açık)
    Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
