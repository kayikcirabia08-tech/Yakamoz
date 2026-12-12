package com.rabis.yakamoz.feature.container

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import android.text.format.DateFormat
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.domain.model.BoardEvent
import com.rabis.yakamoz.domain.model.BoardLimits
import com.rabis.yakamoz.domain.model.BoardReminder
import com.rabis.yakamoz.domain.model.BoardTodo
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

// Pano görevi ekleme veya düzenleme paneli: tek bir başlık alanı
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoEditorSheet(
    // Düzenlenen görev (yeni ise null)
    todo: BoardTodo?,
    // Kaydet
    onSave: (String) -> Unit,
    // Kapat
    onDismiss: () -> Unit
) {
    // Başlık
    var title by rememberSaveable { mutableStateOf(todo?.title.orEmpty()) }
    // Panel
    BoardSheet(
        // Başlık
        heading = stringResource(if (todo == null) R.string.board_todo_new else R.string.board_todo_edit),
        // Kaydet basılabilir mi
        canSave = title.isNotBlank(),
        // Kaydet
        onSave = { onSave(title) },
        // Kapat
        onDismiss = onDismiss
    ) {
        // Başlık alanı
        BoardTextField(value = title, onValueChange = { title = it.take(BoardLimits.TODO_TITLE_MAX) }, label = R.string.board_todo_title, max = BoardLimits.TODO_TITLE_MAX)
    }
}

// Etkinlik ekleme veya düzenleme paneli: konu, yer, açıklama, gün ve saat
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventEditorSheet(
    // Düzenlenen etkinlik (yeni ise null)
    event: BoardEvent?,
    // Kaydet
    onSave: (EventDraft) -> Unit,
    // Kapat
    onDismiss: () -> Unit
) {
    // Başlangıçtaki an: etkinliğin anı veya yarın 18:00
    val initial = remember(event) {
        // Etkinlik varsa onun anı
        event?.let { LocalDateTime.ofInstant(Instant.ofEpochMilli(it.startsAtMillis), ZoneId.systemDefault()) }
            // Yoksa yarın akşam
            ?: LocalDate.now().plusDays(1).atTime(DEFAULT_EVENT_HOUR, 0)
    }
    // Konu
    var title by rememberSaveable { mutableStateOf(event?.title.orEmpty()) }
    // Yer
    var place by rememberSaveable { mutableStateOf(event?.place.orEmpty()) }
    // Açıklama
    var note by rememberSaveable { mutableStateOf(event?.note.orEmpty()) }
    // Gün
    var date by rememberSaveable { mutableStateOf(initial.toLocalDate()) }
    // Saat
    var time by rememberSaveable { mutableStateOf(initial.toLocalTime()) }
    // Takvim açık mı
    var dateOpen by rememberSaveable { mutableStateOf(false) }
    // Saat seçici açık mı
    var timeOpen by rememberSaveable { mutableStateOf(false) }
    // Seçilen an gelecekte mi (geçmişe etkinlik kurulamaz)
    val inFuture = LocalDateTime.of(date, time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() > System.currentTimeMillis()
    // Biçimler (telefonun diline göre)
    val locale = LocalConfiguration.current.locales[0]
    // Gün biçimi
    val dateFormatter = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    // Saat biçimi
    val timeFormatter = remember(locale) { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale) }
    // Telefon 24 saat mi kullanıyor
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    // Tema boşlukları
    val spacing = YakamozTheme.spacing
    // Panel
    BoardSheet(
        // Başlık
        heading = stringResource(if (event == null) R.string.board_event_new else R.string.board_event_edit),
        // Konu yazılı ve an gelecekte
        canSave = title.isNotBlank() && inFuture,
        // Kaydet
        onSave = { onSave(EventDraft(title, place, note, date, time)) },
        // Kapat
        onDismiss = onDismiss
    ) {
        // Konu
        BoardTextField(value = title, onValueChange = { title = it.take(BoardLimits.EVENT_TITLE_MAX) }, label = R.string.board_event_title, max = BoardLimits.EVENT_TITLE_MAX)
        // Yer
        BoardTextField(value = place, onValueChange = { place = it.take(BoardLimits.EVENT_PLACE_MAX) }, label = R.string.board_event_place, max = BoardLimits.EVENT_PLACE_MAX)
        // Açıklama
        BoardTextField(value = note, onValueChange = { note = it.take(BoardLimits.EVENT_NOTE_MAX) }, label = R.string.board_event_note, max = BoardLimits.EVENT_NOTE_MAX, singleLine = false)
        // Gün ve saat butonları
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.small)) {
            // Gün
            OutlinedButton(onClick = { dateOpen = true }, modifier = Modifier.weight(1f)) {
                // İkon
                Icon(painter = painterResource(R.drawable.ic_event), contentDescription = null)
                // Gün
                Text(text = dateFormatter.format(date), modifier = Modifier.padding(start = spacing.small))
            }
            // Saat
            OutlinedButton(onClick = { timeOpen = true }, modifier = Modifier.weight(1f)) {
                // İkon
                Icon(painter = painterResource(R.drawable.ic_schedule), contentDescription = null)
                // Saat
                Text(text = timeFormatter.format(time), modifier = Modifier.padding(start = spacing.small))
            }
        }
        // Geçmiş an uyarısı
        if (!inFuture) Text(text = stringResource(R.string.board_event_in_past), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        // Hatırlatma bilgisi
        Text(text = stringResource(R.string.board_event_alarm_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    // Takvim
    if (dateOpen) DueDatePickerDialog(
        // Seçili gün
        initialDate = date,
        // Bugün ve sonrası seçilebilir
        referenceDate = LocalDate.now(),
        // Seçildi
        onDateSelected = { picked -> date = picked; dateOpen = false },
        // Kapat
        onDismiss = { dateOpen = false }
    )
    // Saat seçici
    if (timeOpen) EventTimeDialog(
        // Seçili saat
        initial = time,
        // 24 saat mi
        is24Hour = is24Hour,
        // Seçildi
        onPicked = { picked -> time = picked; timeOpen = false },
        // Kapat
        onDismiss = { timeOpen = false }
    )
}

// Saat seçme penceresi
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EventTimeDialog(
    // Başlangıçtaki saat
    initial: LocalTime,
    // 24 saat düzeni
    is24Hour: Boolean,
    // Seçildi
    onPicked: (LocalTime) -> Unit,
    // Kapat
    onDismiss: () -> Unit
) {
    // Saat seçicinin durumu
    val pickerState = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = is24Hour)
    // Pencere
    AlertDialog(
        // Dışına dokununca kapan
        onDismissRequest = onDismiss,
        // Tamam
        confirmButton = { TextButton(onClick = { onPicked(LocalTime.of(pickerState.hour, pickerState.minute)) }) { Text(stringResource(R.string.editor_date_ok)) } },
        // Vazgeç
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.board_cancel)) } },
        // Saat kadranı
        text = { TimePicker(state = pickerState) }
    )
}

// Hatırlatma ekleme veya düzenleme paneli: metin ve isteğe bağlı gün
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderEditorSheet(
    // Düzenlenen hatırlatma (yeni ise null)
    reminder: BoardReminder?,
    // Kaydet
    onSave: (String, LocalDate?) -> Unit,
    // Kapat
    onDismiss: () -> Unit
) {
    // Metin
    var text by rememberSaveable { mutableStateOf(reminder?.text.orEmpty()) }
    // Gün (isteğe bağlı)
    var date by rememberSaveable { mutableStateOf(reminder?.date) }
    // Takvim açık mı
    var dateOpen by rememberSaveable { mutableStateOf(false) }
    // Gün biçimi
    val locale = LocalConfiguration.current.locales[0]
    // Biçimlendirici
    val formatter = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    // Tema boşlukları
    val spacing = YakamozTheme.spacing
    // Panel
    BoardSheet(
        // Başlık
        heading = stringResource(if (reminder == null) R.string.board_reminder_new else R.string.board_reminder_edit),
        // Metin yazılı
        canSave = text.isNotBlank(),
        // Kaydet
        onSave = { onSave(text, date) },
        // Kapat
        onDismiss = onDismiss
    ) {
        // Metin
        BoardTextField(value = text, onValueChange = { text = it.take(BoardLimits.REMINDER_TEXT_MAX) }, label = R.string.board_reminder_text, max = BoardLimits.REMINDER_TEXT_MAX, singleLine = false)
        // Gün seçimi
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.small)) {
            // Gün butonu
            OutlinedButton(onClick = { dateOpen = true }) {
                // İkon
                Icon(painter = painterResource(R.drawable.ic_event), contentDescription = null)
                // Gün veya "Gün ekle"
                Text(text = date?.let(formatter::format) ?: stringResource(R.string.board_reminder_add_date), modifier = Modifier.padding(start = spacing.small))
            }
            // Gün varsa kaldır
            if (date != null) TextButton(onClick = { date = null }) { Text(stringResource(R.string.board_reminder_remove_date)) }
        }
        // Hatırlatma bilgisi
        Text(text = stringResource(R.string.board_reminder_alarm_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    // Takvim
    if (dateOpen) DueDatePickerDialog(
        // Seçili gün veya bugün
        initialDate = date ?: LocalDate.now(),
        // Bugün ve sonrası
        referenceDate = LocalDate.now(),
        // Seçildi
        onDateSelected = { picked -> date = picked; dateOpen = false },
        // Kapat
        onDismiss = { dateOpen = false }
    )
}

// Panoların ortak alt paneli: başlık, alanlar ve Kaydet butonu
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BoardSheet(
    // Başlık
    heading: String,
    // Kaydet basılabilir mi
    canSave: Boolean,
    // Kaydet
    onSave: () -> Unit,
    // Kapat
    onDismiss: () -> Unit,
    // Alanlar
    content: @Composable () -> Unit
) {
    // Tam açılan panel
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // Tema boşlukları
    val spacing = YakamozTheme.spacing
    // Panel
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        // Alt alta
        Column(
            // Kenar boşlukları ve sistem çubuğu
            modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.screenHorizontal).padding(bottom = spacing.medium).navigationBarsPadding(),
            // Aralar
            verticalArrangement = Arrangement.spacedBy(spacing.medium)
        ) {
            // Başlık
            Text(text = heading, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            // Alanlar
            content()
            // Kaydet
            Button(onClick = onSave, enabled = canSave, modifier = Modifier.fillMaxWidth()) {
                // Yazı
                Text(stringResource(R.string.board_save))
            }
        }
    }
}

// Karakter sayaçlı metin alanı
@Composable
private fun BoardTextField(
    // Değer
    value: String,
    // Değişince
    onValueChange: (String) -> Unit,
    // Etiket
    label: Int,
    // En fazla karakter
    max: Int,
    // Tek satır mı
    singleLine: Boolean = true
) {
    // Alan
    OutlinedTextField(
        // Değer
        value = value,
        // Değişince
        onValueChange = onValueChange,
        // Tam genişlik
        modifier = Modifier.fillMaxWidth(),
        // Etiket
        label = { Text(stringResource(label)) },
        // Sayaç
        supportingText = { Text(stringResource(R.string.board_char_count, value.length, max)) },
        // Satır
        singleLine = singleLine,
        // Çok satırlıysa en fazla 4 satır
        maxLines = if (singleLine) 1 else MULTILINE_MAX_LINES,
        // Cümle başı büyük harf
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
    )
}

// Yeni etkinliğin varsayılan saati (18:00)
private const val DEFAULT_EVENT_HOUR = 18

// Çok satırlı alanın en fazla satır sayısı
private const val MULTILINE_MAX_LINES = 4
