package com.rabis.yakamoz.core.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.rabis.yakamoz.core.util.rememberAnimationsEnabled

// Tıklanabilir kartlara hafif bir basılma animasyonu ekler: basılı tutulunca kart biraz küçülür,
// bırakınca yaylı bir hareketle yerine döner. Sadece tıklanabilen ögelerde kullanılır.
// interactionSource, kartın tıklama ayarına verilen kaynakla aynı olmalıdır; basılma bilgisi oradan okunur.
// Örnek: Card(onClick = ..., interactionSource = source, modifier = Modifier.pressScale(source))
@Composable
fun Modifier.pressScale(
    // Kartın basılma, bırakılma gibi etkileşimlerini yayan kaynak
    interactionSource: InteractionSource
): Modifier {
    // Şu an basılı mı
    val pressed by interactionSource.collectIsPressedAsState()
    // Telefonda animasyonlar açık mı
    val animationsEnabled = rememberAnimationsEnabled()
    // Kartın boyu: basılıyken biraz küçük, değilse tam boy
    val scale = animateFloatAsState(
        // Hedef boy (animasyonlar kapalıysa hep tam boy)
        targetValue = if (pressed && animationsEnabled) PRESSED_SCALE else 1f,
        // Yaylı, hafif sekmeli hareket
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        // Android Studio animasyon aracında görünen ad
        label = "pressScale"
    )
    // Boyu çizim katmanında uygula (ekran yeniden kurulmaz, sadece yeniden çizilir)
    return this.graphicsLayer {
        // Yatay boy
        scaleX = scale.value
        // Dikey boy
        scaleY = scale.value
    }
}

// Basılıyken kartın boyu (1 tam boydur)
private const val PRESSED_SCALE = 0.96f
