package com.rabis.yakamoz.core.theme

import android.app.Activity
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.annotation.StyleRes
import com.rabis.yakamoz.R
import com.rabis.yakamoz.domain.model.AppTheme

// Açılış ekranı, uygulamanın kodu çalışmadan önce sistem tarafından çizilir; o anda DataStore'daki tema okunamaz.
// Android 13 ve üstünde sisteme "bir sonraki açılışta bu açılış stilini kullan" denebilir ve sistem bunu hatırlar.
// Bu fonksiyon her tema seçiminde çağrılır, böylece bir sonraki açılış son seçilen temanın zemin rengiyle olur.
// Android 12 ve altında bu özellik yoktur, açılış ekranı nötr koyu renkte kalır (res/values/themes.xml).
fun Activity.rememberSplashTheme(theme: AppTheme) {
    // Sadece Android 13 ve üstünde
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        // Temanın açılış stilini sisteme bildir
        splashScreen.setSplashScreenTheme(theme.splashStyle())
    }
}

// Temanın açılış stili (res/values-v33/themes.xml). Stiller sadece Android 13 ve üstünde tanımlıdır.
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@StyleRes
private fun AppTheme.splashStyle(): Int = when (this) {
    // Ateş: koyu kömür zemin
    AppTheme.FIRE -> R.style.Theme_Yakamoz_Splash_Fire
    // Toprak: kraft kağıdı zemin
    AppTheme.EARTH -> R.style.Theme_Yakamoz_Splash_Earth
    // Su: gece laciverti zemin
    AppTheme.WATER -> R.style.Theme_Yakamoz_Splash_Water
    // Hava Alacakaranlık: koyu mor zemin
    AppTheme.AIR_DUSK -> R.style.Theme_Yakamoz_Splash_Dusk
    // Hava Gökyüzü: soluk gök mavisi zemin
    AppTheme.AIR_SKY -> R.style.Theme_Yakamoz_Splash_Sky
}
