package com.rabis.yakamoz.feature.profile

import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.ui.celebration.CelebrationCard
import com.rabis.yakamoz.domain.model.Element
import com.rabis.yakamoz.domain.model.Level

// Seviye atlama kutlaması: yeni seviyenin elemente göre adı ve numarası, elementin kutlama efekti.
@Composable
fun LevelUpCelebration(
    // Kullanıcının elementi (seviye adı ve efekt)
    element: Element,
    // Ulaşılan seviye
    level: Level,
    // "Harika"ya basılınca
    onDismiss: () -> Unit
) {
    // Ortak kutlama kartı
    CelebrationCard(
        // Element
        element = element,
        // "Seviye atladın!"
        title = stringResource(R.string.level_up_title),
        // Seviye değişince efekt yeniden oynar
        key = level
    ) {
        // "Kor · 2. seviye"
        Text(
            // Seviyenin adı ve numarası
            text = stringResource(R.string.profile_level_title, stringResource(level.nameRes(element)), level.number),
            // Büyük başlık
            style = MaterialTheme.typography.headlineSmall,
            // Ortalı
            textAlign = TextAlign.Center
        )
        // "Harika"
        Button(onClick = onDismiss) {
            // Buton yazısı
            Text(text = stringResource(R.string.unlock_celebration_close))
        }
    }
}
