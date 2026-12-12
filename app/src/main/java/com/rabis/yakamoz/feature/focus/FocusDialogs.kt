package com.rabis.yakamoz.feature.focus

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.domain.model.FocusLimits
import com.rabis.yakamoz.domain.model.FocusPreset
import com.rabis.yakamoz.domain.model.FocusSettings
import com.rabis.yakamoz.domain.model.FocusTask
import kotlin.math.roundToInt

// "Bitir" onayı. Odakta çalışılan sürenin kaydedileceğini, molada molanın atlanacağını söyler.
@Composable
fun FinishDialog(
    // Mola mı
    isBreak: Boolean,
    // "Bitir"
    onConfirm: () -> Unit,
    // "Vazgeç"
    onDismiss: () -> Unit
) {
    // Onay penceresi
    AlertDialog(
        // Dışına basınca veya geri tuşunda vazgeç
        onDismissRequest = onDismiss,
        // Başlık
        title = { Text(text = stringResource(if (isBreak) R.string.focus_finish_break_title else R.string.focus_finish_focus_title)) },
        // Açıklama
        text = { Text(text = stringResource(if (isBreak) R.string.focus_finish_break_body else R.string.focus_finish_focus_body)) },
        // "Bitir"
        confirmButton = {
            // Buton
            TextButton(onClick = onConfirm) {
                // Yazı
                Text(text = stringResource(R.string.focus_finish_confirm))
            }
        },
        // "Vazgeç"
        dismissButton = {
            // Buton
            TextButton(onClick = onDismiss) {
                // Yazı
                Text(text = stringResource(R.string.focus_finish_dismiss))
            }
        }
    )
}

// Bildirim izni istenmeden önce nedenini anlatan pencere
@Composable
fun NotificationRationaleDialog(
    // "Devam et": sistemin izin penceresini aç
    onConfirm: () -> Unit,
    // "Şimdi değil": izinsiz devam et
    onDismiss: () -> Unit
) {
    // Açıklama penceresi
    AlertDialog(
        // Dışına basınca "Şimdi değil" sayılır
        onDismissRequest = onDismiss,
        // Başlık
        title = { Text(text = stringResource(R.string.focus_notification_rationale_title)) },
        // Neden istediğimiz
        text = { Text(text = stringResource(R.string.focus_notification_rationale_body)) },
        // "Devam et"
        confirmButton = {
            // Buton
            TextButton(onClick = onConfirm) {
                // Yazı
                Text(text = stringResource(R.string.focus_notification_rationale_confirm))
            }
        },
        // "Şimdi değil"
        dismissButton = {
            // Buton
            TextButton(onClick = onDismiss) {
                // Yazı
                Text(text = stringResource(R.string.focus_notification_rationale_dismiss))
            }
        }
    )
}

// Görev seçimi: kişisel konteynerdeki yapılmamış görevler ve "Görevsiz odaklan"
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskPickerSheet(
    // Görevler
    tasks: List<FocusTask>,
    // Seçili görev
    selected: FocusTask?,
    // Seçim (null: görevsiz)
    onSelect: (FocusTask?) -> Unit,
    // Kapat
    onDismiss: () -> Unit
) {
    // Ortak boşluklar
    val spacing = YakamozTheme.spacing
    // Alttan açılan panel
    ModalBottomSheet(onDismissRequest = onDismiss) {
        // Başlık
        Text(
            // "Neye odaklanacaksın?"
            text = stringResource(R.string.focus_task_sheet_title),
            // Başlık stili
            style = MaterialTheme.typography.titleLarge,
            // Kenar boşluğu
            modifier = Modifier.padding(horizontal = spacing.screenHorizontal, vertical = spacing.small)
        )
        // Liste
        LazyColumn(modifier = Modifier.navigationBarsPadding()) {
            // "Görevsiz odaklan"
            item {
                // Satır
                TaskOption(title = stringResource(R.string.focus_task_none), roomName = null, selected = selected == null, onClick = { onSelect(null) })
            }
            // Görev yoksa açıklama
            if (tasks.isEmpty()) {
                // Açıklama
                item {
                    // "Kişisel alanında yapılacak görev yok."
                    Text(
                        // Metin
                        text = stringResource(R.string.focus_task_empty),
                        // Gövde stili
                        style = MaterialTheme.typography.bodyMedium,
                        // İkincil yazı rengi
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        // Kenar boşluğu
                        modifier = Modifier.padding(horizontal = spacing.screenHorizontal, vertical = spacing.medium)
                    )
                }
            }
            // Görevler
            items(tasks, key = { it.id }) { task ->
                // Satır
                TaskOption(title = task.title, roomName = task.roomName, selected = selected?.id == task.id, onClick = { onSelect(task) })
            }
        }
    }
}

// Görev seçim satırı: seçiliyse sağda onay işareti
@Composable
private fun TaskOption(
    // Yazı
    title: String,
    // Ortak odadaysa odanın adı
    roomName: String?,
    // Seçili mi
    selected: Boolean,
    // Basınca
    onClick: () -> Unit
) {
    // Liste satırı
    ListItem(
        // Yazı
        headlineContent = { Text(text = title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        // Ortak odadaysa altında oda adı
        supportingContent = roomName?.let { name -> { Text(text = name, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
        // Seçiliyse onay işareti
        trailingContent = if (selected) {
            // İşaret (seçili olduğu bilgisi satırın durumundan okunur)
            { Icon(painter = painterResource(R.drawable.ic_check), contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
        } else null,
        // Panelin zeminini kullan
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        // Tek seçimli satır
        modifier = Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
    )
}

// Özel süre paneli: odak 5-60, mola 1-30 dakika
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomDurationSheet(
    // Mevcut ayar (kaydırıcılar özel sürelerle başlar)
    settings: FocusSettings,
    // Kaydet
    onSave: (FocusSettings) -> Unit,
    // Kapat
    onDismiss: () -> Unit
) {
    // Ortak boşluklar
    val spacing = YakamozTheme.spacing
    // Odak süresi (dakika)
    var focusMinutes by rememberSaveable { mutableIntStateOf(settings.customFocusMinutes.coerceIn(FocusLimits.FOCUS_MINUTES)) }
    // Mola süresi (dakika)
    var breakMinutes by rememberSaveable { mutableIntStateOf(settings.customBreakMinutes.coerceIn(FocusLimits.BREAK_MINUTES)) }
    // Alttan açılan panel
    ModalBottomSheet(onDismissRequest = onDismiss) {
        // Dikey düzen
        Column(
            // Kenar boşlukları
            modifier = Modifier
                // Tüm ekranların ortak yatay boşluğu
                .padding(horizontal = spacing.screenHorizontal)
                // Gezinme çubuğuna çarpmasın
                .navigationBarsPadding()
                // Alt boşluk
                .padding(bottom = spacing.medium),
            // Ögeler arası boşluk
            verticalArrangement = Arrangement.spacedBy(spacing.small)
        ) {
            // "Özel süre"
            Text(text = stringResource(R.string.focus_custom_title), style = MaterialTheme.typography.titleLarge)
            // "Odak: 30 dk"
            Text(text = stringResource(R.string.focus_custom_focus, focusMinutes), style = MaterialTheme.typography.bodyLarge)
            // Odak kaydırıcısı (dakika dakika)
            MinuteSlider(value = focusMinutes, range = FocusLimits.FOCUS_MINUTES, onChange = { focusMinutes = it })
            // "Mola: 5 dk"
            Text(text = stringResource(R.string.focus_custom_break, breakMinutes), style = MaterialTheme.typography.bodyLarge)
            // Mola kaydırıcısı
            MinuteSlider(value = breakMinutes, range = FocusLimits.BREAK_MINUTES, onChange = { breakMinutes = it })
            // Kaydet
            Button(
                // Özel seçeneği bu sürelerle kaydet
                onClick = { onSave(settings.copy(preset = FocusPreset.CUSTOM, customFocusMinutes = focusMinutes, customBreakMinutes = breakMinutes)) },
                // Tam genişlik
                modifier = Modifier.fillMaxWidth()
            ) {
                // Yazı
                Text(text = stringResource(R.string.focus_custom_save))
            }
        }
    }
}

// Dakika seçen kaydırıcı (her adım bir dakika)
@Composable
private fun MinuteSlider(
    // Değer
    value: Int,
    // Aralık
    range: IntRange,
    // Değişince
    onChange: (Int) -> Unit
) {
    // Kaydırıcı
    Slider(
        // Değer
        value = value.toFloat(),
        // Tam dakikaya yuvarla
        onValueChange = { onChange(it.roundToInt()) },
        // Aralık
        valueRange = range.first.toFloat()..range.last.toFloat(),
        // Uçlar arasındaki ara adım sayısı (her dakika bir adım)
        steps = range.last - range.first - 1
    )
}
