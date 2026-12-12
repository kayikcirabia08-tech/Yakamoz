package com.rabis.yakamoz.feature.container

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.widget.Toast
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import com.rabis.yakamoz.core.util.rememberCurrentTimeMillis
import com.rabis.yakamoz.feature.social.NudgeSheet
import com.rabis.yakamoz.feature.social.messageRes
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.ui.SceneTextScrim
import com.rabis.yakamoz.core.ui.celebration.CelebrationLayer
import com.rabis.yakamoz.core.ui.celebration.rememberCelebrationState
import com.rabis.yakamoz.domain.model.ContainerError
import com.rabis.yakamoz.core.room.IsometricRoom
import com.rabis.yakamoz.core.ui.SectionCard
import com.rabis.yakamoz.domain.model.AvatarMood
import com.rabis.yakamoz.domain.model.Customization
import com.rabis.yakamoz.domain.model.CustomizationSection
import com.rabis.yakamoz.domain.model.ContainerItem
import com.rabis.yakamoz.domain.model.Element
import com.rabis.yakamoz.domain.model.ItemType
import com.rabis.yakamoz.domain.model.TaskBoard
import kotlinx.coroutines.launch
import java.time.LocalDate

// Bir konteynerin ekranı. Üstte konteyner adı ve odanın büyük hali (kişisel konteynerde avatarın odası),
// altında "Yapacaklarım", "Yaptıklarım" ve "Notlar" kartları. Sahne ana iskeletin arkasında çizildiği için kesintisiz devam eder.
@Composable
fun ContainerScreen(
    // Kullanıcının elementi (kutlama efekti ve avatarın şekli buna göre seçilir)
    element: Element,
    // Kullanıcının avatar, masa ve oda seçimleri (odada çizilir)
    customization: Customization,
    // Odaya uzun basınca "Odamı düzenle" ekranını açar
    onEditRoom: (CustomizationSection) -> Unit,
    // Avatarın hali (odak sayacı çalışıyorsa çalışma veya dinlenme)
    avatarMood: AvatarMood,
    // Kullanıcının nick'i (ortak odada dürtmede gönderilir)
    myNick: String,
    // Geri butonuna basınca çağrılır
    onBack: () -> Unit,
    // "Arşiv" bağlantısına basınca çağrılır
    onOpenArchive: () -> Unit,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier,
    // Ekranın ViewModel'i (Hilt verir)
    viewModel: ContainerViewModel = hiltViewModel(),
    // Ortak odanın oda tarafı (kişisel konteynerde hiçbir şey dinlemez)
    roomViewModel: SharedRoomViewModel = hiltViewModel()
) {
    // Ekran durumunu dinle (ekran görünmüyorken dinleme durur)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Alt bilgi mesajlarının durumu
    val snackbarHostState = remember { SnackbarHostState() }
    // Ortak odanın durumu
    val roomState by roomViewModel.uiState.collectAsStateWithLifecycle()
    // Şu an (çalışıyor bilgisi 30 saniyede bir tazelenir, okuma harcamaz)
    val nowMillis = rememberCurrentTimeMillis()
    // Bildirim göstermek için bağlam
    val context = LocalContext.current
    // "Odadan çıkarıldın"
    val removedMessage = stringResource(R.string.shared_room_closed_removed)
    // "Oda silindi"
    val deletedMessage = stringResource(R.string.shared_room_closed_deleted)
    // Ortak oda olayları
    LaunchedEffect(roomViewModel, snackbarHostState) {
        // Her olay için
        roomViewModel.events.collect { event ->
            // Olayın türüne göre
            when (event) {
                // İşlem sonucu: başarısızsa mesaj
                is SharedRoomEvent.Result -> event.result.messageRes()?.let { res -> launch { snackbarHostState.showSnackbar(context.getString(res)) } }
                // Dürtme sonucu
                is SharedRoomEvent.Nudged -> launch { snackbarHostState.showSnackbar(context.getString(event.result.messageRes())) }
                // Oda kapandı: gerekiyorsa kısa bir bilgi ve geri dön
                is SharedRoomEvent.Closed -> {
                    // Sebebe göre mesaj (kendi isteğiyle ayrıldıysa mesaj yok)
                    val message = when (event.reason) {
                        // Çıkarıldı
                        CloseReason.REMOVED -> removedMessage
                        // Silindi veya okunamıyor
                        CloseReason.DELETED, CloseReason.UNAVAILABLE -> deletedMessage
                        // Kendisi
                        CloseReason.LEFT, CloseReason.DELETED_BY_ME -> null
                    }
                    // Ekran kapanacağı için kısa bir bildirim
                    if (message != null) Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    // Geri dön
                    onBack()
                }
            }
        }
    }
    // Ortak odada satırların paylaşım bilgisi
    val rowSharing: (ContainerItem) -> RowSharing? = if (state.isPersonal) {
        // Kişiselde yok
        { null }
    } else {
        // Her satır için
        { item ->
            // Paylaşım bilgisi
            RowSharing(
                // Benim mi
                mine = item.ownerId == state.myUid,
                // Görünürlük
                visibility = item.visibility,
                // Ekleyen
                owner = roomState.members[item.ownerId],
                // Görünürlüğü değiştir
                onToggleVisibility = { viewModel.onToggleVisibility(item) }
            )
        }
    }
    // Kutlama efektinin kumandası
    val celebration = rememberCelebrationState()
    // Ekranın sol üst köşesinin telefon ekranındaki konumu (kutlama katmanı buradan başlar)
    var screenTopLeft by remember { mutableStateOf(Offset.Zero) }
    // "Görev tamamlandı"
    val completedMessage = stringResource(R.string.container_task_completed)
    // "Geri al"
    val undoLabel = stringResource(R.string.container_undo)
    // İnternet hatası mesajı
    val networkErrorMessage = stringResource(R.string.container_write_error_network)
    // Genel hata mesajı
    val errorMessage = stringResource(R.string.container_write_error)
    // Ekran her öne geldiğinde zamanı yenile (gün değiştiyse gruplar güncellensin)
    LifecycleResumeEffect(viewModel) {
        // Zamanı yenile
        viewModel.onScreenResumed()
        // Duraklarken yapılacak bir şey yok
        onPauseOrDispose { }
    }
    // ViewModel'in tek seferlik olaylarını alt bilgi mesajı olarak göster
    LaunchedEffect(viewModel, snackbarHostState) {
        // Her olay için
        viewModel.events.collect { event ->
            // Ekranda eski bir mesaj varsa kapat (yeni tamamlama eski "Geri al"ı bekletmesin)
            snackbarHostState.currentSnackbarData?.dismiss()
            // Mesajı ayrı bir işte göster, böylece sonraki olaylar beklemez
            launch {
                // Olayın türüne göre
                when (event) {
                    // Görev tamamlandı: birkaç saniyelik "Geri al" seçeneği
                    is ContainerEvent.TaskCompleted -> {
                        // Mesajı göster ve sonucunu bekle
                        val result = snackbarHostState.showSnackbar(
                            // "Görev tamamlandı"
                            message = completedMessage,
                            // "Geri al"
                            actionLabel = undoLabel,
                            // Kısa süre (yaklaşık 4 saniye)
                            duration = SnackbarDuration.Short
                        )
                        // "Geri al"a basıldıysa tamamlamayı geri al
                        if (result == SnackbarResult.ActionPerformed) viewModel.onUndoComplete(event.itemId)
                    }
                    // Kaydedilemedi
                    is ContainerEvent.WriteFailed -> snackbarHostState.showSnackbar(
                        // İnternet hatasıysa ona özel mesaj
                        if (event.error == ContainerError.NETWORK) networkErrorMessage else errorMessage
                    )
                }
            }
        }
    }
    // İskelet ve kutlama katmanı üst üste
    Box(
        // Kutunun ayarları
        modifier = modifier
            // Tüm alanı kapla
            .fillMaxSize()
            // Konumunu kaydet (kutlamanın çıkış noktasını hesaplamak için)
            .onGloballyPositioned { coordinates -> screenTopLeft = coordinates.positionInRoot() }
    ) {
        // Ekran iskeleti: alt bilgi mesajları için
        Scaffold(
            // Zemin saydam, temanın sahnesi arkadan görünsün
            containerColor = Color.Transparent,
            // Zemin saydam olduğu için yazı rengi açıkça verilir
            contentColor = MaterialTheme.colorScheme.onBackground,
            // Sistem çubuklarının boşluğunu ana iskelet zaten bıraktı
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            // Alt bilgi mesajları
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            // Kaydırılabilir liste
            ContainerList(
                // Ortak odada üst kısım (kişiselde null)
                sharedHeader = if (state.isPersonal) null else {
                    {
                        // Ortak odanın başlığı ve odası
                        SharedRoomHeader(
                            // Oda durumu
                            state = roomState,
                            // Şu an
                            nowMillis = nowMillis,
                            // Geri
                            onBack = onBack,
                            // Avatar
                            onMemberClick = roomViewModel::onMemberClick,
                            // Davet
                            onInvite = roomViewModel::onInviteOpen,
                            // Ayrıl
                            onLeave = roomViewModel::onLeaveRequest,
                            // Sil
                            onDelete = roomViewModel::onDeleteRequest
                        )
                    }
                },
                // Satırların paylaşım bilgisi
                rowSharing = rowSharing,
                // Ekran durumu
                state = state,
                // İskeletin bıraktığı boşluk
                innerPadding = innerPadding,
                // Avatarın şekli
                element = element,
                // Seçimler
                customization = customization,
                // Uzun basma
                onEditRoom = onEditRoom,
                // Avatarın hali
                avatarMood = avatarMood,
                // Geri
                onBack = onBack,
                // Tekrar dene
                onRetry = viewModel::onRetry,
                // Onay kutusu: tamamlanınca kutlama da oynar
                onToggle = { item, done, origin ->
                    // Tamamlandıysa onay kutusunun üstünden kutlama (titreşim kutlamanın içinde)
                    if (done) celebration.play(origin = origin - screenTopLeft)
                    // Durumu kaydet
                    viewModel.onToggleDone(item.id, done)
                },
                // Görev ekle (boş durumdan, öneriyle veya boş)
                onAddTask = viewModel::onAddTask,
                // Not ekle
                onAddNote = viewModel::onAddNote,
                // Arşivi aç
                onOpenArchive = onOpenArchive,
                // Düzenle
                onEdit = viewModel::onEditItem,
                // Sil (onay penceresi açılır)
                onDelete = viewModel::onDeleteRequest
            )
        }
        // Kutlama efekti, her şeyin üstünde çizilir (dokunmaları engellemez)
        CelebrationLayer(state = celebration, element = element)
    }
    // Açık panel varsa göster
    state.editor?.let { editor ->
        // Görev veya not paneli
        ItemEditorSheet(
            // Panelin durumu
            state = editor,
            // Bugün (liste henüz gelmediyse telefonun bugünü)
            referenceDate = (state.content as? ContainerContent.Ready)?.board?.referenceDate ?: LocalDate.now(),
            // Yazı değişti
            onTextChanged = viewModel::onEditorTextChanged,
            // Kaydet
            onSubmit = viewModel::onEditorSubmit,
            // Kapat
            onDismiss = viewModel::onEditorDismiss,
            // Görünürlük
            onVisibilityChange = viewModel::onEditorVisibilityChanged
        )
    }
    // Üyenin profil kartı
    roomState.selectedMember?.let { memberUid -> roomState.members[memberUid] }?.let { member ->
        // Dürtme paneli açıksa onu, değilse kartı göster
        if (roomState.nudgeOpen) {
            // Dürtme paneli
            NudgeSheet(
                // Ad
                nick = member.nick,
                // Element
                element = member.element,
                // Avatar
                avatar = member.customization.avatar,
                // Gönder
                onSend = { message, onResult -> roomViewModel.onNudge(myNick, message, onResult) },
                // Kapat
                onDismiss = roomViewModel::onNudgeDismiss
            )
        } else {
            // Profil kartı
            MemberSheet(
                // Profil
                profile = member,
                // Kendisi mi
                isMe = member.uid == roomState.myUid,
                // Arkadaş mı
                isFriend = roomState.selectedIsFriend,
                // Kurucu üye çıkarabilir
                canRemove = roomState.isOwner,
                // Şu an
                nowMillis = nowMillis,
                // Dürt
                onNudge = roomViewModel::onNudgeOpen,
                // Çıkar
                onRemove = { roomViewModel.onRemoveRequest(member.uid, member.nick) },
                // Kapat
                onDismiss = roomViewModel::onMemberDismiss
            )
        }
    }
    // Davet paneli
    if (roomState.inviteOpen) InviteSheet(state = roomState, onInvite = roomViewModel::onInvite, onRevoke = roomViewModel::onRevokeInvite, onDismiss = roomViewModel::onInviteDismiss)
    // Onay penceresi
    roomState.dialog?.let { dialog -> RoomConfirmDialog(dialog = dialog, onConfirm = roomViewModel::onDialogConfirm, onDismiss = roomViewModel::onDialogDismiss) }
    // Silme onayı bekleyen öge varsa pencereyi göster
    state.pendingDelete?.let { item ->
        // Silme onay penceresi
        DeleteItemDialog(item = item, onConfirm = viewModel::onDeleteConfirmed, onDismiss = viewModel::onDeleteDismiss)
    }
}

// Ekranın kaydırılabilir listesi: oda alanı ve bölüm kartları
@Composable
private fun ContainerList(
    // Ortak odada üst kısım (kişiselde null)
    sharedHeader: (@Composable () -> Unit)?,
    // Satırların paylaşım bilgisi
    rowSharing: (ContainerItem) -> RowSharing?,
    // Ekran durumu
    state: ContainerUiState,
    // İskeletin bıraktığı boşluk
    innerPadding: PaddingValues,
    // Kullanıcının elementi
    element: Element,
    // Kullanıcının avatar, masa ve oda seçimleri
    customization: Customization,
    // Odaya uzun basınca düzenleyiciyi açar
    onEditRoom: (CustomizationSection) -> Unit,
    // Avatarın hali (odak sayacı çalışıyorsa çalışma veya dinlenme)
    avatarMood: AvatarMood,
    // Geri
    onBack: () -> Unit,
    // Tekrar dene
    onRetry: () -> Unit,
    // Onay kutusuna dokunulunca: öge, yeni durum ve onay kutusunun ekrandaki merkezi
    onToggle: (ContainerItem, Boolean, Offset) -> Unit,
    // Görev ekle (öneri metniyle)
    onAddTask: (String) -> Unit,
    // Not ekle
    onAddNote: () -> Unit,
    // Arşivi aç
    onOpenArchive: () -> Unit,
    // Düzenle
    onEdit: (ContainerItem) -> Unit,
    // Sil
    onDelete: (ContainerItem) -> Unit
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Satırlar paylaşım bilgisini buradan alır
    CompositionLocalProvider(LocalRowSharing provides rowSharing) {
    // Sadece ekranda görünen satırları çizen liste
    LazyColumn(
        // Tüm alanı kapla
        modifier = Modifier.fillMaxSize(),
        // Kenar boşlukları (tüm ekranlarla aynı yatay boşluk)
        contentPadding = PaddingValues(
            // Sol
            start = spacing.screenHorizontal,
            // Sağ
            end = spacing.screenHorizontal,
            // Üst
            top = spacing.small,
            // Alt
            bottom = innerPadding.calculateBottomPadding() + spacing.medium
        ),
        // Kartlar arasına standart boşluk
        verticalArrangement = Arrangement.spacedBy(spacing.medium)
    ) {
        // Oda alanı: geri butonu, konteyner adı ve izometrik oda
        item(key = KEY_ROOM) {
            // Ortak odada kendi başlığı
            if (sharedHeader != null) {
                // Ortak oda
                sharedHeader()
                // Bitti
                return@item
            }
            // Oda alanı
            RoomArea(
                // Kişisel konteyner mi
                isPersonal = state.isPersonal,
                // Element
                element = element,
                // Seçimler
                customization = customization,
                // Uzun basma
                onEditRoom = onEditRoom,
                // Avatarın hali
                avatarMood = avatarMood,
                // Geri
                onBack = onBack
            )
        }
        // Liste durumuna göre
        when (val content = state.content) {
            // Okunuyor: dönen gösterge
            ContainerContent.Loading -> item(key = KEY_LOADING) {
                // Göstergeyi ortala
                Box(modifier = Modifier.fillMaxWidth().padding(spacing.large), contentAlignment = Alignment.Center) {
                    // Dönen gösterge
                    CircularProgressIndicator()
                }
            }
            // Okunamadı: hata kartı
            is ContainerContent.Failed -> item(key = KEY_ERROR) {
                // Hata kartı
                ErrorCard(onRetry = onRetry)
            }
            // Hazır: bölümler
            is ContainerContent.Ready -> {
                // Pano
                val board = content.board
                // Hiç görev yoksa harekete geçiren boş durum, varsa "Yapacaklarım"
                if (board.showsEmptyState) {
                    // Boş durum kartı
                    item(key = KEY_EMPTY) {
                        // Kart
                        ContainerEmptyState(onAddTask = onAddTask, modifier = Modifier.animateItem())
                    }
                } else {
                    // "Yapacaklarım"
                    item(key = KEY_TODO) {
                        // Kart
                        TodoCard(
                            // Pano
                            board = board,
                            // Başlıktaki "Görev ekle"
                            onAddTask = { onAddTask("") },
                            // Onay kutusu
                            onToggle = onToggle,
                            // Düzenle
                            onEdit = onEdit,
                            // Sil
                            onDelete = onDelete,
                            // Kart eklenip çıkarken yumuşak geçiş
                            modifier = Modifier.animateItem()
                        )
                    }
                }
                // "Yaptıklarım" her zaman görünür, altındaki bağlantıyla arşive ulaşılır
                item(key = KEY_DONE) {
                    // Kart
                    DoneCard(
                        // Pano
                        board = board,
                        // Arşivi aç
                        onOpenArchive = onOpenArchive,
                        // Onay kutusu
                        onToggle = onToggle,
                        // Düzenle
                        onEdit = onEdit,
                        // Sil
                        onDelete = onDelete,
                        // Kart eklenip çıkarken yumuşak geçiş
                        modifier = Modifier.animateItem()
                    )
                }
                // "Notlar" (boşken de görünür, not eklemeye davet eder)
                item(key = KEY_NOTES) {
                    // Kart
                    NotesCard(notes = board.notes, onAddNote = onAddNote, onEdit = onEdit, onDelete = onDelete, modifier = Modifier.animateItem())
                }
            }
        }
    }
    }
}

// Oda alanı: geri butonu, koruyucu zemin üzerinde konteyner adı ve altında odanın büyük hali.
// Kişisel konteynerde kullanıcının pencere kenarındaki odası görünür. Ortak odaların başlığı ve çok koltuklu odası SharedRoomHeader içindedir.
@Composable
private fun RoomArea(
    // Kişisel konteyner mi
    isPersonal: Boolean,
    // Kullanıcının elementi
    element: Element,
    // Kullanıcının avatar, masa ve oda seçimleri
    customization: Customization,
    // Odaya uzun basınca düzenleyiciyi açar
    onEditRoom: (CustomizationSection) -> Unit,
    // Avatarın hali (odak sayacı çalışıyorsa çalışma veya dinlenme)
    avatarMood: AvatarMood,
    // Geri
    onBack: () -> Unit
) {
    // Ögeler alt alta
    Column(
        // Tam genişlik
        modifier = Modifier.fillMaxWidth(),
        // Ögeler arasına küçük boşluk
        verticalArrangement = Arrangement.spacedBy(YakamozTheme.spacing.small)
    ) {
        // Geri butonu (opak zeminli, sahne üstünde okunur)
        FilledTonalIconButton(onClick = onBack) {
            // Geri oku
            Icon(painter = painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.container_back))
        }
        // Ad ve açıklama sahnenin üstünde durduğu için koruyucu zemin üzerinde
        SceneTextScrim {
            // Ad ve açıklama alt alta
            Column(verticalArrangement = Arrangement.spacedBy(YakamozTheme.spacing.extraSmall)) {
                // Kişisel konteynerde her zaman dile göre "Kişisel Alanım" (Firestore'daki ad kullanılmaz).
                // Ortak konteynerlar Faz 3'te kendi adlarıyla gelecek.
                Text(
                    // Konteyner adı
                    text = if (isPersonal) stringResource(R.string.personal_container_name) else "",
                    // Büyük başlık stili
                    style = MaterialTheme.typography.headlineMedium,
                    // Zemin üzerindeki yazı rengi (koruyucu zemin üzerinde kontrast kontrol edildi)
                    color = MaterialTheme.colorScheme.onBackground
                )
                // Kişisel konteynerde "Sadece sana açık"
                if (isPersonal) {
                    // Açıklama
                    Text(
                        // Metin
                        text = stringResource(R.string.container_private_subtitle),
                        // Gövde yazı stili
                        style = MaterialTheme.typography.bodyMedium,
                        // İkincil yazı rengi (koruyucu zemin üzerinde kontrast kontrol edildi)
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        // Kişisel konteynerde odanın büyük hali
        if (isPersonal) {
            // İzometrik oda (avatara dokununca tepki verir, uzun basınca düzenleyici açılır)
            IsometricRoom(
                // Element
                element = element,
                // Avatar
                avatar = customization.avatar,
                // Masa
                desk = customization.desk,
                // Oda
                room = customization.room,
                // Vitrin (mantar panodaki çıkartmalar)
                showcase = customization.showcase,
                // Uzun basınca düzenleyici
                onEdit = onEditRoom,
                // Avatarın hali (sayaç çalışıyorsa çalışır veya dinlenir)
                mood = avatarMood,
                // Tam genişlik, sabit yükseklik
                modifier = Modifier
                    // Tam genişlik
                    .fillMaxWidth()
                    // Oda yüksekliği
                    .height(ROOM_HEIGHT)
            )
        }
    }
}

// "Yapacaklarım" kartı: Bugün (gecikmişler en üstte), Yaklaşan ve Tarihsiz grupları
@Composable
private fun TodoCard(
    // Pano
    board: TaskBoard,
    // Başlıktaki "Görev ekle"ye basılınca
    onAddTask: () -> Unit,
    // Onay kutusu
    onToggle: (ContainerItem, Boolean, Offset) -> Unit,
    // Düzenle
    onEdit: (ContainerItem) -> Unit,
    // Sil
    onDelete: (ContainerItem) -> Unit,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Bölüm kartı, başlıkta "Görev ekle" butonuyla
    SectionCard(
        // "Yapacaklarım"
        title = stringResource(R.string.container_todo_title),
        // Görünüm ayarları
        modifier = modifier,
        // Başlığın sağındaki buton
        action = { AddButton(textRes = R.string.container_add_task, onClick = onAddTask) }
    ) {
        // Hiç yapılacak kalmadıysa tebrik
        if (board.hasNoOpenTasks) {
            // "Bugünlük hepsi tamam"
            Text(
                // Metin
                text = stringResource(R.string.container_all_done),
                // Gövde yazı stili
                style = MaterialTheme.typography.bodyMedium,
                // İkincil yazı rengi (kart zemini üzerinde kontrast kontrol edildi)
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        // Bugün: önce gecikmişler, sonra bugünküler
        TaskGroup(R.string.container_group_today, board.overdue + board.today, board.referenceDate, onToggle, onEdit, onDelete)
        // Yaklaşan
        TaskGroup(R.string.container_group_upcoming, board.upcoming, board.referenceDate, onToggle, onEdit, onDelete)
        // Tarihsiz
        TaskGroup(R.string.container_group_undated, board.undated, board.referenceDate, onToggle, onEdit, onDelete)
    }
}

// "Yaptıklarım" kartı: son 7 günde tamamlanan görevler
@Composable
private fun DoneCard(
    // Pano
    board: TaskBoard,
    // "Arşiv"e basılınca
    onOpenArchive: () -> Unit,
    // Onay kutusu (işareti kaldırınca görev yapılacaklara döner)
    onToggle: (ContainerItem, Boolean, Offset) -> Unit,
    // Düzenle
    onEdit: (ContainerItem) -> Unit,
    // Sil
    onDelete: (ContainerItem) -> Unit,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Bölüm kartı, "Son 7 gün" alt başlığıyla
    SectionCard(
        // "Yaptıklarım"
        title = stringResource(R.string.container_done_title),
        // "Son 7 gün"
        subtitle = stringResource(R.string.container_done_subtitle),
        // Görünüm ayarları
        modifier = modifier
    ) {
        // Son 7 günde yapılan yoksa kısa bilgi
        if (board.doneRecently.isEmpty()) {
            // "Son 7 günde tamamlanan görev yok."
            Text(
                // Metin
                text = stringResource(R.string.container_done_empty),
                // Gövde yazı stili
                style = MaterialTheme.typography.bodyMedium,
                // İkincil yazı rengi (kart zemini üzerinde kontrast kontrol edildi)
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        // Her görev için bir satır
        board.doneRecently.forEach { item ->
            // Kimliğe bağla, satırın durumu doğru görevde kalsın
            key(item.id) {
                // Görev satırı
                TaskRow(
                    // Görev
                    item = item,
                    // Bugün
                    referenceDate = board.referenceDate,
                    // Onay kutusu
                    onToggle = { done, origin -> onToggle(item, done, origin) },
                    // Düzenle
                    onEdit = { onEdit(item) },
                    // Sil
                    onDelete = { onDelete(item) },
                    // Ortak odada paylaşım bilgisi
                    sharing = LocalRowSharing.current(item)
                )
            }
        }
        // Daha eski görevler için "Arşiv" bağlantısı, sağa yaslı
        TextButton(onClick = onOpenArchive, modifier = Modifier.align(Alignment.End)) {
            // "Arşiv"
            Text(stringResource(R.string.container_archive_link))
        }
    }
}

// "Notlar" kartı: başlıkta "Not ekle" butonu, boşken kısa bir davet
@Composable
private fun NotesCard(
    // Notlar
    notes: List<ContainerItem>,
    // Not ekle
    onAddNote: () -> Unit,
    // Düzenle
    onEdit: (ContainerItem) -> Unit,
    // Sil
    onDelete: (ContainerItem) -> Unit,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Bölüm kartı, başlıkta "Not ekle" butonuyla
    SectionCard(
        // "Notlar"
        title = stringResource(R.string.container_notes_title),
        // Görünüm ayarları
        modifier = modifier,
        // Başlığın sağındaki buton
        action = { AddButton(textRes = R.string.container_add_note, onClick = onAddNote) }
    ) {
        // Not yoksa davet
        if (notes.isEmpty()) {
            // Kısa davet metni
            Text(
                // Metin
                text = stringResource(R.string.container_notes_empty),
                // Gövde yazı stili
                style = MaterialTheme.typography.bodyMedium,
                // İkincil yazı rengi (kart zemini üzerinde kontrast kontrol edildi)
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        // Her not için bir satır
        notes.forEach { note ->
            // Kimliğe bağla
            key(note.id) {
                // Not satırı
                NoteRow(item = note, onEdit = { onEdit(note) }, onDelete = { onDelete(note) }, sharing = LocalRowSharing.current(note))
            }
        }
    }
}

// Bir görev grubu ("Bugün", "Yaklaşan" gibi). Grup boşsa hiç çizilmez.
@Composable
private fun TaskGroup(
    // Grubun adı
    labelRes: Int,
    // Gruptaki görevler
    items: List<ContainerItem>,
    // Bugün
    referenceDate: LocalDate,
    // Onay kutusu
    onToggle: (ContainerItem, Boolean, Offset) -> Unit,
    // Düzenle
    onEdit: (ContainerItem) -> Unit,
    // Sil
    onDelete: (ContainerItem) -> Unit
) {
    // Boş grubu gösterme
    if (items.isEmpty()) return
    // Grup adı ve satırlar alt alta
    Column {
        // Grup adı, ana renkte
        Text(
            // Ad
            text = stringResource(labelRes),
            // Küçük etiket stili
            style = MaterialTheme.typography.labelLarge,
            // Ana renk (kart zemini üzerinde kontrast kontrol edildi)
            color = MaterialTheme.colorScheme.primary,
            // Altında küçük boşluk
            modifier = Modifier.padding(bottom = YakamozTheme.spacing.extraSmall)
        )
        // Her görev için bir satır
        items.forEach { item ->
            // Kimliğe bağla
            key(item.id) {
                // Görev satırı
                TaskRow(
                    // Görev
                    item = item,
                    // Bugün
                    referenceDate = referenceDate,
                    // Onay kutusu
                    onToggle = { done, origin -> onToggle(item, done, origin) },
                    // Düzenle
                    onEdit = { onEdit(item) },
                    // Sil
                    onDelete = { onDelete(item) },
                    // Ortak odada paylaşım bilgisi
                    sharing = LocalRowSharing.current(item)
                )
            }
        }
    }
}

// Kart başlıklarındaki artı ikonlu küçük buton ("Görev ekle", "Not ekle")
@Composable
private fun AddButton(
    // Butonun yazısı
    textRes: Int,
    // Basılınca çağrılır
    onClick: () -> Unit
) {
    // Yazı butonu
    TextButton(onClick = onClick) {
        // Artı ikonu
        Icon(
            // İkon dosyası
            painter = painterResource(R.drawable.ic_add),
            // Yazı zaten okunuyor
            contentDescription = null,
            // İkon ile yazı arasına Material'ın standart boşluğu
            modifier = Modifier.padding(end = ButtonDefaults.IconSpacing)
        )
        // Yazı
        Text(stringResource(textRes))
    }
}

// Görevler okunamadığında gösterilen kart
@Composable
private fun ErrorCard(
    // Tekrar dene
    onRetry: () -> Unit
) {
    // Bölüm kartı çerçevesi
    SectionCard(title = stringResource(R.string.container_todo_title)) {
        // Hata metni
        Text(
            // "Görevlerin yüklenemedi..."
            text = stringResource(R.string.container_load_error),
            // Gövde yazı stili
            style = MaterialTheme.typography.bodyMedium,
            // İkincil yazı rengi
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        // "Tekrar dene"
        TextButton(onClick = onRetry) {
            // Yazı
            Text(stringResource(R.string.container_retry))
        }
    }
}

// Silme onay penceresi
@Composable
internal fun DeleteItemDialog(
    // Silinecek öge
    item: ContainerItem,
    // "Sil"e basılınca
    onConfirm: () -> Unit,
    // "Vazgeç"e basılınca veya pencere kapatılınca
    onDismiss: () -> Unit
) {
    // Onay penceresi
    AlertDialog(
        // Dışına dokununca kapan
        onDismissRequest = onDismiss,
        // Başlık: "Görev silinsin mi?" veya "Not silinsin mi?"
        title = {
            // Başlık metni
            Text(stringResource(if (item.type == ItemType.TASK) R.string.delete_task_title else R.string.delete_note_title))
        },
        // Açıklama: ""..." kalıcı olarak silinecek."
        text = { Text(stringResource(R.string.delete_item_body, item.title)) },
        // "Sil" (hata renginde)
        confirmButton = {
            // Silme butonu
            TextButton(
                // Basınca sil
                onClick = onConfirm,
                // Yazı hata renginde (pencere zemini üzerinde kontrast kontrol edildi)
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                // "Sil"
                Text(stringResource(R.string.delete_confirm))
            }
        },
        // "Vazgeç"
        dismissButton = {
            // Vazgeç butonu
            TextButton(onClick = onDismiss) {
                // "Vazgeç"
                Text(stringResource(R.string.delete_cancel))
            }
        }
    )
}

// Boş durum kartı mı gösterilmeli: yapılacak da yapılan da görev yoksa
private val TaskBoard.showsEmptyState: Boolean
    // Hiç açık görev yok ve son 7 günde yapılan da yok
    get() = hasNoOpenTasks && doneRecently.isEmpty()

// Liste ögelerinin anahtarları (liste değişince kartlar doğru yerde kalsın)
private const val KEY_ROOM = "room"

// Okunuyor göstergesinin anahtarı
private const val KEY_LOADING = "loading"

// Hata kartının anahtarı
private const val KEY_ERROR = "error"

// Boş durum kartının anahtarı
private const val KEY_EMPTY = "empty"

// "Yapacaklarım" kartının anahtarı
private const val KEY_TODO = "todo"

// "Yaptıklarım" kartının anahtarı
private const val KEY_DONE = "done"

// "Notlar" kartının anahtarı
private const val KEY_NOTES = "notes"

// Oda sahnesine ayrılan alanın yüksekliği
private val ROOM_HEIGHT = 300.dp

// Ortak odada her satırın paylaşım bilgisini veren fonksiyon (kişisel konteynerde hep null).
// Kartlardan satırlara tek tek parametre taşımamak için liste boyunca paylaşılır.
internal val LocalRowSharing = staticCompositionLocalOf<(ContainerItem) -> RowSharing?> { { null } }
