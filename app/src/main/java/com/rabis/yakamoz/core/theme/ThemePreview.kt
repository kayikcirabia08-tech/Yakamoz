package com.rabis.yakamoz.core.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.rabis.yakamoz.domain.model.AppTheme

// Bir temanın küçük önizlemesini çizmek için gereken renkler.
// Tema seçicide her tema, o an seçili tema ne olursa olsun kendi renkleriyle gösterilir.
// Burada yeni renk tanımlanmaz, renkler temaların kendi şemalarından okunur.
@Immutable
data class ThemePreviewColors(
    // Temanın zemin rengi
    val background: Color,
    // Temanın standart kart zemini
    val surfaceContainer: Color,
    // Kart üzerindeki ana yazı rengi
    val onSurface: Color,
    // Kart üzerindeki ikincil yazı rengi
    val onSurfaceVariant: Color,
    // Temanın ana rengi
    val primary: Color,
    // Temanın vurgu rengi
    val accent: Color
)

// Temanın önizleme renklerini verir
val AppTheme.previewColors: ThemePreviewColors
    // Renkleri temanın Material şemasından ve ek renklerinden topla
    get() {
        // Temanın Material renk şeması
        val scheme = colorScheme
        // Temanın ek renkleri
        val extended = extendedColors
        // Önizleme renklerini oluştur
        return ThemePreviewColors(
            // Zemin
            background = scheme.background,
            // Kart zemini
            surfaceContainer = scheme.surfaceContainer,
            // Ana yazı
            onSurface = scheme.onSurface,
            // İkincil yazı
            onSurfaceVariant = scheme.onSurfaceVariant,
            // Ana renk
            primary = scheme.primary,
            // Vurgu rengi
            accent = extended.accent
        )
    }
