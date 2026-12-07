package com.rabis.yakamoz.core.scene

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.util.rememberAnimationsEnabled
import com.rabis.yakamoz.domain.model.AppTheme

// Seçili temanın yaşayan sahnesi. Giriş ekranlarının ve ana iskeletin en arkasında durur.
// Temanın zemin rengini de kendisi boyar, böylece tema değişince zemin ile sahne birlikte solarak geçer.
// Tek bir saat kullanılır: sekme değiştirmek veya tema değiştirmek sahneyi baştan başlatmaz.
// Sahnenin üstünde doğrudan yazı duracaksa o yazı SceneTextScrim içine konmalıdır.
@Composable
fun ThemeScene(
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Seçili tema
    val theme = YakamozTheme.appTheme
    // Telefonda animasyonlar açık mı
    val animated = rememberAnimationsEnabled()
    // Ortak sahne saati (30 kare, arka planda durur). Ana iskeletin paylaşılan saati varsa o kullanılır.
    val time = rememberSharedSceneTime(animated = animated)
    // Tema değişince eski sahne solar, yenisi belirir
    Crossfade(
        // Hangi sahnenin çizileceği temaya bağlı
        targetState = theme,
        // Tüm alanı kapla
        modifier = modifier.fillMaxSize(),
        // Animasyonlar açıksa yumuşak geçiş, kapalıysa anında
        animationSpec = if (animated) tween(SCENE_CROSSFADE_MILLIS) else snap(),
        // Android Studio animasyon aracında görünen ad
        label = "themeScene"
    ) { sceneTheme ->
        // Sahneler tema renklerini MaterialTheme'den değil kendi temalarından alır,
        // çünkü geçiş sırasında eski sahne de kendi renkleriyle çizilmeye devam etmelidir.
        when (sceneTheme) {
            // Ateş: köz kıvılcımları
            AppTheme.FIRE -> FireScene(time = time, modifier = Modifier.fillMaxSize())
            // Toprak: toz zerreleri ve yaprak
            AppTheme.EARTH -> EarthScene(time = time, animated = animated, modifier = Modifier.fillMaxSize())
            // Su: yakamoz ışıkları ve yansımalar
            AppTheme.WATER -> WaterScene(time = time, modifier = Modifier.fillMaxSize())
            // Hava Alacakaranlık: yıldızlar, bulutlar, kayan yıldız
            AppTheme.AIR_DUSK -> DuskScene(time = time, animated = animated, modifier = Modifier.fillMaxSize())
            // Hava Gökyüzü: bulutlar ve güneş
            AppTheme.AIR_SKY -> SkyScene(time = time, modifier = Modifier.fillMaxSize())
        }
    }
}

// Tema değişince sahnelerin solarak geçiş süresi (milisaniye)
private const val SCENE_CROSSFADE_MILLIS = 600
