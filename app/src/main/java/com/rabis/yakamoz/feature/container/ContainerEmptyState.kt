package com.rabis.yakamoz.feature.container

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.feature.home.loopWave
import com.rabis.yakamoz.feature.home.rememberLoopProgress

// Konteynerde hiç görev yokken gösterilen kart: nefes alan bir "ekle" düğmesi, kısa bir çağrı,
// dokununca paneli dolu açan öneri çipleri ve "Görev ekle" butonu.
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContainerEmptyState(
    // "Görev ekle"ye veya bir öneriye dokununca çağrılır (öneride panel o metinle dolu açılır)
    onAddTask: (prefillTitle: String) -> Unit,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Öneri görevler (dile göre strings.xml'den)
    val suggestions = stringArrayResource(R.array.container_task_suggestions)
    // Büyük bento kart
    Card(
        // Kartın ayarları
        modifier = modifier.fillMaxWidth(),
        // Büyük kart şekli
        shape = MaterialTheme.shapes.large,
        // Kartın zemini, temanın standart kart tonu (opak)
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        // Kartın içeriği
        Column(
            // Kartın iç boşluğu
            modifier = Modifier.padding(spacing.large),
            // Ögeler arasına standart boşluk
            verticalArrangement = Arrangement.spacedBy(spacing.medium)
        ) {
            // Yavaşça nefes alan "ekle" simgesi
            BreathingAddBadge()
            // Başlık ve açıklama alt alta
            Column(verticalArrangement = Arrangement.spacedBy(spacing.small)) {
                // "İlk adımı at"
                Text(text = stringResource(R.string.container_empty_title), style = MaterialTheme.typography.headlineSmall)
                // Açıklama
                Text(
                    // Açıklama metni
                    text = stringResource(R.string.container_empty_body),
                    // Gövde yazı stili
                    style = MaterialTheme.typography.bodyMedium,
                    // İkincil yazı rengi (kart zemini üzerinde kontrast kontrol edildi)
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            // "Fikir mi lazım?"
            Text(
                // Etiket metni
                text = stringResource(R.string.container_empty_suggestions),
                // Küçük etiket stili
                style = MaterialTheme.typography.labelLarge,
                // Ana renk (kart zemini üzerinde kontrast kontrol edildi)
                color = MaterialTheme.colorScheme.primary
            )
            // Öneri çipleri, sığmazsa alt satıra geçer
            FlowRow(
                // Çipler arası yatay boşluk
                horizontalArrangement = Arrangement.spacedBy(spacing.small)
            ) {
                // Her öneri için bir çip
                suggestions.forEach { suggestion ->
                    // Öneri çipi
                    SuggestionChip(
                        // Dokununca paneli bu metinle aç
                        onClick = { onAddTask(suggestion) },
                        // Çipin yazısı
                        label = { Text(suggestion) }
                    )
                }
            }
            // "Görev ekle"
            Button(onClick = { onAddTask("") }) {
                // Artı ikonu
                Icon(painter = painterResource(R.drawable.ic_add), contentDescription = null)
                // İkon ile yazı arasına Material'ın standart boşluğu
                Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                // Yazı
                Text(stringResource(R.string.container_add_task))
            }
        }
    }
}

// Ana rengin kutu tonunda, yavaşça büyüyüp küçülen yuvarlak "ekle" simgesi (süs amaçlı)
@Composable
private fun BreathingAddBadge() {
    // Nefes döngüsünün ilerlemesi (animasyonlar kapalıysa sabit)
    val progress = rememberLoopProgress(durationMillis = BREATH_MILLIS)
    // Yuvarlak zemin
    Surface(
        // Zeminin ayarları
        modifier = Modifier
            // Sabit boyut
            .size(BADGE_SIZE)
            // Boyu sadece çizim aşamasında değişir (ekran yeniden kurulmaz)
            .graphicsLayer {
                // Nefes oranı
                val scale = 1f + BREATH_AMOUNT * loopWave(progress.value)
                // Yatay boy
                scaleX = scale
                // Dikey boy
                scaleY = scale
            },
        // Daire
        shape = CircleShape,
        // Ana rengin kutu tonu
        color = MaterialTheme.colorScheme.primaryContainer,
        // Kutu tonunun üzerindeki renk
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        // Simgeyi ortala
        Box(contentAlignment = Alignment.Center) {
            // Artı ikonu
            Icon(painter = painterResource(R.drawable.ic_add), contentDescription = null)
        }
    }
}

// Nefes döngüsünün süresi (milisaniye)
private const val BREATH_MILLIS = 2_800

// Nefeste büyüme oranı (yüzde 6)
private const val BREATH_AMOUNT = 0.06f

// Simgenin boyutu
private val BADGE_SIZE = 56.dp
