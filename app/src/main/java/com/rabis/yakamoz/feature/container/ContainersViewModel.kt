package com.rabis.yakamoz.feature.container

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rabis.yakamoz.domain.model.ContainerIds
import com.rabis.yakamoz.domain.model.PersonalSpaceSummary
import com.rabis.yakamoz.domain.repository.AuthRepository
import com.rabis.yakamoz.domain.repository.ContainerRepository
import com.rabis.yakamoz.domain.repository.FriendRepository
import com.rabis.yakamoz.domain.repository.SharedRoomRepository
import com.rabis.yakamoz.core.board.BoardAlarmSync
import com.rabis.yakamoz.domain.model.RoomActionResult
import com.rabis.yakamoz.domain.model.RoomsState
import com.rabis.yakamoz.domain.model.SharedRoom
import com.rabis.yakamoz.domain.model.UserProfile
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import com.rabis.yakamoz.domain.usecase.CalculateTodayProgressUseCase
import com.rabis.yakamoz.domain.usecase.FindNextTaskUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

// Konteynerlar sekmesinin ViewModel'i.
// 1) Sekme gösterilince kullanıcının kişisel konteynerinin Firestore'da var olduğundan emin olur.
//    Bu telefonda bir kez hazırlandıysa hiç okuma yapmaz. İnternet yoksa sessizce vazgeçer, sonraki açılışta tekrar dener.
// 2) Kişisel Alanım kartındaki "Bugün 2/5" halkasını ve sıradaki görevi hesaplar. Görevler sadece telefondaki Firestore önbelleğinden
//    okunur, sunucuya gidilmez, okuma maliyeti yoktur. Bu telefonda yapılan her değişiklik halkaya anında yansır.
// 3) Ortak odaları, bekleyen davetleri ve odalardaki üyelerin profillerini sekme görünürken canlı dinler
//    (sekmeden çıkınca 5 saniye sonra dinleyiciler kapanır). Oda listesi sunucudan her geldiğinde silinmiş odalardan ve
//    çıkarıldığı odalardan kendi ögelerini temizler.
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ContainersViewModel @Inject constructor(
    // Oturumdaki kullanıcının kimliği için
    private val authRepository: AuthRepository,
    // Kişisel konteyneri hazırlamak ve görevleri önbellekten okumak için
    private val containerRepository: ContainerRepository,
    // Ortak odalar
    private val sharedRoomRepository: SharedRoomRepository,
    // Üyelerin profilleri
    private val friendRepository: FriendRepository,
    // Bugünkü ilerlemeyi hesaplayan kural
    private val calculateTodayProgress: CalculateTodayProgressUseCase,
    // Sıradaki görevi seçen kural
    private val findNextTask: FindNextTaskUseCase,
    // Pano alarmlarının senkronu
    private val boardAlarmSync: BoardAlarmSync
) : ViewModel() {

    // Bugünün tarihi. Sekme her gösterildiğinde yenilenir (gün değiştiyse halka sıfırlansın).
    private val today = MutableStateFlow(LocalDate.now())

    // Oturumdaki kullanıcının kimliği
    private val uid = authRepository.currentUser.filterNotNull().map { user -> user.uid }.distinctUntilChanged()

    // Davet kabul veya reddi süren odalar (butonlar iki kez basılmasın)
    private val busyRooms = MutableStateFlow<Set<String>>(emptySet())

    // Tek seferlik olaylar (davet sonucu mesajları)
    private val eventChannel = Channel<RoomEvent>(Channel.BUFFERED)

    // Ekranın dinlediği olaylar
    val events: Flow<RoomEvent> = eventChannel.receiveAsFlow()

    // Üye olunan ortak odalar. Sunucudan gelen her listede temizlik yapılır.
    private val rooms: Flow<Pair<String, RoomsState>> = uid.flatMapLatest { id ->
        // Odaları dinle, kimlikle birlikte
        sharedRoomRepository.observeRooms(id).map { state -> id to state }
    }.onEach { (id, state) ->
        // Sunucudan gelen tam liste varsa temizlik (yapılacak bir şey yoksa yazma da okuma da olmaz)
        if (state is RoomsState.Ready && state.fromServer) viewModelScope.launch {
            // Ayrılınan ve silinen odaların temizliği
            sharedRoomRepository.cleanUp(id, state.rooms)
            // Pano alarmları: sadece alarmı değişen odaların etkinlikleri okunur
            boardAlarmSync.syncRooms(id, state.rooms)
        }
    }

    // Bekleyen davetler
    private val invites: Flow<List<SharedRoom>> = uid.flatMapLatest { id -> sharedRoomRepository.observeInvites(id) }

    // Odalardaki üyelerin ve davet eden kurucuların profilleri (30'arlı sorgularla canlı dinlenir)
    private val profiles: Flow<Map<String, UserProfile>> = combine(rooms, invites) { (_, state), pending ->
        // Silinmemiş odaların üyeleri
        val members = (state as? RoomsState.Ready)?.rooms.orEmpty().filter { !it.deleted }.flatMap { it.memberIds }
        // Davet eden kurucular
        val owners = pending.map { it.ownerId }
        // Sıralı ve tekrarsız liste (aynı liste gelince sorgu yeniden kurulmasın)
        (members + owners).distinct().sorted()
    }
        // Liste değişmedikçe aynı sorgu
        .distinctUntilChanged()
        // Profilleri dinle
        .flatMapLatest { uids -> if (uids.isEmpty()) flowOf(emptyMap()) else friendRepository.observeProfiles(uids) }
        // Profiller gelene kadar boş
        .onStart { emit(emptyMap()) }

    // Ortak odalar bölümünün durumu
    val shared: StateFlow<SharedRoomsUiState> = combine(rooms, invites, profiles, busyRooms) { (_, state), pending, people, busy ->
        // Oda listesinin durumuna göre
        SharedRoomsUiState(
            // Yükleniyor
            loading = state is RoomsState.Loading,
            // Okunamadı
            failed = state is RoomsState.Failed,
            // Silinmemiş odalar
            rooms = (state as? RoomsState.Ready)?.rooms.orEmpty().filter { !it.deleted },
            // Davetler
            invites = pending,
            // Profiller
            profiles = people,
            // İşlemi süren odalar
            busyRoomIds = busy
        )
    }.stateIn(
        // ViewModel yaşadığı sürece
        scope = viewModelScope,
        // Ekran dinlemeyi bırakınca 5 saniye sonra dur
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        // Başlangıç
        initialValue = SharedRoomsUiState()
    )

    // Daveti kabul et
    fun onAcceptInvite(roomId: String) = runRoomAction(roomId) { id -> sharedRoomRepository.accept(id, roomId) }

    // Daveti reddet
    fun onDeclineInvite(roomId: String) = runRoomAction(roomId) { id -> sharedRoomRepository.removeInvite(roomId, id) }

    // Bir davet işlemini çalıştırır, sonucu olay olarak bildirir
    private fun runRoomAction(roomId: String, action: suspend (uid: String) -> RoomActionResult) {
        // Zaten sürüyorsa bir şey yapma
        if (roomId in busyRooms.value) return
        // Sürüyor olarak işaretle
        busyRooms.update { it + roomId }
        // Arka planda
        viewModelScope.launch {
            // Kullanıcı
            val id = uid.first()
            // İşlem
            val result = action(id)
            // Bitti
            busyRooms.update { it - roomId }
            // Sonucu bildir
            eventChannel.trySend(RoomEvent.Result(result))
        }
    }

    // Kişisel Alanım kartının özeti: bugünkü ilerleme ve sıradaki görev (henüz hesaplanmadıysa null)
    val summary: StateFlow<PersonalSpaceSummary?> = authRepository.currentUser
        // Oturumdaki kullanıcının kimliği
        .filterNotNull().map { user -> user.uid }.distinctUntilChanged()
        // Kişisel konteynerdeki görevleri önbellekten dinle
        .flatMapLatest { uid -> containerRepository.observeOwnTasksFromCache(ContainerIds.personal(uid), uid) }
        // Görevler ve bugünün tarihinden ilerlemeyi ve sıradaki görevi hesapla
        .combine(today) { tasks, date ->
            // Özeti oluştur
            PersonalSpaceSummary(
                // "Bugün 2/5"
                progress = calculateTodayProgress(tasks, date, ZoneId.systemDefault()),
                // Sıradaki görev
                nextTask = findNextTask(tasks, date)
            )
        }
        // Son değeri tutan akışa çevir
        .stateIn(
            // ViewModel kapanınca dinleme de durur
            scope = viewModelScope,
            // Ekran 5 saniyeden uzun süre dinlemezse durdur
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            // İlk değer: henüz hesaplanmadı
            initialValue = null
        )

    // Sekme ekranda gösterilince çağrılır
    fun onScreenShown() {
        // Bugünün tarihini yenile
        today.value = LocalDate.now()
        // Arka planda yürüt
        viewModelScope.launch {
            // Oturumdaki kullanıcıyı bekle
            val user = authRepository.currentUser.filterNotNull().first()
            // Kişisel konteyner yoksa oluştur (sonuç ekranda gösterilmez). Telefonda "hazır" kaydı varsa sadece yerel kayıt okunur.
            containerRepository.ensurePersonalContainer(user.uid)
        }
    }

    // Sınıfa ait sabit değerler
    private companion object {
        // Dinleyici kalmadığında akışın kaç milisaniye sonra durdurulacağı
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
