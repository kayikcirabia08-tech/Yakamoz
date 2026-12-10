package com.rabis.yakamoz.feature.focus

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.util.rememberAnimationsEnabled
import com.rabis.yakamoz.domain.model.PointsFeedback
import kotlinx.coroutines.delay

// Odak bitince halkanın üstünde beliren küçük puan rozeti ("+25 puan").
// Aşağıdan süzülerek gelir, birkaç saniye durur ve yukarı süzülerek kaybolur. Animasyonlar kapalıysa sadece görünüp kaybolur.
// Puan alınamadıysa (tavan, kısa seans, internet) aynı yerde kısa bir açıklama gösterir.
@Composable
fun PointsBadge(
    // Gösterilecek bilgi (yoksa null)
    feedback: PointsFeedback?,
    // Gösterim bitince (bilgi silinsin)
    onShown: (Long) -> Unit,
    // Yerleşim
    modifier: Modifier = Modifier
) {
    // Telefonda animasyonlar açık mı
    val animated = rememberAnimationsEnabled()
    // Ekrandaki bilgi (kaybolurken de son bilgi görünsün diye ayrıca tutulur)
    var shown by remember { mutableStateOf<PointsFeedback?>(null) }
    // Görünür mü
    var visible by remember { mutableStateOf(false) }
    // Yeni bilgi gelince göster, süre dolunca gizle
    LaunchedEffect(feedback?.id) {
        // Bilgi yoksa bir şey yapma
        val current = feedback ?: return@LaunchedEffect
        // Gösterilecek bilgi
        shown = current
        // Göster
        visible = true
        // Puan kısa, açıklamalar daha uzun durur
        delay(if (current is PointsFeedback.Awarded && !current.capped) AWARD_SHOW_MILLIS else NOTE_SHOW_MILLIS)
        // Gizle
        visible = false
        // Kaybolma animasyonunu bekle
        delay(EXIT_MILLIS)
        // Bilgiyi sil
        onShown(current.id)
    }
    // Gösterilecek bir şey yoksa çizme
    val item = shown ?: return
    // Belirip kaybolan rozet
    AnimatedVisibility(
        // Görünürlük
        visible = visible,
        // Yerleşim
        modifier = modifier,
        // Aşağıdan süzülerek ve belirerek gelir
        enter = if (animated) fadeIn() + slideInVertically { height -> height } else EnterTransition.None,
        // Yukarı süzülerek ve solarak gider
        exit = if (animated) fadeOut() + slideOutVertically { height -> -height } else ExitTransition.None
    ) {
        // Kapsülün zemin rengi: puan kazanıldıysa ana rengin kutu tonu, değilse yüksek kart tonu
        val background = if (item is PointsFeedback.Awarded) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest
        // Kapsülün yazı rengi zemine göre
        val content = if (item is PointsFeedback.Awarded) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
        // Opak kapsül. Surface yerine Box kullanılır, çünkü tıklanamayan Surface bile altındaki dokunuşları yutar;
        // Box sadece çizer, rozet görünürken de halkaya ve butonlara dokunulabilir.
        Box(
            // Kapsülün görünümü
            modifier = Modifier
                // Ekran okuyucu belirince okusun
                .semantics { liveRegion = LiveRegionMode.Polite }
                // Kapsül şeklinde opak zemin
                .background(color = background, shape = CircleShape)
        ) {
            // İçerideki yazılar zeminin yazı rengini kullansın
            CompositionLocalProvider(LocalContentColor provides content) {
                // Metinler alt alta
                Column(
                    // İç boşluk
                    modifier = Modifier.padding(horizontal = YakamozTheme.spacing.medium, vertical = YakamozTheme.spacing.small),
                    // Ortala
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Bilginin türüne göre metin
                    when (item) {
                        // Puan kazanıldı
                        is PointsFeedback.Awarded -> {
                            // "+25 puan"
                            Text(text = pluralStringResource(R.plurals.focus_points_awarded, item.points, item.points), style = MaterialTheme.typography.titleMedium)
                            // Tavana takıldıysa açıklama
                            if (item.capped) Text(text = stringResource(R.string.focus_points_capped), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                        }
                        // Tavan doluydu
                        is PointsFeedback.DailyCapReached -> Note(R.string.focus_points_cap_full)
                        // Kısa seans
                        is PointsFeedback.TooShort -> Note(R.string.focus_points_too_short)
                        // İnternet yoktu
                        is PointsFeedback.Offline -> Note(R.string.focus_points_offline_end)
                    }
                }
            }
        }
    }
}

// Puan alınamadığında gösterilen kısa açıklama
@Composable
private fun Note(text: Int) {
    // Ortalı küçük metin
    Text(text = stringResource(text), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
}

// Puan rozetinin ekranda kalma süresi (milisaniye)
private const val AWARD_SHOW_MILLIS = 2_500L

// Açıklamaların ekranda kalma süresi (milisaniye)
private const val NOTE_SHOW_MILLIS = 4_500L

// Kaybolma animasyonu için beklenen süre (milisaniye)
private const val EXIT_MILLIS = 400L
