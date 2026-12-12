package com.rabis.yakamoz.feature.container

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.room.SharedIsometricRoom
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.ui.SceneTextScrim
import com.rabis.yakamoz.core.ui.StreakBadge
import com.rabis.yakamoz.core.ui.currentStreakStatus
import com.rabis.yakamoz.domain.model.UserProfile
import com.rabis.yakamoz.feature.social.FriendAvatar
import com.rabis.yakamoz.feature.social.WorkingStatusText
import com.rabis.yakamoz.feature.social.levelText

// Ortak oda ekranının üst kısmı: geri butonu, oda adı, kişi ve çalışan sayısı, oda menüsü ve izometrik ortak oda
@Composable
internal fun SharedRoomHeader(
    // Odanın durumu
    state: SharedRoomUiState,
    // Şu an (çalışıyor bilgisi)
    nowMillis: Long,
    // Geri
    onBack: () -> Unit,
    // Bir avatara dokunuldu
    onMemberClick: (String) -> Unit,
    // Duvardaki panoya dokunuldu
    onBoardClick: () -> Unit,
    // "Arkadaş davet et"
    onInvite: () -> Unit,
    // "Odadan ayrıl"
    onLeave: () -> Unit,
    // "Odayı sil"
    onDelete: () -> Unit
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Oda (henüz gelmediyse sadece geri butonu ve gösterge)
    val room = state.room
    // Menü açık mı
    var menuOpen by remember { mutableStateOf(false) }
    // Ögeler alt alta
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.small)) {
        // Geri ve menü butonları
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // Geri butonu (opak zeminli)
            FilledTonalIconButton(onClick = onBack) {
                // Geri oku
                Icon(painter = painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.container_back))
            }
            // Boşluk
            Box(modifier = Modifier.weight(1f))
            // Menü (oda geldiyse)
            if (room != null) {
                // Menü kutusu
                Box {
                    // Menü butonu (opak zeminli)
                    FilledTonalIconButton(onClick = { menuOpen = true }) {
                        // Üç nokta
                        Icon(painter = painterResource(R.drawable.ic_more_vert), contentDescription = stringResource(R.string.shared_room_menu))
                    }
                    // Menü
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        // Kurucunun seçenekleri
                        if (state.isOwner) {
                            // "Arkadaş davet et"
                            DropdownMenuItem(
                                // Yazı
                                text = { Text(stringResource(R.string.shared_room_invite)) },
                                // İkon
                                leadingIcon = { Icon(painter = painterResource(R.drawable.ic_person_add), contentDescription = null) },
                                // Seçilince
                                onClick = {
                                    // Menüyü kapat
                                    menuOpen = false
                                    // Paneli aç
                                    onInvite()
                                }
                            )
                            // "Odayı sil" (hata renginde)
                            DropdownMenuItem(
                                // Yazı
                                text = { Text(stringResource(R.string.shared_room_delete)) },
                                // İkon
                                leadingIcon = { Icon(painter = painterResource(R.drawable.ic_delete), contentDescription = null) },
                                // Seçilince
                                onClick = {
                                    // Menüyü kapat
                                    menuOpen = false
                                    // Onay iste
                                    onDelete()
                                },
                                // Hata renginde (menü zemini üzerinde kontrast kontrol edildi)
                                colors = MenuDefaults.itemColors(textColor = MaterialTheme.colorScheme.error, leadingIconColor = MaterialTheme.colorScheme.error)
                            )
                        } else {
                            // "Odadan ayrıl"
                            DropdownMenuItem(
                                // Yazı
                                text = { Text(stringResource(R.string.shared_room_leave)) },
                                // İkon
                                leadingIcon = { Icon(painter = painterResource(R.drawable.ic_logout), contentDescription = null) },
                                // Seçilince
                                onClick = {
                                    // Menüyü kapat
                                    menuOpen = false
                                    // Onay iste
                                    onLeave()
                                }
                            )
                        }
                    }
                }
            }
        }
        // Oda gelmediyse gösterge
        if (room == null) {
            // Ortada
            Box(modifier = Modifier.fillMaxWidth().padding(spacing.large), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            // Bitti
            return@Column
        }
        // Çalışan sayısı
        val working = room.workingCount(state.members, nowMillis)
        // Ad ve bilgiler sahnenin üstünde, koruyucu zeminde
        SceneTextScrim {
            // Alt alta
            Column(verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
                // Oda adı
                Text(text = room.name, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                // "3/4 kişi"
                Text(
                    // Metin
                    text = stringResource(R.string.shared_room_members, room.memberIds.size, room.capacity),
                    // Gövde yazı stili
                    style = MaterialTheme.typography.bodyMedium,
                    // İkincil renk (koruyucu zemin üzerinde kontrast kontrol edildi)
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        // Çalışan sayısı kapsülü (opak zeminli)
        WorkingPill(working = working)
        // İzometrik ortak oda: avatara dokununca üyenin profil kartı açılır
        SharedIsometricRoom(
            // Odanın duvarı
            wall = room.wall,
            // Koltuk sayısı
            capacity = room.capacity,
            // Üyeler
            seats = room.seats(state.members, nowMillis),
            // Avatara veya masaya dokunma
            onSeatClick = onMemberClick,
            // Profil kartı açıkken kamera o üyenin masasına yaklaşır
            focusedSeat = state.selectedMember,
            // Sol duvardaki panoya dokunma
            onBoardClick = onBoardClick,
            // Tam genişlik, sabit yükseklik
            modifier = Modifier.fillMaxWidth().height(SHARED_ROOM_HEIGHT)
        )
    }
}

// Üyenin profil kartı: avatar, ad, seviye, seri, çalışıyor bilgisi; arkadaşsa "Dürt", kurucuysan "Odadan çıkar"
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MemberSheet(
    // Üyenin profili
    profile: UserProfile,
    // Kendisi mi
    isMe: Boolean,
    // Arkadaş mı (null: bakılıyor)
    isFriend: Boolean?,
    // Kullanıcı kurucu mu (üye çıkarabilir)
    canRemove: Boolean,
    // Şu an
    nowMillis: Long,
    // "Dürt"
    onNudge: () -> Unit,
    // "Odadan çıkar"
    onRemove: () -> Unit,
    // Kapat
    onDismiss: () -> Unit
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Panel tam açılır
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // Alttan açılan panel
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        // İçerik ortalı
        Column(
            // Kenar boşlukları
            modifier = Modifier.fillMaxWidth().padding(start = spacing.large, end = spacing.large, bottom = spacing.large),
            // Ortala
            horizontalAlignment = Alignment.CenterHorizontally,
            // Aradaki boşluk
            verticalArrangement = Arrangement.spacedBy(spacing.small)
        ) {
            // Büyük avatar (çalışıyorsa çalışma halinde)
            FriendAvatar(profile = profile, working = profile.focusPresence?.isWorkingAt(nowMillis) == true, width = SHEET_AVATAR_WIDTH)
            // Ad
            Text(text = profile.nick, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            // Seviye
            Text(text = levelText(profile), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            // Seri
            StreakBadge(element = profile.element, status = currentStreakStatus(profile.streak))
            // Çalışıyor bilgisi
            WorkingStatusText(presence = profile.focusPresence, nowMillis = nowMillis)
            // Butonlar
            Row(
                // Üstten boşluk
                modifier = Modifier.padding(top = spacing.small),
                // Aradaki boşluk
                horizontalArrangement = Arrangement.spacedBy(spacing.small)
            ) {
                // Kurucu başka bir üyeyi çıkarabilir
                if (canRemove && !isMe) {
                    // "Odadan çıkar"
                    OutlinedButton(onClick = onRemove) { Text(stringResource(R.string.shared_room_remove_member)) }
                }
                // Kendisi değilse dürtme
                if (!isMe) {
                    // Duruma göre
                    when (isFriend) {
                        // Bakılıyor
                        null -> CircularProgressIndicator(modifier = Modifier.padding(spacing.small))
                        // Arkadaş: dürt
                        true -> Button(onClick = onNudge) {
                            // El ikonu
                            Icon(painter = painterResource(R.drawable.ic_nudge), contentDescription = null)
                            // Boşluk
                            Box(modifier = Modifier.padding(start = spacing.small))
                            // "Dürt"
                            Text(stringResource(R.string.shared_room_nudge))
                        }
                        // Arkadaş değil: dürtülemez
                        false -> Text(
                            // "Sadece arkadaşlarını dürtebilirsin"
                            text = stringResource(R.string.shared_room_nudge_friends_only),
                            // Küçük yazı
                            style = MaterialTheme.typography.bodySmall,
                            // İkincil renk
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

// Davet paneli (kurucu): boş koltuk sayısı, davet edilebilecek arkadaşlar ve cevap bekleyen davetler
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun InviteSheet(
    // Odanın durumu
    state: SharedRoomUiState,
    // Bir arkadaşı davet et
    onInvite: (String) -> Unit,
    // Bir daveti geri al
    onRevoke: (String) -> Unit,
    // Kapat
    onDismiss: () -> Unit
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Boş koltuk
    val free = state.room?.freeSeats ?: 0
    // Panel tam açılır
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // Alttan açılan panel
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        // Kaydırılabilir liste
        LazyColumn(
            // Kenar boşlukları
            modifier = Modifier.fillMaxWidth().padding(start = spacing.large, end = spacing.large, bottom = spacing.large),
            // Aradaki boşluk
            verticalArrangement = Arrangement.spacedBy(spacing.small)
        ) {
            // Başlık ve boş koltuk
            item {
                // Alt alta
                Column(verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
                    // "Arkadaş davet et"
                    Text(text = stringResource(R.string.shared_room_invite), style = MaterialTheme.typography.titleLarge)
                    // "2 boş koltuk"
                    Text(text = stringResource(R.string.shared_room_free_seats, free), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            // Cevap bekleyen davetler
            if (state.pendingInvites.isNotEmpty()) {
                // Bölüm başlığı
                item { Text(text = stringResource(R.string.shared_room_pending_invites), style = MaterialTheme.typography.titleSmall) }
                // Her davetli
                items(state.pendingInvites, key = { "pending_" + it.uid }) { profile ->
                    // Satır: geri al
                    InvitePersonRow(profile = profile) {
                        // "Geri al"
                        TextButton(onClick = { onRevoke(profile.uid) }, enabled = !state.busy) { Text(stringResource(R.string.shared_room_revoke_invite)) }
                    }
                }
            }
            // Arkadaşlar bölümü başlığı
            item { Text(text = stringResource(R.string.shared_room_invite_friends), style = MaterialTheme.typography.titleSmall) }
            // Arkadaşlar
            val candidates = state.inviteCandidates
            // Duruma göre
            when {
                // Yükleniyor
                candidates == null -> item { Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
                // Davet edilecek kimse yok
                candidates.isEmpty() -> item {
                    // Açıklama
                    Text(text = stringResource(R.string.shared_room_no_candidates), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                // Arkadaşlar
                else -> items(candidates, key = { it.uid }) { profile ->
                    // Satır: davet et
                    InvitePersonRow(profile = profile) {
                        // "Davet et" (boş koltuk yoksa pasif)
                        FilledTonalButton(onClick = { onInvite(profile.uid) }, enabled = free > 0 && !state.busy) { Text(stringResource(R.string.shared_room_invite_action)) }
                    }
                }
            }
        }
    }
}

// Davet panelindeki kişi satırı: avatar, ad ve sağda bir buton
@Composable
private fun InvitePersonRow(
    // Kişinin profili
    profile: UserProfile,
    // Sağdaki buton
    action: @Composable () -> Unit
) {
    // Yan yana
    Row(
        // Tam genişlik
        modifier = Modifier.fillMaxWidth(),
        // Dikeyde ortala
        verticalAlignment = Alignment.CenterVertically,
        // Aradaki boşluk
        horizontalArrangement = Arrangement.spacedBy(YakamozTheme.spacing.medium)
    ) {
        // Avatar
        FriendAvatar(profile = profile, working = false, width = ROW_AVATAR_WIDTH)
        // Ad
        Text(text = profile.nick, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        // Buton
        action()
    }
}

// Ayrılma, silme ve üye çıkarma onay penceresi
@Composable
internal fun RoomConfirmDialog(
    // Hangi işlem
    dialog: RoomDialog,
    // Onayla
    onConfirm: () -> Unit,
    // Vazgeç
    onDismiss: () -> Unit
) {
    // Başlık
    val title = when (dialog) {
        // Ayrıl
        RoomDialog.Leave -> stringResource(R.string.shared_room_leave_title)
        // Sil
        RoomDialog.Delete -> stringResource(R.string.shared_room_delete_title)
        // Çıkar
        is RoomDialog.Remove -> stringResource(R.string.shared_room_remove_title, dialog.nick)
    }
    // Açıklama
    val text = when (dialog) {
        // Ayrıl
        RoomDialog.Leave -> stringResource(R.string.shared_room_leave_body)
        // Sil
        RoomDialog.Delete -> stringResource(R.string.shared_room_delete_body)
        // Çıkar
        is RoomDialog.Remove -> stringResource(R.string.shared_room_remove_body)
    }
    // Onay butonunun yazısı
    val confirm = when (dialog) {
        // Ayrıl
        RoomDialog.Leave -> stringResource(R.string.shared_room_leave)
        // Sil
        RoomDialog.Delete -> stringResource(R.string.shared_room_delete)
        // Çıkar
        is RoomDialog.Remove -> stringResource(R.string.shared_room_remove_member)
    }
    // Pencere
    AlertDialog(
        // Dışına dokununca kapan
        onDismissRequest = onDismiss,
        // Başlık
        title = { Text(title) },
        // Açıklama
        text = { Text(text) },
        // Onay (hata renginde, geri alınamaz işlem)
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm, color = MaterialTheme.colorScheme.error) } },
        // Vazgeç
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.shared_room_cancel)) } }
    )
}

// Ortak odanın yüksekliği
private val SHARED_ROOM_HEIGHT = 380.dp

// Profil kartındaki avatarın genişliği
private val SHEET_AVATAR_WIDTH = 88.dp

// Davet satırındaki avatarın genişliği
private val ROW_AVATAR_WIDTH = 36.dp
