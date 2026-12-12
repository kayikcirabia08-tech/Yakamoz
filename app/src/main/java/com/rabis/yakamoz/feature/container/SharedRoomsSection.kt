package com.rabis.yakamoz.feature.container

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.room.SharedIsometricRoom
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.ui.SceneTextScrim
import com.rabis.yakamoz.core.ui.pressScale
import com.rabis.yakamoz.core.util.rememberCurrentTimeMillis
import com.rabis.yakamoz.domain.model.SharedRoom
import com.rabis.yakamoz.feature.social.FriendAvatar

// Kişisel Alanım'ın altındaki ortak odalar bölümü: başlık ve "Oda kur" butonu, bekleyen davetler,
// odaların kartları (küçük önizleme, ad, kişi sayısı ve o an kaç kişinin çalıştığı) ve hiç oda yoksa davet eden bir kart.
@Composable
fun SharedRoomsSection(
    // Bölümün durumu
    state: SharedRoomsUiState,
    // "Oda kur"
    onCreateRoom: () -> Unit,
    // Bir odaya dokununca
    onOpenRoom: (String) -> Unit,
    // Daveti kabul et
    onAcceptInvite: (String) -> Unit,
    // Daveti reddet
    onDeclineInvite: (String) -> Unit,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Şu an (çalışıyor bilgisi 30 saniyede bir tazelenir, okuma harcamaz)
    val now = rememberCurrentTimeMillis()
    // Ögeler alt alta
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.medium)) {
        // Başlık satırı
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // Başlık sahnenin üstünde durduğu için koruyucu zeminde
            SceneTextScrim(modifier = Modifier.weight(1f)) {
                // "Ortak odalar"
                Text(text = stringResource(R.string.shared_rooms_title), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
            }
            // "Oda kur" (opak zeminli buton)
            FilledTonalButton(onClick = onCreateRoom) {
                // Artı ikonu
                Icon(painter = painterResource(R.drawable.ic_add), contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                // Boşluk
                Box(modifier = Modifier.size(ButtonDefaults.IconSpacing))
                // Yazı
                Text(text = stringResource(R.string.shared_rooms_create))
            }
        }
        // Bekleyen davetler
        state.invites.forEach { room ->
            // Davet kartı
            InviteCard(
                // Oda
                room = room,
                // Davet edenin profili
                state = state,
                // Kabul
                onAccept = { onAcceptInvite(room.id) },
                // Reddet
                onDecline = { onDeclineInvite(room.id) }
            )
        }
        // Liste durumuna göre
        when {
            // Okunuyor
            state.loading -> Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                // Dönen gösterge
                CircularProgressIndicator()
            }
            // Okunamadı (opak kartta)
            state.failed -> Card(
                // Tam genişlik
                modifier = Modifier.fillMaxWidth(),
                // Kart şekli
                shape = MaterialTheme.shapes.large,
                // Kart zemini
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                // "Odalar yüklenemedi"
                Text(text = stringResource(R.string.shared_rooms_failed), modifier = Modifier.padding(spacing.large), style = MaterialTheme.typography.bodyMedium)
            }
            // Hiç oda yoksa davet eden kart
            state.rooms.isEmpty() -> NoRoomsCard(onCreateRoom = onCreateRoom)
            // Odalar
            else -> state.rooms.forEach { room ->
                // Oda kartı
                SharedRoomCard(room = room, state = state, nowMillis = now, onClick = { onOpenRoom(room.id) })
            }
        }
    }
}

// Davet kartı: davet edenin avatarı, "Ece seni davet etti", oda adı, kişi sayısı, Katıl ve Reddet
@Composable
private fun InviteCard(
    // Oda
    room: SharedRoom,
    // Profiller için bölüm durumu
    state: SharedRoomsUiState,
    // Katıl
    onAccept: () -> Unit,
    // Reddet
    onDecline: () -> Unit
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Davet eden
    val owner = state.profiles[room.ownerId]
    // İşlem sürüyor mu
    val busy = room.id in state.busyRoomIds
    // Opak kart (vurgu tonunda)
    Card(
        // Tam genişlik
        modifier = Modifier.fillMaxWidth(),
        // Kart şekli
        shape = MaterialTheme.shapes.large,
        // İkincil rengin kutu tonu
        colors = CardDefaults.cardColors(
            // Zemin
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            // Yazı
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    ) {
        // İçerik
        Column(modifier = Modifier.padding(spacing.large), verticalArrangement = Arrangement.spacedBy(spacing.medium)) {
            // Avatar ve yazılar yan yana
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.medium)) {
                // Davet edenin avatarı (profil gelmediyse boşluk)
                if (owner != null) FriendAvatar(profile = owner, working = false, width = INVITE_AVATAR_WIDTH)
                // Yazılar
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
                    // "Ece seni bir odaya davet etti"
                    Text(
                        // Metin
                        text = stringResource(R.string.shared_invite_from, owner?.nick ?: stringResource(R.string.shared_invite_someone)),
                        // Küçük yazı
                        style = MaterialTheme.typography.bodyMedium
                    )
                    // Oda adı
                    Text(text = room.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    // "2/4 kişi"
                    Text(text = stringResource(R.string.shared_room_members, room.memberIds.size, room.capacity), style = MaterialTheme.typography.labelMedium)
                }
            }
            // Butonlar sağda
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.small, Alignment.End)) {
                // Reddet
                OutlinedButton(onClick = onDecline, enabled = !busy) { Text(stringResource(R.string.shared_invite_decline)) }
                // Katıl
                Button(onClick = onAccept, enabled = !busy) { Text(stringResource(R.string.shared_invite_accept)) }
            }
        }
    }
}

// Ortak oda kartı: odanın küçük önizlemesi, adı, kişi sayısı ve o an kaç kişinin çalıştığı
@Composable
private fun SharedRoomCard(
    // Oda
    room: SharedRoom,
    // Profiller için bölüm durumu
    state: SharedRoomsUiState,
    // Şu an
    nowMillis: Long,
    // Dokununca
    onClick: () -> Unit
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Basılma bilgisi (kart ve önizleme aynı kaynağı paylaşır)
    val interactionSource = remember { MutableInteractionSource() }
    // Çalışan sayısı
    val working = room.workingCount(state.profiles, nowMillis)
    // Ekran okuyucu eylem adı
    val actionLabel = stringResource(R.string.shared_room_card_action)
    // Tıklanabilir opak kart
    Card(
        // Dokununca
        onClick = onClick,
        // Ayarlar
        modifier = Modifier
            // Tam genişlik
            .fillMaxWidth()
            // Basılınca hafifçe küçül
            .pressScale(interactionSource)
            // Ekran okuyucuya eylemin adı
            .semantics { onClick(label = actionLabel, action = null) },
        // Kart şekli
        shape = MaterialTheme.shapes.large,
        // Kart zemini
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        // Basılma kaynağı
        interactionSource = interactionSource
    ) {
        // Önizleme ve bilgiler yan yana
        Row(
            // İç boşluk
            modifier = Modifier.padding(spacing.medium),
            // Dikeyde ortala
            verticalAlignment = Alignment.CenterVertically,
            // Aradaki boşluk
            horizontalArrangement = Arrangement.spacedBy(spacing.medium)
        ) {
            // Odanın küçük önizlemesi (dokunuş kartın işini yapar)
            SharedIsometricRoom(
                // Duvar
                wall = room.wall,
                // Koltuklar
                capacity = room.capacity,
                // Üyeler
                seats = room.seats(state.profiles, nowMillis),
                // Önizleme boyutu
                modifier = Modifier.size(width = PREVIEW_WIDTH, height = PREVIEW_HEIGHT),
                // Odanın tamamı kartın butonu
                onClick = onClick,
                // Basılma kaynağı
                interactionSource = interactionSource
            )
            // Bilgiler
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
                // Oda adı
                Text(text = room.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                // "3/4 kişi"
                Text(
                    // Metin
                    text = stringResource(R.string.shared_room_members, room.memberIds.size, room.capacity),
                    // Küçük yazı
                    style = MaterialTheme.typography.bodyMedium,
                    // İkincil renk (kart üzerinde kontrast kontrol edildi)
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // Çalışan sayısı kapsülü
                WorkingPill(working = working)
            }
        }
    }
}

// "2 kişi çalışıyor" veya "Şu an kimse çalışmıyor" kapsülü
@Composable
internal fun WorkingPill(
    // Çalışan sayısı
    working: Int
) {
    // Çalışan varsa ana renkli, yoksa sade kapsül
    Surface(
        // Zemin
        color = if (working > 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest,
        // Yazı rengi
        contentColor = if (working > 0) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        // Kapsül şekli
        shape = MaterialTheme.shapes.small
    ) {
        // Metin
        Text(
            // Çalışan sayısına göre
            text = if (working > 0) pluralStringResource(R.plurals.shared_room_working, working, working) else stringResource(R.string.shared_room_nobody_working),
            // İç boşluk
            modifier = Modifier.padding(horizontal = YakamozTheme.spacing.small, vertical = YakamozTheme.spacing.extraSmall),
            // Küçük etiket
            style = MaterialTheme.typography.labelMedium
        )
    }
}

// Hiç ortak oda yokken gösterilen kart
@Composable
private fun NoRoomsCard(
    // "Oda kur"
    onCreateRoom: () -> Unit
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Opak kart
    Card(
        // Tam genişlik
        modifier = Modifier.fillMaxWidth(),
        // Kart şekli
        shape = MaterialTheme.shapes.large,
        // Kart zemini
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        // İçerik
        Column(modifier = Modifier.padding(spacing.large), verticalArrangement = Arrangement.spacedBy(spacing.small)) {
            // Boş odanın önizlemesi
            SharedIsometricRoom(
                // Temanın duvarı
                wall = com.rabis.yakamoz.domain.model.RoomWall.THEME,
                // Dört koltuk
                capacity = EMPTY_PREVIEW_SEATS,
                // Kimse yok
                seats = emptyList(),
                // Önizleme yüksekliği
                modifier = Modifier.fillMaxWidth().height(EMPTY_PREVIEW_HEIGHT)
            )
            // Başlık
            Text(text = stringResource(R.string.shared_rooms_empty_title), style = MaterialTheme.typography.titleMedium)
            // Açıklama
            Text(text = stringResource(R.string.shared_rooms_empty_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            // Buton
            Button(onClick = onCreateRoom, modifier = Modifier.align(Alignment.End)) { Text(stringResource(R.string.shared_rooms_create)) }
        }
    }
}

// Davet kartındaki avatarın genişliği
private val INVITE_AVATAR_WIDTH = 44.dp

// Oda kartındaki önizlemenin genişliği
private val PREVIEW_WIDTH = 132.dp

// Oda kartındaki önizlemenin yüksekliği
private val PREVIEW_HEIGHT = 104.dp

// Boş durum önizlemesinin yüksekliği
private val EMPTY_PREVIEW_HEIGHT = 140.dp

// Boş durum önizlemesindeki koltuk sayısı
private const val EMPTY_PREVIEW_SEATS = 4
