package com.rabis.yakamoz.feature.social

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.avatar.ElementSpirit
import com.rabis.yakamoz.core.avatar.SPIRIT_HEIGHT_RATIO
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.ui.SpeechBubble
import com.rabis.yakamoz.core.ui.celebration.CelebrationCard
import com.rabis.yakamoz.core.ui.celebration.CelebrationLayer
import com.rabis.yakamoz.core.ui.celebration.rememberCelebrationState
import com.rabis.yakamoz.domain.model.Avatar
import com.rabis.yakamoz.domain.model.Element
import com.rabis.yakamoz.domain.model.Nudge
import kotlinx.coroutines.delay

// Dürtme gelince açılan canlı gösterim: gönderenin avatarı zıplayarak selam verir, mesaj konuşma balonundadır,
// gönderenin elementinin kutlama efekti oynar. "Hadi başlıyorum" Odak sekmesini açar, "Teşekkürler" teşekkür notu gönderir.
@Composable
fun NudgeCelebration(
    // Dürtme
    nudge: Nudge,
    // Notta element yoksa (eski notlar) kullanılacak element
    fallbackElement: Element,
    // "Hadi başlıyorum"
    onStart: () -> Unit,
    // "Teşekkürler"
    onThanks: () -> Unit,
    // "Kapat"
    onDismiss: () -> Unit
) {
    // Gönderenin elementi
    val element = nudge.fromElement ?: fallbackElement
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Ortak kutlama kartı, gönderenin elementinin efektiyle
    CelebrationCard(
        // Efekt gönderenin elementinde
        element = element,
        // "Ece seni dürttü!"
        title = stringResource(R.string.nudge_show_title, nudge.fromNick),
        // Her yeni dürtmede efekt yeniden oynar
        key = nudge.fromUid to nudge.sentAtMillis
    ) {
        // Avatar ve konuşma balonu yan yana
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.small)) {
            // Gönderenin avatarı, zıplayarak selam verir
            ElementSpirit(
                // Element
                element = element,
                // Avatar (notta yoksa varsayılan)
                avatar = nudge.fromAvatar ?: Avatar.Default,
                // Selam
                greet = true,
                // Boyut
                modifier = Modifier.size(width = AVATAR_WIDTH, height = AVATAR_WIDTH * SPIRIT_HEIGHT_RATIO)
            )
            // Mesaj balonu
            SpeechBubble(text = nudge.message?.let { stringResource(it.textRes()) }.orEmpty(), modifier = Modifier.weight(1f))
        }
        // Butonlar yan yana
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.small)) {
            // "Teşekkürler"
            OutlinedButton(onClick = onThanks, modifier = Modifier.weight(1f)) { Text(text = stringResource(R.string.nudge_show_thanks), maxLines = 1) }
            // "Hadi başlıyorum"
            Button(onClick = onStart, modifier = Modifier.weight(1f)) { Text(text = stringResource(R.string.nudge_show_start), maxLines = 1) }
        }
        // "Kapat"
        TextButton(onClick = onDismiss) { Text(text = stringResource(R.string.nudge_show_close)) }
    }
}

// Teşekkür notu gelince ekranın üstünde açılan küçük gösterim: avatar, balon ve elementin efekti.
// Birkaç saniye sonra kendiliğinden kapanır.
@Composable
fun ThanksToast(
    // Teşekkür notu
    nudge: Nudge,
    // Notta element yoksa kullanılacak element
    fallbackElement: Element,
    // Kapanınca
    onDismiss: () -> Unit,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Gönderenin elementi
    val element = nudge.fromElement ?: fallbackElement
    // Kutlama efektinin kumandası
    val celebration = rememberCelebrationState()
    // En güncel kapatma işi
    val dismiss by rememberUpdatedState(onDismiss)
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Kart ve üstündeki efekt
    BoxWithConstraints(modifier = modifier.fillMaxWidth().padding(horizontal = spacing.screenHorizontal)) {
        // Avatarın yaklaşık merkezi (efekt buradan çıkar)
        val origin = with(LocalDensity.current) { Offset((spacing.medium + SMALL_AVATAR_WIDTH / 2).toPx(), (spacing.small + SMALL_AVATAR_WIDTH).toPx()) }
        // Açılınca efekti oynat, bir süre sonra kapat
        LaunchedEffect(nudge.fromUid, nudge.sentAtMillis) {
            // Efekt
            celebration.play(origin = origin)
            // Bekle
            delay(TOAST_MILLIS)
            // Kapat
            dismiss()
        }
        // Küçük opak kart
        Card(
            // Tam genişlik
            modifier = Modifier.fillMaxWidth(),
            // Büyük köşe
            shape = MaterialTheme.shapes.large,
            // Ana rengin kutu tonu (kutlama kartıyla aynı çift)
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
        ) {
            // Avatar, balon ve kapat
            Row(
                // İç boşluk
                modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.medium, vertical = spacing.small),
                // Dikeyde ortala
                verticalAlignment = Alignment.CenterVertically,
                // Aralık
                horizontalArrangement = Arrangement.spacedBy(spacing.small)
            ) {
                // Gönderenin avatarı, zıplayarak
                ElementSpirit(
                    // Element
                    element = element,
                    // Avatar
                    avatar = nudge.fromAvatar ?: Avatar.Default,
                    // Selam
                    greet = true,
                    // Küçük boyut
                    modifier = Modifier.size(width = SMALL_AVATAR_WIDTH, height = SMALL_AVATAR_WIDTH * SPIRIT_HEIGHT_RATIO)
                )
                // "Ece: Dürtmen için teşekkürler!" (açılınca ekran okuyucu okur)
                SpeechBubble(
                    // Metin
                    text = stringResource(R.string.thanks_show_text, nudge.fromNick, stringResource(R.string.thanks_message)),
                    // Kalan genişlik, duyurulsun
                    modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }
                )
                // Kapat
                IconButton(onClick = onDismiss) {
                    // Çarpı ikonu
                    Icon(painter = painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.nudge_show_close))
                }
            }
        }
        // Efekt kartın üstünde (dokunuşları engellemez)
        CelebrationLayer(state = celebration, element = element, modifier = Modifier.matchParentSize())
    }
}

// Dürtme gösterimindeki avatarın genişliği
private val AVATAR_WIDTH = 88.dp

// Teşekkür gösterimindeki avatarın genişliği
private val SMALL_AVATAR_WIDTH = 44.dp

// Teşekkür gösteriminin ekranda kalma süresi (milisaniye)
private const val TOAST_MILLIS = 6_000L
