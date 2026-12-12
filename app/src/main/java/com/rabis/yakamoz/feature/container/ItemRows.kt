package com.rabis.yakamoz.feature.container

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.ui.pressScale
import com.rabis.yakamoz.domain.model.ContainerItem
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

// Görev satırı: solda onay kutusu, yanında başlık ve son tarih bilgisi.
// Dokununca düzenleme paneli, uzun basınca "Düzenle / Sil" menüsü açılır.
// Son tarihi geçmişse solda hata renginde bir şerit ve "2 gün gecikti" yazısı görünür.
@Composable
fun TaskRow(
    // Gösterilecek görev
    item: ContainerItem,
    // Bugünün tarihi (gecikme ve "Yarın" hesabı için)
    referenceDate: LocalDate,
    // Onay kutusuna dokununca çağrılır: yeni durum ve onay kutusunun ekrandaki merkezi (kutlama oradan çıkar)
    onToggle: (done: Boolean, origin: Offset) -> Unit,
    // Düzenleme istendiğinde çağrılır (null ise düzenleme yoktur, dokununca sadece menü açılır)
    onEdit: (() -> Unit)?,
    // Silme istendiğinde çağrılır
    onDelete: () -> Unit,
    // Tamamlanma tarihi gösterilsin mi ("Tamamlandı: 3 Kasım", arşivde kullanılır)
    showDoneDate: Boolean = false
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Onay kutusunun telefon ekranındaki merkezi
    var checkboxCenter by remember { mutableStateOf(Offset.Zero) }
    // Kaç gün gecikti (gecikmediyse veya yapıldıysa null)
    val overdueDays = item.dueDate
        // Son tarihten bugüne kaç gün geçti
        ?.let { due -> ChronoUnit.DAYS.between(due, referenceDate) }
        // Sadece yapılmamış ve gerçekten gecikmiş görevlerde
        ?.takeIf { days -> !item.done && days > 0 }
    // Ortak satır çerçevesi (dokunma, uzun basma ve menü)
    ItemRowFrame(onEdit = onEdit, onDelete = onDelete) {
        // Gecikmiş görevde solda hata renginde şerit
        Box(
            // Şeridin ayarları
            modifier = Modifier
                // İnce şerit
                .width(spacing.extraSmall)
                // Satır boyunca uzanır
                .height(spacing.extraLarge)
                // Yuvarlak uçlu zemin: gecikmişse hata rengi, değilse görünmez
                .background(
                    // Renk
                    color = if (overdueDays != null) MaterialTheme.colorScheme.error else Color.Transparent,
                    // Küçük yuvarlak köşe
                    shape = MaterialTheme.shapes.extraSmall
                )
        )
        // Onay kutusu
        Checkbox(
            // Görev yapıldı mı
            checked = item.done,
            // Dokununca yeni durumu ve kutunun konumunu bildir
            onCheckedChange = { checked -> onToggle(checked, checkboxCenter) },
            // Kutunun ayarları
            modifier = Modifier
                // Konumunu kaydet
                .onGloballyPositioned { coordinates -> checkboxCenter = coordinates.boundsInRoot().center }
                // Ekran okuyucu kutuyu görevin adıyla okusun
                .semantics { contentDescription = item.title }
        )
        // Başlık ve tarih bilgisi alt alta
        Column(
            // Kalan genişliği kapla
            modifier = Modifier
                // Genişlik
                .weight(1f)
                // Üst ve alttan küçük boşluk
                .padding(vertical = spacing.small),
            // Satırlar arası çok küçük boşluk
            verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)
        ) {
            // Görevin başlığı
            Text(
                // Başlık metni
                text = item.title,
                // Gövde yazı stili
                style = MaterialTheme.typography.bodyLarge,
                // Yapıldıysa ikincil renk, değilse kartın yazı rengi
                color = if (item.done) MaterialTheme.colorScheme.onSurfaceVariant else LocalContentColor.current,
                // Yapıldıysa üstü çizili
                textDecoration = if (item.done) TextDecoration.LineThrough else null,
                // En fazla iki satır
                maxLines = TITLE_MAX_LINES,
                // Sığmazsa üç nokta
                overflow = TextOverflow.Ellipsis
            )
            // Son tarih bilgisi (yapılmamış görevlerde)
            if (!item.done) DueLabel(dueDate = item.dueDate, referenceDate = referenceDate, overdueDays = overdueDays)
            // Tamamlanma tarihi (istendiyse)
            if (item.done && showDoneDate) DoneDateLabel(doneAtMillis = item.doneAtMillis)
        }
    }
}

// Not satırı: başlık ve notun ilk birkaç satırı
@Composable
fun NoteRow(
    // Gösterilecek not
    item: ContainerItem,
    // Düzenleme istendiğinde çağrılır
    onEdit: () -> Unit,
    // Silme istendiğinde çağrılır
    onDelete: () -> Unit
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Ortak satır çerçevesi
    ItemRowFrame(onEdit = onEdit, onDelete = onDelete) {
        // Başlık ve metin alt alta
        Column(
            // Satırın ayarları
            modifier = Modifier
                // Kalan genişliği kapla
                .weight(1f)
                // İç boşluk
                .padding(horizontal = spacing.small, vertical = spacing.small),
            // Satırlar arası çok küçük boşluk
            verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)
        ) {
            // Notun başlığı
            Text(text = item.title, style = MaterialTheme.typography.titleSmall)
            // Not metni varsa ilk satırları
            if (item.content.isNotEmpty()) {
                // Not metni
                Text(
                    // Metin
                    text = item.content,
                    // Gövde yazı stili
                    style = MaterialTheme.typography.bodyMedium,
                    // İkincil yazı rengi (kart zemini üzerinde kontrast kontrol edildi)
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    // En fazla üç satır
                    maxLines = NOTE_PREVIEW_MAX_LINES,
                    // Sığmazsa üç nokta
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// Görev ve not satırlarının ortak çerçevesi: dokununca düzenle, uzun basınca titreşim ve "Düzenle / Sil" menüsü.
// Uzun basmayı bulamayan ekran okuyucu kullanıcıları için iki eylem ayrıca "özel eylem" olarak eklenir.
@Composable
private fun ItemRowFrame(
    // Düzenleme istendiğinde çağrılır (null ise "Düzenle" seçeneği yoktur, dokununca menü açılır)
    onEdit: (() -> Unit)?,
    // Silme istendiğinde çağrılır
    onDelete: () -> Unit,
    // Satırın içeriği
    content: @Composable RowScope.() -> Unit
) {
    // Menü açık mı
    var menuOpen by remember { mutableStateOf(false) }
    // Basılma bilgisini yayan kaynak (dokunma ve basılma animasyonu aynı kaynağı paylaşır)
    val interactionSource = remember { MutableInteractionSource() }
    // Telefonun titreşim motoru (telefonun dokunma titreşimi ayarına uyar)
    val haptic = LocalHapticFeedback.current
    // "Düzenle"
    val editLabel = stringResource(R.string.container_item_edit)
    // "Sil"
    val deleteLabel = stringResource(R.string.container_item_delete)
    // "Seçenekleri aç"
    val menuLabel = stringResource(R.string.container_item_menu_label)
    // Menü satıra bağlı açılsın diye ikisi aynı kutuda
    Box {
        // Satırın kendisi
        Row(
            // Satırın ayarları
            modifier = Modifier
                // Tam genişlik
                .fillMaxWidth()
                // Basılınca hafifçe küçül
                .pressScale(interactionSource)
                // Dokunma dalgası köşelerden taşmasın
                .clip(MaterialTheme.shapes.small)
                // Dokunma ve uzun basma
                .combinedClickable(
                    // Basılma bilgisinin kaynağı
                    interactionSource = interactionSource,
                    // Material dokunma dalgası
                    indication = ripple(),
                    // Ekran okuyucu: dokunma eylemi "Düzenle" veya "Seçenekleri aç"
                    onClickLabel = if (onEdit != null) editLabel else menuLabel,
                    // Ekran okuyucu: uzun basma eylemi "Seçenekleri aç"
                    onLongClickLabel = menuLabel,
                    // Uzun basınca hafif titreşim ve menü
                    onLongClick = {
                        // Uzun basma titreşimi
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        // Menüyü aç
                        menuOpen = true
                    },
                    // Dokununca düzenle, düzenleme yoksa menüyü aç
                    onClick = onEdit ?: { menuOpen = true }
                )
                // Ekran okuyucu için doğrudan "Düzenle" ve "Sil" eylemleri
                .semantics {
                    // Özel eylemler listesi
                    customActions = listOfNotNull(
                        // Düzenle (varsa)
                        onEdit?.let { edit -> CustomAccessibilityAction(editLabel) { edit(); true } },
                        // Sil
                        CustomAccessibilityAction(deleteLabel) { onDelete(); true }
                    )
                },
            // Ögeleri dikeyde ortala
            verticalAlignment = Alignment.CenterVertically,
            // İçerik
            content = content
        )
        // Uzun basınca açılan menü
        DropdownMenu(
            // Açık mı
            expanded = menuOpen,
            // Dışına dokununca kapan
            onDismissRequest = { menuOpen = false }
        ) {
            // "Düzenle" (düzenleme varsa)
            if (onEdit != null) {
                // Menü ögesi
                DropdownMenuItem(
                    // Yazı
                    text = { Text(editLabel) },
                    // Kalem ikonu
                    leadingIcon = { Icon(painter = painterResource(R.drawable.ic_edit), contentDescription = null) },
                    // Seçilince menüyü kapat ve düzenle
                    onClick = {
                        // Menüyü kapat
                        menuOpen = false
                        // Düzenle
                        onEdit()
                    }
                )
            }
            // "Sil" (hata renginde)
            DropdownMenuItem(
                // Yazı
                text = { Text(deleteLabel) },
                // Çöp kutusu ikonu
                leadingIcon = { Icon(painter = painterResource(R.drawable.ic_delete), contentDescription = null) },
                // Seçilince menüyü kapat ve silme onayını iste
                onClick = {
                    // Menüyü kapat
                    menuOpen = false
                    // Silme onayı
                    onDelete()
                },
                // Yazı ve ikon hata renginde (menü zemini üzerinde kontrast kontrol edildi)
                colors = MenuDefaults.itemColors(
                    // Yazı rengi
                    textColor = MaterialTheme.colorScheme.error,
                    // İkon rengi
                    leadingIconColor = MaterialTheme.colorScheme.error
                )
            )
        }
    }
}

// Görevin son tarih bilgisi, açık yazıyla: "Son tarih: Yarın", "Son tarih: 12 Aralık" veya gecikmişse
// hata renginde "Son tarih: 5 Aralık (2 gün gecikti)". Bugün olan ve tarihsiz görevlerde bir şey gösterilmez
// (zaten "Bugün" ve "Tarihsiz" gruplarındadırlar).
@Composable
private fun DueLabel(
    // Son tarih
    dueDate: LocalDate?,
    // Bugünün tarihi
    referenceDate: LocalDate,
    // Gecikme gün sayısı (gecikmediyse null)
    overdueDays: Long?
) {
    // Tarih yoksa veya bugünse gösterme
    if (dueDate == null || dueDate == referenceDate) return
    // Tarihin kısa yazılışı: yarınsa "Yarın", değilse "12 Aralık"
    val dateText = if (dueDate == referenceDate.plusDays(1)) {
        // "Yarın"
        stringResource(R.string.container_due_tomorrow)
    } else {
        // Kısa tarih
        rememberDueDateFormatter().format(dueDate)
    }
    // Gösterilecek metin
    val text = if (overdueDays != null) {
        // "Son tarih: 5 Aralık (2 gün gecikti)"
        pluralStringResource(R.plurals.container_due_overdue, overdueDays.toInt(), dateText, overdueDays.toInt())
    } else {
        // "Son tarih: 12 Aralık"
        stringResource(R.string.container_due_label, dateText)
    }
    // Gecikmişse hata rengi, değilse ikincil yazı rengi (ikisi de kart zemini üzerinde kontrast kontrol edildi)
    Text(
        // Metin
        text = text,
        // Küçük etiket stili
        style = MaterialTheme.typography.labelMedium,
        // Renk
        color = if (overdueDays != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
    )
}

// Tamamlanma tarihi: "Tamamlandı: 3 Kasım"
@Composable
private fun DoneDateLabel(
    // Tamamlanma zamanı (milisaniye, yoksa gösterilmez)
    doneAtMillis: Long?
) {
    // Zaman yoksa gösterme
    if (doneAtMillis == null) return
    // Gün kalıbı (dile göre)
    val pattern = stringResource(R.string.archive_day_pattern)
    // Telefonun dili
    val locale = LocalConfiguration.current.locales[0]
    // Kalıp veya dil değişmedikçe aynı biçimleyiciyi kullan
    val formatter = remember(pattern, locale) { DateTimeFormatter.ofPattern(pattern, locale) }
    // Zamanı telefonun saat dilimine göre güne çevir
    val day = Instant.ofEpochMilli(doneAtMillis).atZone(ZoneId.systemDefault()).toLocalDate()
    // "Tamamlandı: 3 Kasım"
    Text(
        // Metin
        text = stringResource(R.string.archive_done_on, formatter.format(day)),
        // Küçük etiket stili
        style = MaterialTheme.typography.labelMedium,
        // İkincil yazı rengi (kart zemini üzerinde kontrast kontrol edildi)
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

// Telefonun diline göre kısa tarih biçimi ("12 Aralık" veya "Dec 12"). Biçim strings.xml'den gelir.
@Composable
fun rememberDueDateFormatter(): DateTimeFormatter {
    // Biçim kalıbı (dile göre)
    val pattern = stringResource(R.string.container_due_date_pattern)
    // Telefonun dili
    val locale = LocalConfiguration.current.locales[0]
    // Kalıp veya dil değişmedikçe aynı biçimleyiciyi kullan
    return remember(pattern, locale) { DateTimeFormatter.ofPattern(pattern, locale) }
}

// Görev başlığının en fazla satır sayısı
private const val TITLE_MAX_LINES = 2

// Not önizlemesinin en fazla satır sayısı
private const val NOTE_PREVIEW_MAX_LINES = 3
