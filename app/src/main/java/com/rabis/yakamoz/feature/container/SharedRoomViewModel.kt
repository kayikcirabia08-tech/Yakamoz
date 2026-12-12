package com.rabis.yakamoz.feature.container

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.rabis.yakamoz.core.navigation.ContainerRoute
import com.rabis.yakamoz.domain.model.ContainerIds
import com.rabis.yakamoz.domain.model.FriendshipStatus
import com.rabis.yakamoz.domain.model.NudgeMessage
import com.rabis.yakamoz.domain.model.NudgeResult
import com.rabis.yakamoz.domain.model.RoomActionResult
import com.rabis.yakamoz.domain.model.SharedRoom
import com.rabis.yakamoz.domain.model.UserProfile
import com.rabis.yakamoz.domain.repository.AuthRepository
import com.rabis.yakamoz.domain.repository.FriendRepository
import com.rabis.yakamoz.domain.repository.NudgeRepository
import com.rabis.yakamoz.domain.repository.SharedRoomRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// Ortak oda ekranında onay isteyen işlemler
sealed interface RoomDialog {
    // Odadan ayrıl
    data object Leave : RoomDialog

    // Odayı sil (kurucu)
    data object Delete : RoomDialog

    // Bir üyeyi çıkar (kurucu)
    data class Remove(val uid: String, val nick: String) : RoomDialog
}

// Ortak oda ekranının oda tarafının durumu (ögeler ContainerViewModel'dedir)
data class SharedRoomUiState(
    // Oturumdaki kullanıcı
    val myUid: String? = null,
    // Oda (gelmediyse veya yoksa null)
    val room: SharedRoom? = null,
    // Üyelerin profilleri
    val members: Map<String, UserProfile> = emptyMap(),
    // Profil kartı açık olan üye
    val selectedMember: String? = null,
    // Seçili üye arkadaş mı (null: henüz bakılmadı)
    val selectedIsFriend: Boolean? = null,
    // Dürtme paneli açık mı
    val nudgeOpen: Boolean = false,
    // Onay penceresi
    val dialog: RoomDialog? = null,
    // Davet paneli açık mı
    val inviteOpen: Boolean = false,
    // Davet edilebilecek arkadaşlar (panel açıkken; null: yükleniyor)
    val inviteCandidates: List<UserProfile>? = null,
    // Davet edilip henüz cevap vermemiş kişilerin profilleri (panelde geri alınabilir)
    val pendingInvites: List<UserProfile> = emptyList(),
    // Bir işlem sürüyor
    val busy: Boolean = false
) {
    // Kullanıcı bu odanın kurucusu mu
    val isOwner: Boolean
        get() = room != null && myUid != null && room.isOwner(myUid)
}

// Ortak oda ekranının tek seferlik olayları
sealed interface SharedRoomEvent {
    // Bir işlemin sonucu (başarılıysa mesaj yok)
    data class Result(val result: RoomActionResult) : SharedRoomEvent

    // Dürtmenin sonucu
    data class Nudged(val result: NudgeResult) : SharedRoomEvent

    // Oda kapandı: kullanıcı ayrıldı, odayı sildi, çıkarıldı veya oda silindi (ekran geri döner)
    data class Closed(val reason: CloseReason) : SharedRoomEvent
}

// Oda ekranının kapanma sebebi
enum class CloseReason {
    // Kendisi ayrıldı
    LEFT,

    // Kendisi sildi
    DELETED_BY_ME,

    // Kurucu sildi
    DELETED,

    // Kurucu çıkardı
    REMOVED,

    // Oda okunamıyor (tamamen silinmiş veya kullanıcı çıkarıldığı için okuma izni kalmamış)
    UNAVAILABLE
}

// Ortak oda ekranının oda tarafı: oda dokümanını ve üyelerin profillerini ekran açıkken canlı dinler
// (oda 1 okuma, üyeler üye sayısı kadar, sonra her değişiklikte 1). Kurucu davet eder, üye çıkarır ve odayı siler;
// diğer üyeler ayrılabilir. Bir avatara dokununca üyenin profil kartı açılır, arkadaşsa oradan dürtülebilir.
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SharedRoomViewModel @Inject constructor(
    // Rota bilgisi
    savedStateHandle: SavedStateHandle,
    // Oturumdaki kullanıcı
    private val authRepository: AuthRepository,
    // Ortak odalar
    private val sharedRoomRepository: SharedRoomRepository,
    // Profiller ve arkadaşlar
    private val friendRepository: FriendRepository,
    // Dürtme
    private val nudgeRepository: NudgeRepository
) : ViewModel() {

    // Odanın kimliği
    private val roomId: String = savedStateHandle.toRoute<ContainerRoute>().containerId

    // Kişisel konteyner mi (öyleyse bu ViewModel hiçbir şey dinlemez)
    private val isPersonal: Boolean = ContainerIds.isPersonal(roomId)

    // Ekrandaki seçimler
    private val local = MutableStateFlow(SharedRoomUiState())

    // Kapanma olayı bir kez gönderilsin
    private var closed = false

    // Kullanıcı kendisi ayrılıyor veya siliyor (oda listesinden düşünce "çıkarıldın" denmesin)
    private var leavingByChoice = false

    // Tek seferlik olaylar
    private val eventChannel = Channel<SharedRoomEvent>(Channel.BUFFERED)

    // Ekranın dinlediği olaylar
    val events: Flow<SharedRoomEvent> = eventChannel.receiveAsFlow()

    // Oturumdaki kullanıcının kimliği
    private val uid = authRepository.currentUser.filterNotNull().map { it.uid }.distinctUntilChanged()

    // Oda dokümanı (kişisel konteynerde dinlenmez)
    private val room: Flow<SharedRoom?> =
        // Kişisel konteynerde oda yoktur ve "oda kapandı" kontrolü hiç yapılmaz
        if (isPersonal) flowOf(null)
        // Ortak odada odanın kapanıp kapanmadığına bak
        else sharedRoomRepository.observeRoom(roomId).onEach { current -> checkClosed(current) }

    // Üyelerin ve bekleyen davetlilerin profilleri
    private val profiles: Flow<Map<String, UserProfile>> = room
        // Üyeler ve davetliler, sıralı (aynı liste gelince sorgu yeniden kurulmasın)
        .map { current -> current?.let { (it.memberIds + it.invitedIds).distinct().sorted() }.orEmpty() }
        // Liste değişmedikçe aynı sorgu
        .distinctUntilChanged()
        // Profilleri dinle
        .flatMapLatest { uids -> if (uids.isEmpty()) flowOf(emptyMap()) else friendRepository.observeProfiles(uids) }
        // Gelene kadar boş
        .onStart { emit(emptyMap()) }

    // Davet panelindeki arkadaşlar: sadece panel açıkken dinlenir
    private val candidates: Flow<List<UserProfile>?> = combine(local.map { it.inviteOpen }.distinctUntilChanged(), uid) { open, id -> open to id }
        // Panel açıksa arkadaşlar
        .flatMapLatest { (open, id) ->
            // Kapalıysa hiç okuma yok
            if (!open) return@flatMapLatest flowOf(null)
            // Kabul edilmiş arkadaşların kimlikleri
            friendRepository.observeFriendships(id)
                // Kabul edilmişler
                .map { list -> list.filter { it.status == FriendshipStatus.ACCEPTED }.map { it.otherUid }.sorted() }
                // Aynı liste
                .distinctUntilChanged()
                // Profiller
                .flatMapLatest { uids -> if (uids.isEmpty()) flowOf(emptyMap()) else friendRepository.observeProfiles(uids) }
                // Ada göre sıralı liste
                .map<Map<String, UserProfile>, List<UserProfile>?> { it.values.sortedBy { profile -> profile.nick.lowercase() } }
                // Gelene kadar yükleniyor
                .onStart { emit(null) }
        }

    // Ekranın durumu
    val uiState: StateFlow<SharedRoomUiState> = combine(local, uid, room, profiles, candidates) { state, id, current, people, friends ->
        // Durumu birleştir
        state.copy(
            // Kullanıcı
            myUid = id,
            // Oda
            room = current,
            // Üyelerin profilleri
            members = people.filterKeys { key -> current?.memberIds?.contains(key) == true },
            // Davet edilebilecekler: üye ve davetli olmayan arkadaşlar
            inviteCandidates = friends?.filter { friend -> current != null && friend.uid !in current.memberIds && friend.uid !in current.invitedIds },
            // Bekleyen davetliler
            pendingInvites = current?.invitedIds?.mapNotNull { people[it] }.orEmpty()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), SharedRoomUiState())

    // Bir avatara dokunuldu: profil kartını aç ve arkadaş mı diye bak (kendisi değilse 1 okuma)
    fun onMemberClick(memberUid: String) {
        // Kartı aç
        local.update { it.copy(selectedMember = memberUid, selectedIsFriend = null) }
        // Arka planda arkadaşlığa bak
        viewModelScope.launch {
            // Kullanıcı
            val id = uid.first()
            // Kendisiyse dürtme yok
            val friend = memberUid != id && friendRepository.isFriend(id, memberUid)
            // Kart hâlâ bu üyedeyse sonucu yaz
            local.update { state -> if (state.selectedMember == memberUid) state.copy(selectedIsFriend = friend) else state }
        }
    }

    // Profil kartı kapandı
    fun onMemberDismiss() = local.update { it.copy(selectedMember = null, selectedIsFriend = null, nudgeOpen = false) }

    // Kartta "Dürt"
    fun onNudgeOpen() = local.update { it.copy(nudgeOpen = true) }

    // Dürtme paneli kapandı
    fun onNudgeDismiss() = local.update { it.copy(nudgeOpen = false) }

    // Dürtme gönder
    fun onNudge(myNick: String, message: NudgeMessage, onResult: (NudgeResult) -> Unit) {
        // Alıcı
        val target = local.value.selectedMember ?: return onResult(NudgeResult.FAILED)
        // Arka planda
        viewModelScope.launch {
            // Gönder
            val result = nudgeRepository.send(fromUid = uid.first(), fromNick = myNick, toUid = target, message = message)
            // Panele bildir
            onResult(result)
            // Sonucu söyle
            eventChannel.trySend(SharedRoomEvent.Nudged(result))
        }
    }

    // Menüden "Odadan ayrıl"
    fun onLeaveRequest() = local.update { it.copy(dialog = RoomDialog.Leave) }

    // Menüden "Odayı sil"
    fun onDeleteRequest() = local.update { it.copy(dialog = RoomDialog.Delete) }

    // Profil kartında "Odadan çıkar"
    fun onRemoveRequest(memberUid: String, nick: String) = local.update { it.copy(dialog = RoomDialog.Remove(memberUid, nick), selectedMember = null) }

    // Onay penceresi kapandı
    fun onDialogDismiss() = local.update { it.copy(dialog = null) }

    // Onay penceresinde onaylandı
    fun onDialogConfirm() {
        // Pencere
        val dialog = local.value.dialog ?: return
        // Pencereyi kapat
        local.update { it.copy(dialog = null) }
        // İşleme göre
        when (dialog) {
            // Ayrıl
            RoomDialog.Leave -> runAction(closeAs = CloseReason.LEFT) { id, _ -> sharedRoomRepository.leave(id, roomId) }
            // Sil
            RoomDialog.Delete -> runAction(closeAs = CloseReason.DELETED_BY_ME) { id, current -> sharedRoomRepository.deleteRoom(id, current) }
            // Üye çıkar
            is RoomDialog.Remove -> runAction { _, _ -> sharedRoomRepository.removeMember(roomId, dialog.uid) }
        }
    }

    // Menüden "Arkadaş davet et"
    fun onInviteOpen() = local.update { it.copy(inviteOpen = true) }

    // Davet paneli kapandı
    fun onInviteDismiss() = local.update { it.copy(inviteOpen = false) }

    // Panelde bir arkadaşı davet et
    fun onInvite(friendUid: String) = runAction { id, _ -> sharedRoomRepository.invite(id, roomId, friendUid) }

    // Panelde bir daveti geri al
    fun onRevokeInvite(invitedUid: String) = runAction { _, _ -> sharedRoomRepository.removeInvite(roomId, invitedUid) }

    // Bir oda işlemini çalıştırır. closeAs verilirse başarılı olunca ekran kapanır.
    private fun runAction(closeAs: CloseReason? = null, action: suspend (uid: String, room: SharedRoom) -> RoomActionResult) {
        // Oda yoksa veya işlem sürüyorsa bir şey yapma
        val current = uiState.value.room ?: return
        // Sürüyorsa dur
        if (local.value.busy) return
        // Kendi isteğiyle ayrılıyor mu
        if (closeAs != null) leavingByChoice = true
        // Meşgul
        local.update { it.copy(busy = true) }
        // Arka planda
        viewModelScope.launch {
            // İşlem
            val result = action(uid.first(), current)
            // Bitti
            local.update { it.copy(busy = false) }
            // Başarısızsa artık kendi isteğiyle ayrılmıyor
            if (result != RoomActionResult.SUCCESS) leavingByChoice = false
            // Başarılı ve ekran kapanacaksa kapat, değilse sonucu söyle
            if (result == RoomActionResult.SUCCESS && closeAs != null) close(closeAs) else eventChannel.trySend(SharedRoomEvent.Result(result))
        }
    }

    // Oda değişince: silindiyse veya kullanıcı artık üye değilse ekran kapanır
    private suspend fun checkClosed(current: SharedRoom?) {
        // Kişisel konteyner asla kapanmaz (ikinci güvence)
        if (isPersonal) return
        // Kullanıcı kendisi ayrılıyorsa sonucu runAction söyler
        if (leavingByChoice) return
        // Kullanıcı
        val id = uid.first()
        // Duruma göre sebep
        val reason = when {
            // Oda okunamıyor
            current == null -> CloseReason.UNAVAILABLE
            // Oda silinmiş olarak işaretli
            current.deleted -> CloseReason.DELETED
            // Üye listesinde yok
            id !in current.memberIds -> CloseReason.REMOVED
            // Sorun yok
            else -> null
        }
        // Kapanacaksa kapat
        if (reason != null) close(reason)
    }

    // Ekranı bir kez kapatır
    private fun close(reason: CloseReason) {
        // Zaten kapandıysa dur
        if (closed) return
        // Kapandı
        closed = true
        // Haber ver
        eventChannel.trySend(SharedRoomEvent.Closed(reason))
    }

    // Sınıfa ait sabitler
    private companion object {
        // Ekran kapanınca dinleyicilerin kapanma gecikmesi
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
