package com.rabis.yakamoz.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.sticker.TitleSticker
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.ui.celebration.CelebrationCard
import com.rabis.yakamoz.domain.model.Element
import com.rabis.yakamoz.domain.model.Title

// Yeni unvan kutlaması: büyük çıkartma, unvanın adı, nadirliği ve nasıl kazanıldığı.
@Composable
fun TitleCelebration(
    // Kullanıcının elementi (kutlama efekti)
    element: Element,
    // Kazanılan unvan
    title: Title,
    // "Unvanlarım"a basılınca
    onOpenTitles: () -> Unit,
    // "Harika"ya basılınca
    onDismiss: () -> Unit
) {
    // Ortak kutlama kartı
    CelebrationCard(
        // Element
        element = element,
        // "Yeni unvan!"
        title = stringResource(R.string.title_celebration_title),
        // Unvan değişince efekt yeniden oynar
        key = title
    ) {
        // Büyük çıkartma (adı altında yazıyor)
        TitleSticker(title = title, modifier = Modifier.size(STICKER_SIZE))
        // Unvanın adı
        Text(text = stringResource(title.nameRes()), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        // Nadirlik (kart zemini üzerinde kontrast kontrol edildi)
        Text(text = stringResource(title.rarity.labelRes()), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        // Nasıl kazanıldığı
        Text(text = stringResource(title.descriptionRes()), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        // Butonlar yan yana
        Row(horizontalArrangement = Arrangement.spacedBy(YakamozTheme.spacing.small)) {
            // "Unvanlarım"
            OutlinedButton(onClick = onOpenTitles) { Text(text = stringResource(R.string.title_celebration_open)) }
            // "Harika"
            Button(onClick = onDismiss) { Text(text = stringResource(R.string.unlock_celebration_close)) }
        }
    }
}

// Kutlamadaki çıkartmanın boyu
private val STICKER_SIZE = 120.dp
