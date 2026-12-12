package com.rabis.yakamoz.feature.container

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.ui.pressScale
import com.rabis.yakamoz.core.util.rememberCurrentTimeMillis
import com.rabis.yakamoz.feature.social.NudgeSheet
import com.rabis.yakamoz.feature.social.messageRes
import kotlinx.coroutines.launch

// Ortak oda ekranı: oda adı, kişi ve çalışan sayısı, izometrik ortak oda ve ortak panoya giriş kartı.
// Ortak odada kişisel görev listesi yoktur; odanın içeriği ortak panodadır.
@Composable
fun SharedRoomScreen(
    // Oturumdaki kullanıcının takma adı (dürtme notuna yazılır)
    myNick: String,
    // Geri dönüş
    onBack: () -> Unit,
    // Ortak panoyu aç
    onOpenBoard: (String) -> Unit,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier,
    // Odanın ViewModel'i
    viewModel: SharedRoomViewModel = hiltViewModel()
) {
    // Ekran durumu
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Alt mesajlar
    val snackbarHostState = remember { SnackbarHostState() }
    // Şu an (çalışıyor bilgisi 30 saniyede bir tazelenir, okuma harcamaz)
    val nowMillis = rememberCurrentTimeMillis()
    // Bağlam
    val context = LocalContext.current
    // "Odadan çıkarıldın"
    val removedMessage = stringResource(R.string.shared_room_closed_removed)
    // "Oda silindi"
    val deletedMessage = stringResource(R.string.shared_room_closed_deleted)
    // Tema boşlukları
    val spacing = YakamozTheme.spacing
    // Oda olayları
    LaunchedEffect(viewModel, snackbarHostState) {
        // Her olay
        viewModel.events.collect { event ->
            // Türe göre
            when (event) {
                // İşlem sonucu: başarısızsa mesaj
                is SharedRoomEvent.Result -> event.result.messageRes()?.let { res -> launch { snackbarHostState.showSnackbar(context.getString(res)) } }
                // Dürtme sonucu
                is SharedRoomEvent.Nudged -> launch { snackbarHostState.showSnackbar(context.getString(event.result.messageRes())) }
                // Oda kapandı
                is SharedRoomEvent.Closed -> {
                    // Sebebe göre mesaj (kendi isteğiyle ayrıldıysa yok)
                    val message = when (event.reason) {
                        // Çıkarıldı
                        CloseReason.REMOVED -> removedMessage
                        // Silindi veya okunamıyor
                        CloseReason.DELETED, CloseReason.UNAVAILABLE -> deletedMessage
                        // Kendisi
                        CloseReason.LEFT, CloseReason.DELETED_BY_ME -> null
                    }
                    // Ekran kapanacağı için kısa bildirim
                    if (message != null) Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    // Geri dön
                    onBack()
                }
            }
        }
    }
    // Ekran ve alt mesaj üst üste
    Box(modifier = modifier.fillMaxSize()) {
        // Kaydırılabilir sütun
        Column(
            // Tüm alan, kaydırma, kenar boşlukları
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = spacing.screenHorizontal, vertical = spacing.small),
            // Aralar
            verticalArrangement = Arrangement.spacedBy(spacing.medium)
        ) {
            // Başlık ve oda
            SharedRoomHeader(
                // Durum
                state = state,
                // Şu an
                nowMillis = nowMillis,
                // Geri
                onBack = onBack,
                // Avatara dokunma
                onMemberClick = viewModel::onMemberClick,
                // Duvardaki panoya dokunma
                onBoardClick = { state.room?.let { onOpenBoard(it.id) } },
                // Davet
                onInvite = viewModel::onInviteOpen,
                // Ayrıl
                onLeave = viewModel::onLeaveRequest,
                // Sil
                onDelete = viewModel::onDeleteRequest
            )
            // Pano kartı (oda geldiyse)
            state.room?.let { room -> BoardEntryCard(onClick = { onOpenBoard(room.id) }) }
        }
        // Alt mesaj
        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }
    // Üyenin profil kartı
    state.selectedMember?.let { memberUid -> state.members[memberUid] }?.let { member ->
        // Dürtme paneli açıksa onu, değilse kartı göster
        if (state.nudgeOpen) {
            // Dürtme paneli
            NudgeSheet(
                // Ad
                nick = member.nick,
                // Element
                element = member.element,
                // Avatar
                avatar = member.customization.avatar,
                // Gönder
                onSend = { message, onResult -> viewModel.onNudge(myNick, message, onResult) },
                // Kapat
                onDismiss = viewModel::onNudgeDismiss
            )
        } else {
            // Profil kartı
            MemberSheet(
                // Profil
                profile = member,
                // Kendisi mi
                isMe = member.uid == state.myUid,
                // Arkadaş mı
                isFriend = state.selectedIsFriend,
                // Kurucu üye çıkarabilir
                canRemove = state.isOwner,
                // Şu an
                nowMillis = nowMillis,
                // Dürt
                onNudge = viewModel::onNudgeOpen,
                // Çıkar
                onRemove = { viewModel.onRemoveRequest(member.uid, member.nick) },
                // Kapat
                onDismiss = viewModel::onMemberDismiss
            )
        }
    }
    // Davet paneli
    if (state.inviteOpen) InviteSheet(state = state, onInvite = viewModel::onInvite, onRevoke = viewModel::onRevokeInvite, onDismiss = viewModel::onInviteDismiss)
    // Onay penceresi
    state.dialog?.let { dialog -> RoomConfirmDialog(dialog = dialog, onConfirm = viewModel::onDialogConfirm, onDismiss = viewModel::onDialogDismiss) }
}

// Ortak panoya giriş kartı (tıklanabilir, basılınca hafifçe küçülür)
@Composable
private fun BoardEntryCard(onClick: () -> Unit) {
    // Tema boşlukları
    val spacing = YakamozTheme.spacing
    // Basılma durumu
    val interaction = remember { MutableInteractionSource() }
    // Opak kart
    Card(
        // Tam genişlik, basılma tepkisi, tıklama
        modifier = Modifier.fillMaxWidth().pressScale(interaction).clickable(interactionSource = interaction, indication = null, onClick = onClick),
        // Kart zemini
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        // Yan yana
        Row(modifier = Modifier.fillMaxWidth().padding(spacing.medium), verticalAlignment = Alignment.CenterVertically) {
            // İğne ikonu
            Icon(painter = painterResource(R.drawable.ic_push_pin), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            // Başlık ve açıklama
            Column(modifier = Modifier.weight(1f).padding(horizontal = spacing.medium)) {
                // "Ortak pano"
                Text(text = stringResource(R.string.board_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                // Açıklama
                Text(text = stringResource(R.string.board_entry_subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            // Ok
            Icon(painter = painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
