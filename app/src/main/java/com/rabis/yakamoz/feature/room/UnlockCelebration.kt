package com.rabis.yakamoz.feature.room

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.ui.celebration.CelebrationLayer
import com.rabis.yakamoz.core.ui.celebration.rememberCelebrationState
import com.rabis.yakamoz.domain.model.CustomizationSlot
import com.rabis.yakamoz.domain.model.Element
import com.rabis.yakamoz.domain.model.Unlockable

// Yeni eşya kutlaması: ekranın ortasında açılan eşyaları listeleyen bir kart ve elementin kutlama efekti.
// Yapı hazırdır ama henüz hiçbir ekrana bağlı değildir. Puan sistemi gelince, puan arttığında
// DetectNewUnlocksUseCase ile bulunan eşyalarla gösterilecek (ör. ana iskelette, en son görülen puan telefonda saklanarak).
@Composable
fun UnlockCelebration(
    // Kullanıcının elementi (kutlama efekti)
    element: Element,
    // Yeni açılan eşyalar (yuvasıyla)
    unlocked: List<Pair<CustomizationSlot, Unlockable>>,
    // "Harika"ya basılınca
    onDismiss: () -> Unit
) {
    // Açılan eşya yoksa bir şey gösterme
    if (unlocked.isEmpty()) return
    // Kutlama efektinin kumandası
    val celebration = rememberCelebrationState()
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Ekranın ortasını bulmak için kısıtları okuyan kutu
    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // Alanın ortası (piksel)
        val center = with(LocalDensity.current) { Offset(maxWidth.toPx() / 2f, maxHeight.toPx() / 2f) }
        // Kart görünür görünmez efekti ortadan oynat
        LaunchedEffect(unlocked) {
            // Kutlamayı başlat
            celebration.play(origin = center)
        }
        // Kutlama kartı (opak zeminli)
        Card(
            // Yatay kenar boşluğu
            modifier = Modifier
                // Tam genişlik
                .fillMaxWidth()
                // Kenar boşluğu
                .padding(horizontal = spacing.screenHorizontal),
            // Büyük bento kart şekli
            shape = MaterialTheme.shapes.large,
            // Ana rengin kutu tonu
            colors = CardDefaults.cardColors(
                // Kart zemini
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                // Kart üzerindeki yazı
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        ) {
            // Başlık, eşyalar ve buton alt alta
            Column(
                // İç boşluk
                modifier = Modifier
                    // Tam genişlik
                    .fillMaxWidth()
                    // İç boşluk
                    .padding(spacing.large),
                // Ortala
                horizontalAlignment = Alignment.CenterHorizontally,
                // Ögeler arasına boşluk
                verticalArrangement = Arrangement.spacedBy(spacing.small)
            ) {
                // "Yeni eşya açıldı!"
                Text(text = stringResource(R.string.unlock_celebration_title), style = MaterialTheme.typography.titleLarge)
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
                // "Harika"
                Button(onClick = onDismiss) {
                    // Buton yazısı
                    Text(text = stringResource(R.string.unlock_celebration_close))
                }
            }
        }
        // Kutlama efekti kartın üstünde çizilir
        CelebrationLayer(state = celebration, element = element)
    }
}
