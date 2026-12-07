package com.rabis.yakamoz.core.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.rabis.yakamoz.domain.model.AppTheme

// Uygulamanın tema fonksiyonu. İçine verilen tüm ekranlar seçili temanın renk,
// şekil, yazı ve boşluk değerlerini kullanır.
// Dinamik renk (duvar kağıdından renk alma) bilerek kullanılmaz ve sistemin koyu mod
// ayarına bakılmaz, çünkü her temanın açık ya da koyu olması sabittir.
@Composable
fun YakamozTheme(
    // Kullanılacak tema (Ateş, Toprak, Su, Hava)
    appTheme: AppTheme,
    // Bu temayla çizilecek ekran içeriği
    content: @Composable () -> Unit
) {
    // Seçili temaya uygun Material renk şemasını seç
    val colorScheme: ColorScheme = appTheme.colorScheme
    // Seçili temaya uygun ek renkleri seç
    val extendedColors: YakamozExtendedColors = appTheme.extendedColors
    // Ek renkleri ve boşlukları alt ekranların erişebileceği şekilde sağla
    CompositionLocalProvider(
        // Seçili temanın ek renkleri
        LocalExtendedColors provides extendedColors,
        // Standart boşluk değerleri
        LocalSpacing provides YakamozSpacing(),
        // Seçili tema (yaşayan sahne hangi sahneyi çizeceğini buradan öğrenir)
        LocalAppTheme provides appTheme
    ) {
        // Material bileşenlerinin kullanacağı renk, yazı ve şekilleri ayarla
        MaterialTheme(
            // Renk şeması
            colorScheme = colorScheme,
            // Yazı stilleri
            typography = Typography,
            // Köşe yuvarlaklıkları
            shapes = YakamozShapes,
            // Ekran içeriği
            content = content
        )
    }
}

// Temanın Material renk şeması. Hem YakamozTheme hem de tema seçicideki önizlemeler bunu kullanır.
internal val AppTheme.colorScheme: ColorScheme
    // Temaya göre doğru renk şemasını seç
    get() = when (this) {
        // Ateş teması renkleri
        AppTheme.FIRE -> FireColorScheme
        // Toprak teması renkleri
        AppTheme.EARTH -> EarthColorScheme
        // Su teması renkleri
        AppTheme.WATER -> WaterColorScheme
        // Hava Alacakaranlık teması renkleri
        AppTheme.AIR_DUSK -> AirDuskColorScheme
        // Hava Gökyüzü teması renkleri
        AppTheme.AIR_SKY -> AirSkyColorScheme
    }

// Temanın Material'da bulunmayan ek renkleri (vurgu, başarı, uyarı)
internal val AppTheme.extendedColors: YakamozExtendedColors
    // Temaya göre doğru ek renkleri seç
    get() = when (this) {
        // Ateş teması ek renkleri
        AppTheme.FIRE -> FireExtendedColors
        // Toprak teması ek renkleri
        AppTheme.EARTH -> EarthExtendedColors
        // Su teması ek renkleri
        AppTheme.WATER -> WaterExtendedColors
        // Hava Alacakaranlık teması ek renkleri
        AppTheme.AIR_DUSK -> AirDuskExtendedColors
        // Hava Gökyüzü teması ek renkleri
        AppTheme.AIR_SKY -> AirSkyExtendedColors
    }

// MaterialTheme.colorScheme benzeri, Yakamoz'a özel değerlere kısa erişim noktası.
// Kullanım: YakamozTheme.extendedColors.accent veya YakamozTheme.spacing.medium
object YakamozTheme {

    // Seçili temanın ek renkleri
    val extendedColors: YakamozExtendedColors
        // Bu değer sadece Compose içinde okunabilir
        @Composable
        // Okuma işlemi ekranda değişiklik yapmaz
        @ReadOnlyComposable
        // Taşıyıcıdaki güncel değeri döndür
        get() = LocalExtendedColors.current

    // Standart boşluk değerleri
    val spacing: YakamozSpacing
        // Bu değer sadece Compose içinde okunabilir
        @Composable
        // Okuma işlemi ekranda değişiklik yapmaz
        @ReadOnlyComposable
        // Taşıyıcıdaki güncel değeri döndür
        get() = LocalSpacing.current

    // Seçili tema (Ateş, Toprak, Su, Hava Alacakaranlık, Hava Gökyüzü)
    val appTheme: AppTheme
        // Bu değer sadece Compose içinde okunabilir
        @Composable
        // Okuma işlemi ekranda değişiklik yapmaz
        @ReadOnlyComposable
        // Taşıyıcıdaki güncel değeri döndür
        get() = LocalAppTheme.current
}

// Seçili temayı ekran ağacının her yerine ulaştıran taşıyıcı. YakamozTheme içinde doldurulur.
internal val LocalAppTheme = staticCompositionLocalOf { AppTheme.DEFAULT }

// Temanın koyu zeminli olup olmadığını söyler.
// Durum çubuğu ikonlarının açık mı koyu mu olacağına karar vermek için kullanılır.
val AppTheme.isDark: Boolean
    // Ateş, Su ve Hava Alacakaranlık koyu temalardır, Toprak ve Hava Gökyüzü açık temalardır
    get() = this == AppTheme.FIRE || this == AppTheme.WATER || this == AppTheme.AIR_DUSK
