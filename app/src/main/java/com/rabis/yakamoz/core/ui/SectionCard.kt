package com.rabis.yakamoz.core.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.rabis.yakamoz.core.theme.YakamozTheme

// Bölüm kartlarının ortak çerçevesi: başlık (isteğe bağlı alt başlık ve sağda buton) ve içerik.
// İçerik değişince kartın boyu yumuşakça uzar veya kısalır. Görevler, arşiv ve arkadaşlar ekranları kullanır.
@Composable
fun SectionCard(
    // Başlık
    title: String,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier,
    // Başlığın altındaki küçük yazı (yoksa null)
    subtitle: String? = null,
    // Başlığın sağındaki buton (yoksa null)
    action: (@Composable () -> Unit)? = null,
    // Kartın içeriği
    content: @Composable ColumnScope.() -> Unit
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Opak bento kart
    Card(
        // Tam genişlik
        modifier = modifier.fillMaxWidth(),
        // Büyük kart şekli
        shape = MaterialTheme.shapes.large,
        // Kartın zemini, temanın standart kart tonu
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        // Kartın içeriği
        Column(
            // Kartın ayarları
            modifier = Modifier
                // Boy değişimi yumuşak olsun
                .animateContentSize()
                // İç boşluk
                .padding(spacing.medium),
            // Ögeler arasına küçük boşluk
            verticalArrangement = Arrangement.spacedBy(spacing.small)
        ) {
            // Başlık satırı
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Başlık ve alt başlık
                Column(modifier = Modifier.weight(1f)) {
                    // Başlık
                    Text(text = title, style = MaterialTheme.typography.titleMedium)
                    // Alt başlık
                    if (subtitle != null) {
                        // Küçük ikincil yazı
                        Text(
                            // Metin
                            text = subtitle,
                            // Küçük gövde stili
                            style = MaterialTheme.typography.bodySmall,
                            // İkincil yazı rengi (kart zemini üzerinde kontrast kontrol edildi)
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                // Sağdaki buton
                action?.invoke()
            }
            // İçerik
            content()
        }
    }
}
