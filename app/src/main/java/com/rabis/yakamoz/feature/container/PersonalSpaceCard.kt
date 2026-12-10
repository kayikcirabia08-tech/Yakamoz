package com.rabis.yakamoz.feature.container

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.room.IsometricRoom
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.ui.pressScale
import com.rabis.yakamoz.domain.model.AvatarMood
import com.rabis.yakamoz.domain.model.Customization
import com.rabis.yakamoz.domain.model.CustomizationSection
import com.rabis.yakamoz.domain.model.Element
import com.rabis.yakamoz.domain.model.NextTask
import com.rabis.yakamoz.domain.model.PersonalSpaceSummary
import com.rabis.yakamoz.domain.model.TodayProgress
import com.rabis.yakamoz.feature.home.loopWave
import com.rabis.yakamoz.feature.home.rememberLoopProgress
import com.rabis.yakamoz.core.ui.StreakBadge
import com.rabis.yakamoz.core.ui.currentStreakStatus
import com.rabis.yakamoz.domain.model.Streak
import com.rabis.yakamoz.domain.model.StreakStatus

// Konteynerlar sekmesindeki büyük "Kişisel Alanım" kartı. Çok hafifçe süzülür.
// Üstte başlık; altta solda odanın küçük hali (avatar sandalyede), sağda sıradaki görev.
// Yapılacak görev yoksa avatar bir konuşma balonuyla "Bugün ne yapıyoruz?" diye sorar.
// En altta bugünkü ilerleme halkası ("Bugün 2/5") durur.
// Görev bilgileri telefondaki önbellekten gelir, okuma harcanmaz.
@Composable
fun PersonalSpaceCard(
    // Kullanıcının elementi (avatarın şekli)
    element: Element,
    // Kullanıcının avatar, masa ve oda seçimleri
    customization: Customization,
    // Çalışma serisi (başlığın yanındaki kapsülde gösterilir)
    streak: Streak,
    // Bugünkü ilerleme ve sıradaki görev (henüz hesaplanmadıysa null)
    summary: PersonalSpaceSummary?,
    // Karta dokununca çağrılır
    onClick: () -> Unit,
    // Odaya uzun basınca "Odamı düzenle" ekranını açar
    onEditRoom: (CustomizationSection) -> Unit,
    // Avatarın hali (odak sayacı çalışıyorsa çalışma veya dinlenme)
    avatarMood: AvatarMood,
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
        // Başlık üstte, oda ve bilgiler altta
        Column(
            // İç boşluk
            modifier = Modifier.padding(spacing.large),
            // Başlık ile oda arasına boşluk
            verticalArrangement = Arrangement.spacedBy(spacing.small)
        ) {
            // Başlık solda, seri kapsülü sağda
            Row(
                // Tam genişlik
                modifier = Modifier.fillMaxWidth(),
                // Dikeyde ortala
                verticalAlignment = Alignment.CenterVertically,
                // Aralarına boşluk
                horizontalArrangement = Arrangement.spacedBy(spacing.small)
            ) {
                // "Kişisel Alanım" (kalan genişliği alır)
                Text(text = stringResource(R.string.personal_container_name), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                // Serinin bugünkü hali
                val streakStatus = currentStreakStatus(streak)
                // Hiç seri başlamadıysa kapsül gösterilmez; ara verdiyse "Yeniden başla" yazar
                if (streakStatus != StreakStatus.None) {
                    // Element simgesi ve gün sayısı
                    StreakBadge(element = element, status = streakStatus, pausedText = stringResource(R.string.streak_paused_short))
                }
            }
            // Solda oda, sağda bilgiler
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.small)) {
                // Odanın küçük hali: avatara dokununca avatar tepki verir; odaya dokununca kart açılır;
                // uzun basınca basılan yere göre "Odamı düzenle" açılır
                IsometricRoom(
                    // Element
                    element = element,
                    // Avatar
                    avatar = customization.avatar,
                    // Masa
                    desk = customization.desk,
                    // Oda
                    room = customization.room,
                    // Boyut
                    modifier = Modifier.size(ROOM_SIZE),
                    // Odaya dokununca kartın işi
                    onClick = onClick,
                    // Uzun basınca düzenleyici
                    onEdit = onEditRoom,
                    // Avatarın hali (sayaç çalışıyorsa çalışır veya dinlenir)
                    mood = avatarMood
                )
                // Sıradaki görev ve ilerleme
                Column(
                    // Kalan genişlik, odayla aynı yükseklik
                    modifier = Modifier
                        // Kalan genişlik
                        .weight(1f)
                        // Odayla aynı yükseklik
                        .height(ROOM_SIZE),
                    // Görev ortada, ilerleme altta
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    // Özet henüz hesaplanmadıysa boş kalır
                    if (summary != null) {
                        // Sıradaki görev yoksa avatar soruyor, varsa görevi göster
                        if (summary.nextTask == null) {
                            // "Bugün ne yapıyoruz?"
                            SpeechBubble(text = stringResource(R.string.personal_space_question))
                        } else {
                            // Sıradaki görev
                            NextTaskInfo(task = summary.nextTask)
                        }
                        // Bugünkü ilerleme (hiç görev yokken balon yeterli, halka gösterilmez)
                        if (summary.nextTask != null || !summary.progress.isEmpty) TodayProgressRow(progress = summary.progress)
                    }
                }
            }
        }
    }
}

// Sıradaki görev: "Sıradaki", görevin adı ve son tarihi. Gecikmişse gecikme etiketi.
@Composable
private fun NextTaskInfo(
    // Sıradaki görev
    task: NextTask
) {
    // Bilgiler alt alta
    Column(verticalArrangement = Arrangement.spacedBy(YakamozTheme.spacing.extraSmall)) {
        // "Sıradaki"
        Text(text = stringResource(R.string.personal_space_next_label), style = MaterialTheme.typography.labelMedium)
        // Görevin adı
        Text(
            // Metin
            text = task.title,
            // Belirgin stil
            style = MaterialTheme.typography.titleMedium,
            // En fazla iki satır
            maxLines = TITLE_MAX_LINES,
            // Sığmazsa üç nokta
            overflow = TextOverflow.Ellipsis
        )
        // Son tarih varsa göster
        if (task.dueDate != null) {
            // Tarihin yazılışı: bugünse "Bugün", yarınsa "Yarın", değilse "12 Aralık"
            val dateText = when (task.daysUntilDue) {
                // Bugün
                0L -> stringResource(R.string.container_due_today)
                // Yarın
                1L -> stringResource(R.string.container_due_tomorrow)
                // Diğer günler
                else -> rememberDueDateFormatter().format(task.dueDate)
            }
            // "Son tarih: Bugün"
            Text(text = stringResource(R.string.container_due_label, dateText), style = MaterialTheme.typography.bodySmall)
        }
        // Gecikmişse hata kutusu renginde etiket (kendi zemini olan, kontrol edilmiş renk çifti)
        if (task.overdueDays > 0) {
            // Etiket
            Surface(
                // Hata kutusu zemini
                color = MaterialTheme.colorScheme.errorContainer,
                // Hata kutusu yazısı
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                // Küçük yuvarlak köşe
                shape = MaterialTheme.shapes.small
            ) {
                // "2 gün gecikti"
                Text(
                    // Metin
                    text = pluralStringResource(R.plurals.personal_space_overdue_days, task.overdueDays.toInt(), task.overdueDays.toInt()),
                    // Küçük etiket stili
                    style = MaterialTheme.typography.labelMedium,
                    // İç boşluk
                    modifier = Modifier.padding(horizontal = YakamozTheme.spacing.small, vertical = YakamozTheme.spacing.extraSmall)
                )
            }
        }
    }
}

// Avatarın konuşma balonu: sola (avatara) bakan küçük bir kuyruk ve opak zeminli yazı
@Composable
private fun SpeechBubble(
    // Balondaki yazı
    text: String
) {
    // Balon zemini (opak; yazısıyla birlikte kontrol edilmiş çift)
    val bubbleColor = MaterialTheme.colorScheme.surfaceContainerHighest
    // Kuyruk ve balon yan yana
    Row(verticalAlignment = Alignment.CenterVertically) {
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
            style = MaterialTheme.typography.titleSmall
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

// Odanın küçük halinin boyutu (kare)
private val ROOM_SIZE = 168.dp

// Konuşma balonu kuyruğunun genişliği
private val TAIL_WIDTH = 8.dp

// Konuşma balonu kuyruğunun yüksekliği
private val TAIL_HEIGHT = 12.dp

// Süzülme genliği
private val FLOAT_AMPLITUDE = 3.dp

// Süzülme döngüsünün süresi (milisaniye)
private const val FLOAT_LOOP_MILLIS = 6_000

// İlerleme halkasının boyutu
private val RING_SIZE = 28.dp

// Halka kalınlığının halka boyuna oranı
private const val RING_STROKE_RATIO = 0.14f

// Halkanın soluk izinin saydamlığı
private const val RING_TRACK_ALPHA = 0.25f

// Görev adının en fazla satır sayısı
private const val TITLE_MAX_LINES = 2
