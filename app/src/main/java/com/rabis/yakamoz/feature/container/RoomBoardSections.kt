package com.rabis.yakamoz.feature.container

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.ui.SectionCard
import com.rabis.yakamoz.domain.model.BoardEvent
import com.rabis.yakamoz.domain.model.BoardReminder
import com.rabis.yakamoz.domain.model.BoardTodo
import com.rabis.yakamoz.domain.model.Rsvp
import com.rabis.yakamoz.domain.model.UserProfile
import com.rabis.yakamoz.domain.usecase.BoardTodoRules
import com.rabis.yakamoz.feature.social.FriendAvatar
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

// Satırlardaki küçük avatarın genişliği
private val MINI_AVATAR_WIDTH = 24.dp

// Katılımcı avatarlarının genişliği
private val ATTENDEE_AVATAR_WIDTH = 28.dp

// Ortak yapılacaklar: üstte yapılmamışlar, altta son 7 günde yapılanlar
@Composable
fun TodoSection(
    // Yapılmamışlar
    open: List<BoardTodo>,
    // Yapılanlar
    done: List<BoardTodo>,
    // Ben
    myUid: String,
    // Kurucu
    ownerId: String,
    // Üyelerin profilleri
    members: Map<String, UserProfile>,
    // Tamamla
    onComplete: (BoardTodo) -> Unit,
    // Geri al
    onUndo: (BoardTodo) -> Unit,
    // Düzenle
    onEdit: (BoardTodo) -> Unit,
    // Sil
    onDelete: (BoardTodo) -> Unit
) {
    // Tema boşlukları
    val spacing = YakamozTheme.spacing
    // Kartlar alt alta
    Column(verticalArrangement = Arrangement.spacedBy(spacing.medium)) {
        // Yapılacaklar kartı
        SectionCard(title = stringResource(R.string.board_todos_open), subtitle = stringResource(R.string.board_todos_hint)) {
            // Boşsa açıklama
            if (open.isEmpty()) EmptyText(R.string.board_todos_empty)
            // Her görev
            open.forEach { todo ->
                // Satır
                TodoRow(
                    // Görev
                    todo = todo,
                    // Ekleyenin profili
                    person = members[todo.createdBy],
                    // Ekleyen
                    personLabel = R.string.board_added_by,
                    // Kutucuk her üyeye açık
                    checkEnabled = true,
                    // Yönetebilir mi
                    canManage = BoardTodoRules.canManage(todo, myUid, ownerId),
                    // Kutucuk
                    onCheck = { onComplete(todo) },
                    // Düzenle
                    onEdit = { onEdit(todo) },
                    // Sil
                    onDelete = { onDelete(todo) }
                )
            }
        }
        // Yapılanlar kartı (son 7 gün)
        if (done.isNotEmpty()) SectionCard(title = stringResource(R.string.board_todos_done), subtitle = stringResource(R.string.board_todos_done_hint)) {
            // Her görev
            done.forEach { todo ->
                // Satır
                TodoRow(
                    // Görev
                    todo = todo,
                    // Tamamlayanın profili
                    person = todo.doneBy?.let { members[it] },
                    // Tamamlayan
                    personLabel = R.string.board_done_by,
                    // Geri alabilir mi
                    checkEnabled = BoardTodoRules.canUndo(todo, myUid, ownerId),
                    // Yönetebilir mi
                    canManage = BoardTodoRules.canManage(todo, myUid, ownerId),
                    // Kutucuk: geri al
                    onCheck = { onUndo(todo) },
                    // Düzenle
                    onEdit = { onEdit(todo) },
                    // Sil
                    onDelete = { onDelete(todo) }
                )
            }
        }
    }
}

// Tek bir pano görevi satırı
@Composable
private fun TodoRow(
    // Görev
    todo: BoardTodo,
    // Satırın sonundaki avatarın sahibi (bilinmiyorsa null)
    person: UserProfile?,
    // Avatarın erişilebilirlik etiketi ("Ekleyen: Ece")
    personLabel: Int,
    // Kutucuk basılabilir mi
    checkEnabled: Boolean,
    // Düzenle ve sil menüsü görünsün mü
    canManage: Boolean,
    // Kutucuk
    onCheck: () -> Unit,
    // Düzenle
    onEdit: () -> Unit,
    // Sil
    onDelete: () -> Unit
) {
    // Tema boşlukları
    val spacing = YakamozTheme.spacing
    // Yan yana
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        // Tamamlandı kutucuğu
        Checkbox(checked = todo.done, onCheckedChange = { onCheck() }, enabled = checkEnabled)
        // Başlık
        Text(
            // Metin
            text = todo.title,
            // Kalan genişlik
            modifier = Modifier.weight(1f),
            // Yazı stili
            style = MaterialTheme.typography.bodyLarge,
            // Yapıldıysa ikincil renk
            color = if (todo.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            // Yapıldıysa üstü çizili
            textDecoration = if (todo.done) TextDecoration.LineThrough else null
        )
        // Kişinin küçük avatarı
        person?.let { profile ->
            // Avatar ve etiket
            Box(modifier = Modifier.padding(start = spacing.small)) {
                // Avatar
                PersonMark(profile = profile, label = stringResource(personLabel, profile.nick))
            }
        }
        // Menü
        if (canManage) ManageMenu(onEdit = onEdit, onDelete = onDelete)
    }
}

// Etkinlikler: her etkinlik ayrı bir kart
@Composable
fun EventSection(
    // Etkinlikler
    events: List<BoardEvent>,
    // Ben
    myUid: String,
    // Kurucu
    ownerId: String,
    // Üyelerin profilleri
    members: Map<String, UserProfile>,
    // Cevap
    onRsvp: (BoardEvent, Rsvp) -> Unit,
    // Düzenle
    onEdit: (BoardEvent) -> Unit,
    // Sil
    onDelete: (BoardEvent) -> Unit
) {
    // Tema boşlukları
    val spacing = YakamozTheme.spacing
    // Tarih ve saat biçimi (telefonun diline göre)
    val locale = LocalConfiguration.current.locales[0]
    // Biçimlendirici
    val formatter = remember(locale) { DateTimeFormatter.ofLocalizedDateTime(FormatStyle.FULL, FormatStyle.SHORT).withLocale(locale) }
    // Şu an (geçmiş etkinlik ayrımı için)
    val now = remember(events) { System.currentTimeMillis() }
    // Kartlar alt alta
    Column(verticalArrangement = Arrangement.spacedBy(spacing.medium)) {
        // Boşsa açıklama kartı
        if (events.isEmpty()) SectionCard(title = stringResource(R.string.board_tab_events), subtitle = stringResource(R.string.board_events_hint)) {
            // Açıklama
            EmptyText(R.string.board_events_empty)
        }
        // Her etkinlik
        events.forEach { event ->
            // Benim cevabım
            val mine = event.rsvp[myUid]
            // Katılanlar
            val attendees = event.rsvp.filterValues { it == Rsvp.YES }.keys.mapNotNull { members[it] }
            // Etkinlik kartı
            SectionCard(
                // Konu
                title = event.title,
                // Tarih ve saat (geçtiyse "Geçti" eki)
                subtitle = formatter.format(Instant.ofEpochMilli(event.startsAtMillis).atZone(ZoneId.systemDefault())).let { time ->
                    // Geçmiş mi
                    if (event.startsAtMillis < now) stringResource(R.string.board_event_past, time) else time
                },
                // Ekleyen veya kurucuysa menü
                action = if (event.createdBy == myUid || ownerId == myUid) ({ ManageMenu(onEdit = { onEdit(event) }, onDelete = { onDelete(event) }) }) else null
            ) {
                // Yer
                if (event.place.isNotBlank()) IconLine(icon = R.drawable.ic_location_on, text = event.place)
                // Açıklama
                if (event.note.isNotBlank()) Text(text = event.note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                // Ekleyen
                members[event.createdBy]?.let { profile ->
                    // "Ekleyen: Ece"
                    Text(text = stringResource(R.string.board_added_by, profile.nick), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                // Katılım seçimi (geçmiş etkinlikte değil)
                if (event.startsAtMillis >= now) Row(horizontalArrangement = Arrangement.spacedBy(spacing.small)) {
                    // Katılıyorum
                    FilterChip(selected = mine == Rsvp.YES, onClick = { onRsvp(event, Rsvp.YES) }, label = { Text(stringResource(R.string.board_rsvp_yes)) })
                    // Katılmıyorum
                    FilterChip(selected = mine == Rsvp.NO, onClick = { onRsvp(event, Rsvp.NO) }, label = { Text(stringResource(R.string.board_rsvp_no)) })
                }
                // Katılanlar
                if (attendees.isNotEmpty()) AttendeeRow(attendees)
            }
        }
    }
}

// Katılanların avatarları ve sayısı
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AttendeeRow(attendees: List<UserProfile>) {
    // Tema boşlukları
    val spacing = YakamozTheme.spacing
    // Alt alta: sayı ve avatarlar
    Column(verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
        // "3 kişi katılıyor"
        Text(
            // Metin
            text = androidx.compose.ui.res.pluralStringResource(R.plurals.board_attendees, attendees.size, attendees.size),
            // Küçük etiket
            style = MaterialTheme.typography.labelMedium,
            // İkincil renk
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        // Avatarlar (sığmazsa alt satıra)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
            // Her katılan
            attendees.forEach { profile ->
                // Avatar
                FriendAvatar(profile = profile, working = false, width = ATTENDEE_AVATAR_WIDTH)
            }
        }
    }
}

// Hatırlatmalar: tek kartta, her biri bir satır
@Composable
fun ReminderSection(
    // Hatırlatmalar
    reminders: List<BoardReminder>,
    // Ben
    myUid: String,
    // Kurucu
    ownerId: String,
    // Üyelerin profilleri
    members: Map<String, UserProfile>,
    // Düzenle
    onEdit: (BoardReminder) -> Unit,
    // Sil
    onDelete: (BoardReminder) -> Unit
) {
    // Tema boşlukları
    val spacing = YakamozTheme.spacing
    // Tarih biçimi
    val locale = LocalConfiguration.current.locales[0]
    // Biçimlendirici
    val formatter = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    // Bugün
    val today = remember { LocalDate.now() }
    // Hatırlatmalar kartı
    SectionCard(title = stringResource(R.string.board_tab_reminders), subtitle = stringResource(R.string.board_reminders_hint)) {
        // Boşsa açıklama
        if (reminders.isEmpty()) EmptyText(R.string.board_reminders_empty)
        // Her hatırlatma
        reminders.forEach { reminder ->
            // Yan yana
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                // İğne ikonu
                Icon(painter = painterResource(R.drawable.ic_push_pin), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                // Metin ve tarih
                Column(modifier = Modifier.weight(1f).padding(start = spacing.small)) {
                    // Metin
                    Text(text = reminder.text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                    // Tarih varsa
                    reminder.date?.let { date ->
                        // Bugünse "Bugün", değilse tarih
                        Text(
                            // Metin
                            text = if (date == today) stringResource(R.string.board_reminder_today) else formatter.format(date),
                            // Küçük etiket
                            style = MaterialTheme.typography.labelMedium,
                            // Geçmişse ikincil, değilse ana renk
                            color = if (date.isBefore(today)) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                        )
                    }
                }
                // Ekleyenin avatarı
                members[reminder.createdBy]?.let { profile ->
                    // Avatar
                    PersonMark(profile = profile, label = stringResource(R.string.board_added_by, profile.nick))
                }
                // Menü (ekleyen veya kurucu)
                if (reminder.createdBy == myUid || ownerId == myUid) ManageMenu(onEdit = { onEdit(reminder) }, onDelete = { onDelete(reminder) })
            }
        }
    }
}

// Kişinin küçük avatarı (erişilebilirlik etiketiyle)
@Composable
private fun PersonMark(profile: UserProfile, label: String) {
    // Ekran okuyucu için etiketli kutu
    Box(modifier = Modifier.semantics { contentDescription = label }) {
        // Avatar
        FriendAvatar(profile = profile, working = false, width = MINI_AVATAR_WIDTH)
    }
}

// İkonlu bir bilgi satırı (ör. yer)
@Composable
private fun IconLine(icon: Int, text: String) {
    // Yan yana
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(YakamozTheme.spacing.small)) {
        // İkon
        Icon(painter = painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(ICON_LINE_SIZE))
        // Metin
        Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

// Boş bölüm açıklaması
@Composable
private fun EmptyText(text: Int) {
    // Açıklama
    Text(text = stringResource(text), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

// Düzenle ve sil menüsü
@Composable
private fun ManageMenu(onEdit: () -> Unit, onDelete: () -> Unit) {
    // Menü açık mı
    var open by remember { mutableStateOf(false) }
    // Buton ve menü
    Box {
        // Üç nokta
        IconButton(onClick = { open = true }) {
            // İkon
            Icon(painter = painterResource(R.drawable.ic_more_vert), contentDescription = stringResource(R.string.board_more))
        }
        // Menü
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            // Düzenle
            DropdownMenuItem(
                // Yazı
                text = { Text(stringResource(R.string.board_edit)) },
                // İkon
                leadingIcon = { Icon(painter = painterResource(R.drawable.ic_edit), contentDescription = null) },
                // Basınca
                onClick = { open = false; onEdit() }
            )
            // Sil
            DropdownMenuItem(
                // Yazı
                text = { Text(stringResource(R.string.board_delete_confirm)) },
                // İkon
                leadingIcon = { Icon(painter = painterResource(R.drawable.ic_delete), contentDescription = null) },
                // Basınca
                onClick = { open = false; onDelete() }
            )
        }
    }
}

// Bilgi satırı ikonunun boyutu
private val ICON_LINE_SIZE = 18.dp
