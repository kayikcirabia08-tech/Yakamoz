package com.rabis.yakamoz.core.ui.celebration

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.domain.model.Element

// Ekranın ortasında açılan kutlama kartı: arkada hafif karartma, ortada başlıklı opak kart ve elementin kutlama efekti.
// Seviye atlama ve yeni eşya kutlamaları bunu kullanır. Karartmaya dokunmak arkadaki ekrana geçmez.
@Composable
fun CelebrationCard(
    // Kullanıcının elementi (kutlama efekti)
    element: Element,
    // Başlık (ör. "Seviye atladın!")
    title: String,
    // Kartın her gösterimini ayıran anahtar (değişince efekt yeniden oynar)
    key: Any,
    // Başlığın altındaki içerik ve butonlar
    content: @Composable ColumnScope.() -> Unit
) {
    // Kutlama efektinin kumandası
    val celebration = rememberCelebrationState()
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Karartma, kart ve efekt üst üste
    BoxWithConstraints(
        // Tüm ekran
        modifier = Modifier
            // Tüm alanı kapla
            .fillMaxSize()
            // Temanın karartma rengiyle hafifçe karart
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = SCRIM_ALPHA))
            // Dokunmaları yut (arkadaki ekrana geçmesin), dalga efekti olmasın
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {}),
        // Ortala
        contentAlignment = Alignment.Center
    ) {
        // Alanın ortası (piksel)
        val center = with(LocalDensity.current) { Offset(maxWidth.toPx() / 2f, maxHeight.toPx() / 2f) }
        // Kart görünür görünmez efekti ortadan oynat
        LaunchedEffect(key) {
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
            // Başlık, içerik ve butonlar alt alta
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
                // Başlık (ekran okuyucu kart açılınca okur)
                Text(
                    // Metin
                    text = title,
                    // Başlık stili
                    style = MaterialTheme.typography.titleLarge,
                    // Ortalı
                    textAlign = TextAlign.Center,
                    // Açılınca duyurulsun
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
                // İçerik
                content()
            }
        }
        // Kutlama efekti kartın üstünde çizilir
        CelebrationLayer(state = celebration, element = element)
    }
}

// Karartmanın saydamlığı (renk temanın scrim rengidir)
private const val SCRIM_ALPHA = 0.32f
