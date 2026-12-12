package com.rabis.yakamoz.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import com.rabis.yakamoz.core.theme.YakamozTheme

// Avatarın konuşma balonu (Kişisel Alanım kartı ve dürtme gösterimi): sola (avatara) bakan küçük bir kuyruk ve opak zeminli yazı
@Composable
fun SpeechBubble(
    // Balondaki yazı
    text: String,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Balon zemini (opak; yazısıyla birlikte kontrol edilmiş çift)
    val bubbleColor = MaterialTheme.colorScheme.surfaceContainerHighest
    // Kuyruk ve balon yan yana
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        // Avatara bakan üçgen kuyruk
        Canvas(modifier = Modifier.size(width = TAIL_WIDTH, height = TAIL_HEIGHT)) {
            // Üçgen yolu
            val tail = Path().apply {
                // Sol uç (avatara bakan)
                moveTo(0f, size.height / 2f)
                // Sağ üst
                lineTo(size.width, 0f)
                // Sağ alt
                lineTo(size.width, size.height)
                // Kapat
                close()
            }
            // Kuyruğu balon renginde çiz
            drawPath(tail, bubbleColor)
        }
        // Balonun kendisi
        Surface(
            // Opak zemin
            color = bubbleColor,
            // Yazı rengi
            contentColor = MaterialTheme.colorScheme.onSurface,
            // Yuvarlak köşeler
            shape = MaterialTheme.shapes.large
        ) {
            // "Bugün ne yapıyoruz?"
            Text(
                // Metin
                text = text,
                // Gövde yazı stili
                style = MaterialTheme.typography.bodyMedium,
                // İç boşluk
                modifier = Modifier.padding(YakamozTheme.spacing.small)
            )
        }
    }
}

// Kuyruğun genişliği
private val TAIL_WIDTH = 8.dp

// Kuyruğun yüksekliği
private val TAIL_HEIGHT = 12.dp
