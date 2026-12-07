package com.rabis.yakamoz.core.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Uygulamanın standart boşluk değerleri.
// Ekranlarda YakamozTheme.spacing.medium şeklinde kullanılır, sayılar koda doğrudan yazılmaz.
@Immutable
data class YakamozSpacing(
    // Çok küçük boşluk (ikon ile yazı arası gibi)
    val extraSmall: Dp = 4.dp,
    // Küçük boşluk (liste ögeleri arası gibi)
    val small: Dp = 8.dp,
    // Orta boşluk (ekran kenar boşluğu, kart iç boşluğu)
    val medium: Dp = 16.dp,
    // Büyük boşluk (bölümler arası)
    val large: Dp = 24.dp,
    // Çok büyük boşluk (ekranın üst kısmı gibi geniş alanlar)
    val extraLarge: Dp = 32.dp,
    // Ekranların sol ve sağ kenar boşluğu. Tüm ekranlar bu değeri kullanır, böylece kartlar her ekranda aynı hizada durur.
    val screenHorizontal: Dp = 16.dp
)

// Boşluk değerlerini ekran ağacının her yerine ulaştıran taşıyıcı
internal val LocalSpacing = staticCompositionLocalOf { YakamozSpacing() }
