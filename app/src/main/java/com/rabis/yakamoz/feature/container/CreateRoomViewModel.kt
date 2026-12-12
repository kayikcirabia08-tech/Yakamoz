package com.rabis.yakamoz.feature.container

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rabis.yakamoz.domain.model.FriendshipStatus
import com.rabis.yakamoz.domain.model.RoomActionResult
import com.rabis.yakamoz.domain.model.RoomWall
import com.rabis.yakamoz.domain.model.SharedRoomLimits
import com.rabis.yakamoz.domain.model.UserProfile
import com.rabis.yakamoz.domain.repository.AuthRepository
import com.rabis.yakamoz.domain.repository.FriendRepository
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
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// "Oda kur" ekranının durumu
data class CreateRoomUiState(
    // Koltuk sayısı
    val seats: Int = DEFAULT_SEATS,
    // Duvar rengi
    val wall: RoomWall = RoomWall.THEME,
    // Davet edilecek arkadaşlar
    val selected: Set<String> = emptySet(),
    // Arkadaşlar (ada göre sıralı); null ise henüz gelmedi
    val friends: List<UserProfile>? = null,
    // Oda kuruluyor
    val busy: Boolean = false,
    // Ad hatalı mı (boş veya çok uzun)
    val nameError: Boolean = false
) {
    // Davet edilebilecek en fazla kişi (kurucu bir koltukta oturur)
    val maxInvites: Int
        get() = seats - 1

    // Sınıfa ait sabitler
    companion object {
        // Başlangıçtaki koltuk sayısı
        const val DEFAULT_SEATS = 4
    }
}

// "Oda kur" ekranının tek seferlik olayları
sealed interface CreateRoomEvent {
    // Oda kuruldu (bazı davetler gönderilemediyse sayısı)
    data class Created(val roomId: String, val failedInvites: Int) : CreateRoomEvent

    // Oda kurulamadı
    data object Failed : CreateRoomEvent
}

// "Oda kur" ekranının ViewModel'i. Arkadaş listesini ve profillerini ekran açıkken dinler (arkadaş sayısı kadar okuma),
// odayı tek yazmayla kurar, sonra seçilen her arkadaşa ayrı bir davet gönderir (davet başına 2 okuma, 2 yazma).
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CreateRoomViewModel @Inject constructor(
    // Oturumdaki kullanıcı
    private val authRepository: AuthRepository,
    // Arkadaşlar
    private val friendRepository: FriendRepository,
    // Ortak odalar
    private val sharedRoomRepository: SharedRoomRepository
) : ViewModel() {

    // Kullanıcının seçimleri
    private val form = MutableStateFlow(CreateRoomUiState())

    // Tek seferlik olaylar
    private val eventChannel = Channel<CreateRoomEvent>(Channel.BUFFERED)

    // Ekranın dinlediği olaylar
    val events: Flow<CreateRoomEvent> = eventChannel.receiveAsFlow()

    // Kabul edilmiş arkadaşların profilleri
    private val friends: Flow<List<UserProfile>?> = authRepository.currentUser
        // Kullanıcının kimliği
        .filterNotNull().map { it.uid }.distinctUntilChanged()
        // Arkadaşlık kayıtları
        .flatMapLatest { uid -> friendRepository.observeFriendships(uid) }
        // Kabul edilmişlerin kimlikleri
        .map { list -> list.filter { it.status == FriendshipStatus.ACCEPTED }.map { it.otherUid }.sorted() }
        // Aynı liste gelince sorgu yeniden kurulmasın
        .distinctUntilChanged()
        // Profiller
        .flatMapLatest { uids -> if (uids.isEmpty()) flowOf(emptyMap()) else friendRepository.observeProfiles(uids) }
        // Ada göre sıralı liste
        .map<Map<String, UserProfile>, List<UserProfile>?> { profiles -> profiles.values.sortedBy { it.nick.lowercase() } }
        // Gelene kadar yükleniyor
        .onStart { emit(null) }

    // Ekranın durumu
    val uiState: StateFlow<CreateRoomUiState> = combine(form, friends) { state, list -> state.copy(friends = list) }
        // Ekran açıkken
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), CreateRoomUiState())

    // Koltuk sayısı değişti (fazla seçilmiş davetler sondan bırakılır)
    fun onSeatsChanged(seats: Int) = form.update { state ->
        // Sınırlar içinde
        val value = seats.coerceIn(SharedRoomLimits.MIN_SEATS, SharedRoomLimits.MAX_SEATS)
        // Seçimleri koltuğa sığdır
        state.copy(seats = value, selected = state.selected.take(value - 1).toSet())
    }

    // Duvar rengi seçildi
    fun onWallChanged(wall: RoomWall) = form.update { it.copy(wall = wall) }

    // Ad değişti (hata varsa kalksın)
    fun onNameChanged() = form.update { if (it.nameError) it.copy(nameError = false) else it }

    // Bir arkadaşın seçimi değişti (koltuk doluysa yeni seçim yapılamaz)
    fun onToggleFriend(uid: String) = form.update { state ->
        // Seçiliyse çıkar, değilse ve yer varsa ekle
        when {
            // Çıkar
            uid in state.selected -> state.copy(selected = state.selected - uid)
            // Ekle
            state.selected.size < state.maxInvites -> state.copy(selected = state.selected + uid)
            // Yer yok
            else -> state
        }
    }

    // "Odayı kur"
    fun onCreate(rawName: String) {
        // Şu anki durum
        val state = form.value
        // Zaten kuruluyorsa bir şey yapma
        if (state.busy) return
        // Baştaki ve sondaki boşluklar atılmış ad
        val name = rawName.trim()
        // Ad boş veya çok uzunsa hata
        if (name.isEmpty() || name.length > SharedRoomLimits.MAX_NAME_LENGTH) {
            // Hatayı göster
            form.update { it.copy(nameError = true) }
            // Dur
            return
        }
        // Kuruluyor
        form.update { it.copy(busy = true) }
        // Arka planda
        viewModelScope.launch {
            // Kullanıcı
            val uid = authRepository.currentUser.filterNotNull().first().uid
            // Odayı kur
            val roomId = sharedRoomRepository.createRoom(uid, name, state.seats, state.wall)
            // Kurulamadıysa
            if (roomId == null) {
                // Artık meşgul değil
                form.update { it.copy(busy = false) }
                // Haber ver
                eventChannel.trySend(CreateRoomEvent.Failed)
                // Dur
                return@launch
            }
            // Davetleri sırayla gönder, gönderilemeyenleri say
            val failed = state.selected.count { friend -> sharedRoomRepository.invite(uid, roomId, friend) != RoomActionResult.SUCCESS }
            // Bitti
            form.update { it.copy(busy = false) }
            // Odayı aç
            eventChannel.trySend(CreateRoomEvent.Created(roomId, failed))
        }
    }

    // Sınıfa ait sabitler
    private companion object {
        // Ekran kapanınca dinleyicilerin kapanma gecikmesi
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
