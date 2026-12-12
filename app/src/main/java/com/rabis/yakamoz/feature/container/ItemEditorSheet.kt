package com.rabis.yakamoz.feature.container

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.size
import com.rabis.yakamoz.domain.model.ItemVisibility
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.domain.model.ItemType
import com.rabis.yakamoz.domain.usecase.ValidateItemDraftUseCase
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

// Görev veya not eklemek ve düzenlemek için alttan açılan panel.
// Açılınca klavye hemen gelir. Görevde klavyedeki "Bitti" tuşu görevi kaydeder ve panel kapanır.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemEditorSheet(
    // Panelin durumu (tür, başlangıç değerleri, hata)
    state: EditorState,
    // Bugünün tarihi ("Bugün" ve "Yarın" çipleri için)
    referenceDate: LocalDate,
    // Yazı değişince çağrılır (gösterilen hata kalksın diye)
    onTextChanged: () -> Unit,
    // "Ekle" veya "Kaydet"e basılınca çağrılır
    onSubmit: (title: String, content: String, dueDate: LocalDate?) -> Unit,
    // Panel kapatılınca çağrılır
    onDismiss: () -> Unit,
    // Ortak odada yeni ögenin görünürlüğü seçilince çağrılır
    onVisibilityChange: (ItemVisibility) -> Unit = {}
) {
    // Panelin açılma durumu. Yarı açık aşama atlanır, panel doğrudan tam açılır (klavyeyle birlikte rahat görünsün).
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // Alttan açılan panel
    ModalBottomSheet(
        // Dışına dokununca veya aşağı kaydırınca kapan
        onDismissRequest = onDismiss,
        // Açılma durumu
        sheetState = sheetState
    ) {
        // Oturum değişince (panel başka bir öge için açılınca) alanlar baştan kurulur
        key(state.session) {
            // Panelin içeriği
            EditorContent(
                // Durum
                state = state,
                // Bugün
                referenceDate = referenceDate,
                // Yazı değişti
                onTextChanged = onTextChanged,
                // Kaydet
                onSubmit = onSubmit,
                // Görünürlük
                onVisibilityChange = onVisibilityChange
            )
        }
    }
}

// Panelin içeriği: başlık, (notta) metin, (görevde) son tarih çipleri ve kaydet butonu
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorContent(
    // Panelin durumu
    state: EditorState,
    // Bugünün tarihi
    referenceDate: LocalDate,
    // Yazı değişince çağrılır
    onTextChanged: () -> Unit,
    // Kaydedilince çağrılır
    onSubmit: (title: String, content: String, dueDate: LocalDate?) -> Unit,
    // Görünürlük seçilince çağrılır
    onVisibilityChange: (ItemVisibility) -> Unit
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Görev paneli mi
    val isTask = state.type == ItemType.TASK
    // Başlık alanının değeri. İmleç metnin sonunda başlar (düzenlemede kolayca devam edilsin).
    var title by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        // Başlangıç değeri
        mutableStateOf(TextFieldValue(state.initialTitle, selection = TextRange(state.initialTitle.length)))
    }
    // Not metni alanının değeri
    var content by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        // Başlangıç değeri
        mutableStateOf(TextFieldValue(state.initialContent, selection = TextRange(state.initialContent.length)))
    }
    // Seçili son tarih
    var dueDate by rememberSaveable { mutableStateOf(state.initialDueDate) }
    // Takvim penceresi açık mı
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    // Başlık alanına odaklanmak için
    val titleFocus = remember { FocusRequester() }
    // Not metni alanına odaklanmak için
    val contentFocus = remember { FocusRequester() }
    // Başlık boş değilse kaydedilebilir
    val canSubmit = title.text.isNotBlank()
    // Kaydetme işi (buton ve klavye tuşu aynı işi yapar)
    val submit = {
        // Başlık doluysa kaydet
        if (canSubmit) onSubmit(title.text, content.text, if (isTask) dueDate else null)
    }
    // Panel açılınca başlık alanına odaklan (klavye açılır)
    LaunchedEffect(Unit) { titleFocus.requestFocus() }
    // Panelin ögeleri alt alta
    Column(
        // Kenarlardan ve alttan boşluk
        modifier = Modifier
            // Tam genişlik
            .fillMaxWidth()
            // Kenar boşlukları
            .padding(start = spacing.large, end = spacing.large, bottom = spacing.large),
        // Ögeler arasına standart boşluk
        verticalArrangement = Arrangement.spacedBy(spacing.medium)
    ) {
        // Panelin başlığı ("Yeni görev", "Notu düzenle" gibi)
        Text(text = stringResource(state.headingRes()), style = MaterialTheme.typography.titleLarge)
        // Başlık alanı
        OutlinedTextField(
            // Değer
            value = title,
            // Yazı değişince
            onValueChange = { value ->
                // Yeni değeri sakla
                title = value
                // Hata varsa kaldırılsın
                onTextChanged()
            },
            // Alanın ayarları
            modifier = Modifier
                // Tam genişlik
                .fillMaxWidth()
                // Odaklanılabilsin
                .focusRequester(titleFocus),
            // Etiket: görevde "Ne yapacaksın?", notta "Başlık"
            label = { Text(stringResource(if (isTask) R.string.editor_task_title_label else R.string.editor_note_title_label)) },
            // Tek satır
            singleLine = true,
            // Hata durumu
            isError = state.error == EditorError.TITLE_TOO_LONG,
            // Altındaki bilgi: hata veya sınıra yaklaşınca karakter sayacı
            supportingText = fieldSupportingText(
                // Hata mesajı
                errorRes = R.plurals.editor_title_too_long.takeIf { state.error == EditorError.TITLE_TOO_LONG },
                // Şu anki uzunluk
                length = title.text.length,
                // Sınır
                maxLength = ValidateItemDraftUseCase.MAX_TITLE_LENGTH
            ),
            // Klavye: cümle başı büyük harf; görevde "Bitti" tuşu, notta "Sonraki" tuşu
            keyboardOptions = KeyboardOptions(
                // Cümle başında büyük harf
                capitalization = KeyboardCapitalization.Sentences,
                // Klavye tuşu
                imeAction = if (isTask) ImeAction.Done else ImeAction.Next
            ),
            // Klavye tuşuna basınca: görevde kaydet, notta metin alanına geç
            keyboardActions = KeyboardActions(
                // Görevde
                onDone = { submit() },
                // Notta
                onNext = { contentFocus.requestFocus() }
            )
        )
        // Notta metin alanı
        if (!isTask) {
            // Çok satırlı metin alanı
            OutlinedTextField(
                // Değer
                value = content,
                // Yazı değişince
                onValueChange = { value ->
                    // Yeni değeri sakla
                    content = value
                    // Hata varsa kaldırılsın
                    onTextChanged()
                },
                // Alanın ayarları
                modifier = Modifier
                    // Tam genişlik
                    .fillMaxWidth()
                    // Odaklanılabilsin
                    .focusRequester(contentFocus),
                // Etiket: "Not"
                label = { Text(stringResource(R.string.editor_note_content_label)) },
                // En az birkaç satır yüksekliğinde
                minLines = NOTE_MIN_LINES,
                // Uzarsa en fazla bu kadar satır, sonra kaydırılır
                maxLines = NOTE_MAX_LINES,
                // Hata durumu
                isError = state.error == EditorError.CONTENT_TOO_LONG,
                // Altındaki bilgi
                supportingText = fieldSupportingText(
                    // Hata mesajı
                    errorRes = R.plurals.editor_content_too_long.takeIf { state.error == EditorError.CONTENT_TOO_LONG },
                    // Şu anki uzunluk
                    length = content.text.length,
                    // Sınır
                    maxLength = ValidateItemDraftUseCase.MAX_CONTENT_LENGTH
                ),
                // Cümle başında büyük harf
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            )
        }
        // Görevde son tarih bölümü
        if (isTask) {
            // Bölümün başlığı: "Son tarih"
            Text(
                // Metin
                text = stringResource(R.string.editor_due_label),
                // Küçük başlık stili
                style = MaterialTheme.typography.titleSmall,
                // İkincil yazı rengi (panel zemini üzerinde kontrast kontrol edildi)
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            // Son tarih seçimi
            DueDateChips(
                // Seçili tarih
                selected = dueDate,
                // Bugün
                referenceDate = referenceDate,
                // Çipe dokununca tarihi değiştir
                onSelect = { date -> dueDate = date },
                // "Tarih seç"e dokununca takvimi aç
                onPickDate = { showDatePicker = true }
            )
        }
        // Ortak odada yeni ögenin görünürlüğü (seçili mod kilit veya grup simgesiyle açıkça görünür)
        state.visibility?.let { visibility -> VisibilityPicker(selected = visibility, onSelect = onVisibilityChange) }
        // Kaydet butonu
        Button(
            // Basınca kaydet
            onClick = submit,
            // Başlık boşken pasif
            enabled = canSubmit,
            // Sağa yaslı
            modifier = Modifier.align(Alignment.End)
        ) {
            // Yeni ögede "Ekle", düzenlemede "Kaydet"
            Text(stringResource(if (state.isNew) R.string.editor_add else R.string.editor_save))
        }
    }
    // Takvim penceresi
    if (showDatePicker) {
        // Seçilen günü dueDate'e yazar ve pencereyi kapatır
        DueDatePickerDialog(
            // Başlangıçta seçili gün: seçili tarih (geçmişteyse bugün)
            initialDate = dueDate?.takeIf { !it.isBefore(referenceDate) } ?: referenceDate,
            // Bugün (daha önceki günler seçilemez)
            referenceDate = referenceDate,
            // Gün seçilince
            onDateSelected = { date ->
                // Tarihi kaydet
                dueDate = date
                // Pencereyi kapat
                showDatePicker = false
            },
            // Vazgeçilince
            onDismiss = { showDatePicker = false }
        )
    }
}

// Görünürlük seçicisi: "Bana özel" (kilit) veya "Gruba açık" (grup) ve seçilenin ne anlama geldiği
@Composable
private fun VisibilityPicker(
    // Seçili görünürlük
    selected: ItemVisibility,
    // Seçilince
    onSelect: (ItemVisibility) -> Unit
) {
    // Alt alta
    Column(verticalArrangement = Arrangement.spacedBy(YakamozTheme.spacing.small)) {
        // "Kimler görsün?"
        Text(
            // Metin
            text = stringResource(R.string.editor_visibility_label),
            // Küçük başlık stili
            style = MaterialTheme.typography.titleSmall,
            // İkincil yazı rengi (panel zemini üzerinde kontrast kontrol edildi)
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        // İki seçenekli parçalı seçici
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            // Seçenekler
            val options = listOf(ItemVisibility.PRIVATE, ItemVisibility.GROUP)
            // Her seçenek
            options.forEachIndexed { index, option ->
                // Parça
                SegmentedButton(
                    // Seçili mi
                    selected = selected == option,
                    // Seç
                    onClick = { onSelect(option) },
                    // Şekil
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                    // Simge her zaman görünür: kilit veya grup
                    icon = {
                        // Simge
                        Icon(
                            // Kilit veya grup
                            painter = painterResource(if (option == ItemVisibility.PRIVATE) R.drawable.ic_lock else R.drawable.ic_group),
                            // Yazı zaten var
                            contentDescription = null,
                            // Küçük
                            modifier = Modifier.size(SegmentedButtonDefaults.IconSize)
                        )
                    }
                ) {
                    // "Bana özel" veya "Gruba açık"
                    Text(stringResource(if (option == ItemVisibility.PRIVATE) R.string.visibility_private else R.string.visibility_group))
                }
            }
        }
        // Seçilenin anlamı
        Text(
            // "Sadece sen görürsün" veya "Odadaki herkes görür"
            text = stringResource(if (selected == ItemVisibility.PRIVATE) R.string.visibility_private_hint else R.string.visibility_group_hint),
            // Küçük yazı
            style = MaterialTheme.typography.bodySmall,
            // İkincil yazı rengi
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// Son tarih çipleri: "Bugün", "Yarın" ve "Tarih seç". Seçili çipe tekrar dokununca tarih kaldırılır.
@Composable
private fun DueDateChips(
    // Seçili tarih (yoksa null)
    selected: LocalDate?,
    // Bugün
    referenceDate: LocalDate,
    // Tarih seçilince veya kaldırılınca çağrılır
    onSelect: (LocalDate?) -> Unit,
    // "Tarih seç"e dokununca çağrılır
    onPickDate: () -> Unit
) {
    // Yarın
    val tomorrow = referenceDate.plusDays(1)
    // Seçili tarih bugün veya yarın değilse "Tarih seç" çipi o tarihi gösterir
    val customDate = selected?.takeIf { it != referenceDate && it != tomorrow }
    // Kısa tarih biçimi
    val formatter = rememberDueDateFormatter()
    // Çipler yan yana, sığmazsa yana kaydırılır
    Row(
        // Satırın ayarları
        modifier = Modifier
            // Tam genişlik
            .fillMaxWidth()
            // Yana kaydırma
            .horizontalScroll(rememberScrollState()),
        // Çipler arasına küçük boşluk
        horizontalArrangement = Arrangement.spacedBy(YakamozTheme.spacing.small),
        // Ögeleri dikeyde ortala
        verticalAlignment = Alignment.CenterVertically
    ) {
        // "Bugün"
        FilterChip(
            // Seçili mi
            selected = selected == referenceDate,
            // Seçiliyse kaldır, değilse bugünü seç
            onClick = { onSelect(if (selected == referenceDate) null else referenceDate) },
            // Yazı
            label = { Text(stringResource(R.string.editor_due_today)) }
        )
        // "Yarın"
        FilterChip(
            // Seçili mi
            selected = selected == tomorrow,
            // Seçiliyse kaldır, değilse yarını seç
            onClick = { onSelect(if (selected == tomorrow) null else tomorrow) },
            // Yazı
            label = { Text(stringResource(R.string.editor_due_tomorrow)) }
        )
        // "Tarih seç" (veya seçilen tarih)
        FilterChip(
            // Başka bir tarih seçiliyse seçili görünür
            selected = customDate != null,
            // Seçiliyse kaldır, değilse takvimi aç
            onClick = { if (customDate != null) onSelect(null) else onPickDate() },
            // Yazı: seçilen tarih veya "Tarih seç"
            label = { Text(customDate?.let(formatter::format) ?: stringResource(R.string.editor_due_pick)) }
        )
    }
}

// Takvim penceresi. Bugünden önceki günler seçilemez.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DueDatePickerDialog(
    // Başlangıçta seçili gün
    initialDate: LocalDate,
    // Bugün
    referenceDate: LocalDate,
    // Gün seçilip "Tamam"a basılınca çağrılır
    onDateSelected: (LocalDate) -> Unit,
    // Vazgeçilince çağrılır
    onDismiss: () -> Unit
) {
    // Takvimin durumu. Takvim günleri UTC gece yarısı milisaniyesiyle tutar.
    val pickerState = rememberDatePickerState(
        // Başlangıçta seçili gün
        initialSelectedDateMillis = initialDate.toUtcMillis(),
        // Seçilebilir günler: bugün ve sonrası
        selectableDates = remember(referenceDate) {
            // Seçilebilirlik kuralı
            object : SelectableDates {
                // Gün bugünden önce değilse seçilebilir
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    // Bugünün başlangıcından sonra mı
                    utcTimeMillis >= referenceDate.toUtcMillis()

                // Bu yıldan önceki yıllar seçilemez
                override fun isSelectableYear(year: Int): Boolean = year >= referenceDate.year
            }
        }
    )
    // Takvim penceresi
    DatePickerDialog(
        // Dışına dokununca kapan
        onDismissRequest = onDismiss,
        // "Tamam"
        confirmButton = {
            // Seçili gün varsa bildir
            TextButton(
                // Basınca
                onClick = {
                    // Seçili günü tarihe çevirip bildir, seçim yoksa sadece kapat
                    pickerState.selectedDateMillis?.let { onDateSelected(it.utcMillisToLocalDate()) } ?: onDismiss()
                }
            ) {
                // "Tamam"
                Text(stringResource(R.string.editor_date_ok))
            }
        },
        // "Vazgeç"
        dismissButton = {
            // Kapat
            TextButton(onClick = onDismiss) {
                // "Vazgeç"
                Text(stringResource(R.string.editor_date_cancel))
            }
        }
    ) {
        // Takvimin kendisi
        DatePicker(state = pickerState)
    }
}

// Alanın altındaki bilgi: hata varsa hata mesajı, sınırın son kısmına gelindiyse "180/200" sayacı, yoksa hiçbir şey
private fun fieldSupportingText(
    // Hata mesajının çoğul kaynağı (yoksa null)
    errorRes: Int?,
    // Şu anki uzunluk
    length: Int,
    // Sınır
    maxLength: Int
): (@Composable () -> Unit)? = when {
    // Hata var: mesajı göster ("Başlık en fazla 200 karakter olabilir.")
    errorRes != null -> { { Text(pluralStringResource(errorRes, maxLength, maxLength)) } }
    // Sınırın son yüzde 20'si: sayacı göster
    length > maxLength * COUNTER_THRESHOLD -> { { Text(stringResource(R.string.editor_character_count, length, maxLength)) } }
    // Gösterilecek bir şey yok
    else -> null
}

// Panelin başlığının metni
private fun EditorState.headingRes(): Int = when {
    // Yeni görev
    isNew && type == ItemType.TASK -> R.string.editor_new_task
    // Görev düzenleme
    type == ItemType.TASK -> R.string.editor_edit_task
    // Yeni not
    isNew -> R.string.editor_new_note
    // Not düzenleme
    else -> R.string.editor_edit_note
}

// Günü takvimin kullandığı UTC gece yarısı milisaniyesine çevirir
private fun LocalDate.toUtcMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

// Takvimin UTC milisaniyesini güne çevirir
private fun Long.utcMillisToLocalDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

// Not alanının en az satır sayısı
private const val NOTE_MIN_LINES = 4

// Not alanının en fazla satır sayısı (sonrası kaydırılır)
private const val NOTE_MAX_LINES = 10

// Karakter sayacının göründüğü oran (sınırın yüzde 80'i)
private const val COUNTER_THRESHOLD = 0.8f
