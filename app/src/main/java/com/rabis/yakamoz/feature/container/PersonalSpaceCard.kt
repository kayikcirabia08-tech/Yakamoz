package com.rabis.yakamoz.feature.container

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.scene.ThemeScene
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.ui.pressScale
import com.rabis.yakamoz.domain.model.TodayProgress
import com.rabis.yakamoz.feature.home.loopWave
import com.rabis.yakamoz.feature.home.rememberLoopProgress

// Konteynerlar sekmesindeki büyük "Kişisel Alanım" kartı. Diğer kartlardan büyük ve renklidir, çok hafifçe süzülür.
// Sağda küçük bir pencere vardır, pencereden temanın sahnesi görünür. Pencerenin altındaki pervaz boş bırakılır:
// bir sonraki adımda kullanıcının avatarı oraya, pencerenin önüne oturacak.
// Solda bugünkü görev ilerlemesini gösteren halka bulunur ("Bugün 2/5").
@Composable
fun PersonalSpaceCard(
    // Bugünkü ilerleme (henüz hesaplanmadıysa null)
    progress: TodayProgress?,
    // Karta dokununca çağrılır
    onClick: () -> Unit,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Basılma bilgisini yayan kaynak (dokunma ve basılma animasyonu aynı kaynağı paylaşır)
    val interactionSource = remember { MutableInteractionSource() }
    // Süzülme döngüsünün ilerlemesi (animasyonlar kapalıysa sabit)
    val floatProgress = rememberLoopProgress(durationMillis = FLOAT_LOOP_MILLIS)
    // Ekran okuyucunun okuyacağı eylem adı: "Kişisel alanını aç"
    val actionLabel = stringResource(R.string.personal_container_card_action)
    // Tıklanabilir büyük kart
    Card(
        // Basıldığında çağrılacak fonksiyon
        onClick = onClick,
        // Kartın ayarları
        modifier = modifier
            // Ekran genişliğini kapla
            .fillMaxWidth()
            // Sabit yükseklik
            .height(CARD_HEIGHT)
            // Çok hafif süzülme. Değer sadece çizim aşamasında okunur, ekran yeniden kurulmaz.
            .graphicsLayer { translationY = FLOAT_AMPLITUDE.toPx() * loopWave(floatProgress.value) }
            // Basılınca hafifçe küçül
            .pressScale(interactionSource)
            // Ekran okuyucuya eylemin adını söyle
            .semantics { onClick(label = actionLabel, action = null) },
        // En yuvarlak kart şekli (diğer kartlardan ayrışsın)
        shape = MaterialTheme.shapes.extraLarge,
        // Ana rengin kutu tonu (opak)
        colors = CardDefaults.cardColors(
            // Zemin
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            // Yazı rengi (kontrast kontrol edildi)
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        // Basılma bilgisinin kaynağı
        interactionSource = interactionSource
    ) {
        // Solda yazılar, sağda pencere
        Row(
            // Kartın iç boşluğu
            modifier = Modifier
                // Kartın tamamı
                .fillMaxHeight()
                // İç boşluk
                .padding(spacing.large),
            // Pencere ile yazılar arasına boşluk
            horizontalArrangement = Arrangement.spacedBy(spacing.medium)
        ) {
            // Başlık üstte, ilerleme altta
            Column(
                // Kalan genişlik, tam yükseklik
                modifier = Modifier
                    // Genişlik
                    .weight(1f)
                    // Yükseklik
                    .fillMaxHeight(),
                // Başlık üste, ilerleme alta yaslanır
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Başlık ve açıklama
                Column(verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
                    // "Kişisel Alanım"
                    Text(text = stringResource(R.string.personal_container_name), style = MaterialTheme.typography.headlineSmall)
                    // "Sadece sana açık"
                    Text(text = stringResource(R.string.container_private_subtitle), style = MaterialTheme.typography.bodyMedium)
                }
                // Bugünkü ilerleme (hesaplandıysa)
                if (progress != null) TodayProgressRow(progress = progress)
            }
            // Pencere ve avatar için boş bırakılan pervaz
            WindowWithSill(modifier = Modifier.fillMaxHeight())
        }
    }
}

// Bugünkü ilerleme: küçük halka ve "Bugün 2/5" yazısı. Bugün için görev yoksa davet yazısı.
@Composable
private fun TodayProgressRow(
    // Bugünkü ilerleme
    progress: TodayProgress
) {
    // Bugün için görev yoksa sadece davet yazısı
    if (progress.isEmpty) {
        // "Bugün için bir hedef ekle"
        Text(text = stringResource(R.string.personal_space_no_tasks_today), style = MaterialTheme.typography.labelLarge)
        // Halka çizilmez
        return
    }
    // Ekran okuyucunun okuyacağı tam cümle
    val description = pluralStringResource(R.plurals.personal_space_today_progress_description, progress.total, progress.done, progress.total)
    // Halka ve yazı yan yana, ekran okuyucu ikisini tek cümle olarak okur
    Row(
        // Satırın ayarları: içindekileri tek cümleyle anlat
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
        // Ögeleri dikeyde ortala
        verticalAlignment = Alignment.CenterVertically,
        // Halka ile yazı arasına küçük boşluk
        horizontalArrangement = Arrangement.spacedBy(YakamozTheme.spacing.small)
    ) {
        // İlerleme halkası
        ProgressRing(fraction = progress.fraction, modifier = Modifier.size(RING_SIZE))
        // Yazı: hepsi bittiyse "Bugünlük hepsi tamam", değilse "Bugün 2/5"
        Text(
            // Metin
            text = if (progress.isComplete) {
                // Hepsi bitti
                stringResource(R.string.personal_space_all_done_today)
            } else {
                // "Bugün 2/5"
                stringResource(R.string.personal_space_today_progress, progress.done, progress.total)
            },
            // Belirgin küçük başlık stili
            style = MaterialTheme.typography.titleMedium
        )
    }
}

// Küçük ilerleme halkası: soluk iz üzerinde, tepeden saat yönünde dolan yay
@Composable
private fun ProgressRing(
    // Doluluk oranı (0-1)
    fraction: Float,
    // Görünüm ayarları (boyut dışarıdan verilir)
    modifier: Modifier = Modifier
) {
    // Halkanın rengi: kartın yazı rengi
    val color = LocalContentColor.current
    // Çizim alanı
    Canvas(modifier = modifier) {
        // Çizgi kalınlığı: halkanın boyuna oranlı
        val strokeWidth = size.minDimension * RING_STROKE_RATIO
        // Çizginin kendisi yarım kalınlık kadar içeride dursun
        val inset = strokeWidth / 2f
        // Yayın çizileceği kare
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        // Soluk iz (tam çember)
        drawArc(
            // Soluk renk
            color = color.copy(alpha = RING_TRACK_ALPHA),
            // Başlangıç açısı
            startAngle = 0f,
            // Tam tur
            sweepAngle = 360f,
            // Merkezden çizgi yok
            useCenter = false,
            // Konum
            topLeft = Offset(inset, inset),
            // Boyut
            size = arcSize,
            // Çizgi
            style = Stroke(width = strokeWidth)
        )
        // Dolu kısım, tepeden başlar
        drawArc(
            // Tam renk
            color = color,
            // Tepe (saat 12)
            startAngle = -90f,
            // Doluluk kadar
            sweepAngle = 360f * fraction.coerceIn(0f, 1f),
            // Merkezden çizgi yok
            useCenter = false,
            // Konum
            topLeft = Offset(inset, inset),
            // Boyut
            size = arcSize,
            // Yuvarlak uçlu çizgi
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )
    }
}

// Pencere ve altındaki pervaz. Pencereden temanın sahnesi görünür, çıtalar kartın renginde çizilir.
// Pervazın üstü boş bırakılır: avatar bir sonraki adımda oraya oturacak.
@Composable
private fun WindowWithSill(
    // Görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Çıtaların rengi: kartın zemin rengi (pencere duvara oyulmuş gibi görünsün)
    val frameColor = MaterialTheme.colorScheme.primaryContainer
    // Pervazın rengi: kartın yazı rengi, soluk
    val sillColor = LocalContentColor.current.copy(alpha = SILL_ALPHA)
    // Pencere üstte, pervaz altta
    Column(
        // Sabit genişlik
        modifier = modifier.width(WINDOW_WIDTH),
        // Ögeleri yatayda ortala
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Pencere: sahne ve üstüne çizilen çıtalar
        Box(
            // Pencerenin ayarları
            modifier = Modifier
                // Genişlik
                .fillMaxWidth()
                // Kalan yüksekliğin pervaz dışındaki kısmı
                .weight(1f)
                // Yuvarlak köşeler
                .clip(MaterialTheme.shapes.large)
                // Çıtaları sahnenin üstüne çiz (çizgi kalınlıkları sadece boyut değişince hesaplanır)
                .drawWithCache {
                    // Çıta kalınlığı
                    val bar = WINDOW_BAR_WIDTH.toPx()
                    // Her çizimde çalışan kısım: önce sahne, sonra çıtalar
                    onDrawWithContent {
                        // Sahne
                        drawContent()
                        // Dikey orta çıta
                        drawRect(color = frameColor, topLeft = Offset(size.width / 2f - bar / 2f, 0f), size = Size(bar, size.height))
                        // Yatay orta çıta
                        drawRect(color = frameColor, topLeft = Offset(0f, size.height / 2f - bar / 2f), size = Size(size.width, bar))
                    }
                }
        ) {
            // Temanın sahnesi (aynı pil kuralları: saniyede en fazla 30 kare, arka planda durur)
            ThemeScene()
        }
        // Avatar için boş alan ve pervaz çizgisi
        Box(
            // Pervaz alanı
            modifier = Modifier
                // Pencereden biraz geniş
                .fillMaxWidth()
                // Avatarın oturacağı yükseklik
                .height(SILL_HEIGHT)
                // Pervaz: alanın üst kenarında yatay, yuvarlak uçlu kalın çizgi
                .drawWithCache {
                    // Pervaz kalınlığı
                    val thickness = SILL_THICKNESS.toPx()
                    // Her çizimde
                    onDrawBehind {
                        // Pervaz çizgisi
                        drawLine(
                            // Soluk kart yazı rengi
                            color = sillColor,
                            // Sol uç
                            start = Offset(thickness / 2f, thickness / 2f),
                            // Sağ uç
                            end = Offset(size.width - thickness / 2f, thickness / 2f),
                            // Kalınlık
                            strokeWidth = thickness,
                            // Yuvarlak uçlar
                            cap = StrokeCap.Round
                        )
                    }
                }
        )
    }
}

// Kartın yüksekliği
private val CARD_HEIGHT = 200.dp

// Pencerenin genişliği
private val WINDOW_WIDTH = 116.dp

// Pencere çıtalarının kalınlığı
private val WINDOW_BAR_WIDTH = 4.dp

// Pervaz ve avatar alanının yüksekliği
private val SILL_HEIGHT = 36.dp

// Pervaz çizgisinin kalınlığı
private val SILL_THICKNESS = 6.dp

// Pervazın saydamlığı
private const val SILL_ALPHA = 0.35f

// Süzülme genliği
private val FLOAT_AMPLITUDE = 3.dp

// Süzülme döngüsünün süresi (milisaniye)
private const val FLOAT_LOOP_MILLIS = 6_000

// İlerleme halkasının boyutu
private val RING_SIZE = 32.dp

// Halka kalınlığının halka boyuna oranı
private const val RING_STROKE_RATIO = 0.14f

// Halkanın soluk izinin saydamlığı
private const val RING_TRACK_ALPHA = 0.25f
