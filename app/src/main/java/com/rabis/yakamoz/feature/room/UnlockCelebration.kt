package com.rabis.yakamoz.feature.room

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.ui.celebration.CelebrationCard
import com.rabis.yakamoz.domain.model.CustomizationSlot
import com.rabis.yakamoz.domain.model.Element
import com.rabis.yakamoz.domain.model.Unlockable

// Yeni eşya kutlaması: açılan eşyaları listeleyen kart, elementin kutlama efekti ve "Odamı düzenle" butonu.
// Puan bir eşyanın eşiğini geçince ana iskelet gösterir (DetectNewUnlocksUseCase ile bulunan eşyalarla).
@Composable
fun UnlockCelebration(
    // Kullanıcının elementi (kutlama efekti)
    element: Element,
    // Yeni açılan eşyalar (yuvasıyla)
    unlocked: List<Pair<CustomizationSlot, Unlockable>>,
    // "Odamı düzenle"ye basılınca (editörü açar)
    onOpenEditor: () -> Unit,
    // "Harika"ya basılınca
    onDismiss: () -> Unit
) {
    // Açılan eşya yoksa bir şey gösterme
    if (unlocked.isEmpty()) return
    // Ortak kutlama kartı
    CelebrationCard(
        // Element
        element = element,
        // "Yeni eşya açıldı!"
        title = stringResource(R.string.unlock_celebration_title),
        // Bu eşya listesi değişince efekt yeniden oynar
        key = unlocked
    ) {
        // Her eşyanın adı
        unlocked.forEach { (_, item) ->
            // Eşyanın adı
            Text(
                // Eşyalar enum olduğu için adı seçenek adından bulunur
                text = (item as? Enum<*>)?.let { stringResource(it.optionLabelRes()) }.orEmpty(),
                // Gövde stili
                style = MaterialTheme.typography.bodyLarge,
                // Ortalı
                textAlign = TextAlign.Center
            )
        }
        // Butonlar yan yana
        Row(horizontalArrangement = Arrangement.spacedBy(YakamozTheme.spacing.small)) {
            // "Harika": sadece kapat
            OutlinedButton(onClick = onDismiss) {
                // Buton yazısı
                Text(text = stringResource(R.string.unlock_celebration_close))
            }
            // "Odamı düzenle": kapat ve editörü aç
            Button(onClick = onOpenEditor) {
                // Buton yazısı
                Text(text = stringResource(R.string.room_edit_action))
            }
        }
    }
}
