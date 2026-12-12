package com.rabis.yakamoz.feature.social

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rabis.yakamoz.domain.model.AddFriendResult
import com.rabis.yakamoz.domain.model.Friendship
import com.rabis.yakamoz.domain.model.FriendshipStatus
import com.rabis.yakamoz.domain.model.NudgeMessage
import com.rabis.yakamoz.domain.model.NudgeResult
import com.rabis.yakamoz.domain.model.SocialLimits
import com.rabis.yakamoz.domain.model.UserProfile
import com.rabis.yakamoz.domain.repository.AuthRepository
import com.rabis.yakamoz.domain.repository.FriendRepository
import com.rabis.yakamoz.domain.repository.NudgeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

// Arkadaşlar ekranının ViewModel'i. Kayıtlar ve arkadaşların profilleri sadece ekran açıkken dinlenir.
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FriendsViewModel @Inject constructor(
    // Oturumdaki kullanıcı
    private val authRepository: AuthRepository,
    // Arkadaşlık işlemleri
    private val friendRepository: FriendRepository,
    // Dürtmeler
    private val nudgeRepository: NudgeRepository
) : ViewModel() {

    // "Tekrar dene" her basıldığında artar, dinleyici yeniden başlar
    private val retryCount = MutableStateFlow(0)

    // Kod alanı ve ekleme durumu
    private val form = MutableStateFlow(FormState())

    // Üzerinde işlem süren kişiler
    private val busyUids = MutableStateFlow<Set<String>>(emptySet())

    // Ekranın altında gösterilecek mesajlar (her mesaj bir kez gösterilir)
    private val messageChannel = Channel<SocialMessage>(Channel.BUFFERED)

    // Mesaj akışı (ekran dinler)
    val messages: Flow<SocialMessage> = messageChannel.receiveAsFlow()

    // Arkadaşlık kayıtlarının yüklenme durumu
    private val friendships: Flow<Load> = combine(
        // Oturumdaki kullanıcının kimliği (değişmedikçe tepki verme)
        authRepository.currentUser.map { it?.uid }.distinctUntilChanged(),
        // Tekrar dene sayacı
        retryCount
    ) { uid, _ -> uid }
        // Kimlik değişince eski dinleyiciyi kapatıp yenisini aç
        .flatMapLatest { uid ->
            // Oturum yoksa boş
            if (uid == null) flowOf(Load.Ready(emptyList()))
            // Kayıtları dinle
            else friendRepository.observeFriendships(uid)
                // Kabul edilmiş arkadaşları Örümcek sayacına işle (telefonda sayılmamış olanlar için)
                .onEach { items -> syncFriendCount(uid, items) }
                // Hazır
                .map<List<Friendship>, Load> { Load.Ready(it) }
                // Başta yükleniyor
                .onStart { emit(Load.Loading) }
                // Okunamazsa hata
                .catch { emit(Load.Failed) }
        }

    // Listedeki kişilerin profilleri (tek sorgu, 30'arlı gruplar). Okunamazsa boş kalır, satırlar "yüklenemedi" der.
    private val profiles: Flow<Map<String, UserProfile>> = friendships
        // Sadece kişi listesi değişince
        .map { load -> (load as? Load.Ready)?.items?.map { it.otherUid }.orEmpty().sorted() }
        // Aynı liste için dinleyiciyi yeniden açma
        .distinctUntilChanged()
        // Listeye göre dinle
        .flatMapLatest { uids ->
            // Profilleri dinle
            friendRepository.observeProfiles(uids)
                // Başta boş
                .onStart { emit(emptyMap()) }
                // Okunamazsa boş
                .catch { emit(emptyMap()) }
        }

    // Ekran durumu
    val uiState: StateFlow<FriendsUiState> = combine(friendships, profiles, form, busyUids) { load, profileMap, formState, busy ->
        // Hazır kayıtlar
        val items = (load as? Load.Ready)?.items.orEmpty()
        // Kayıttan satıra
        fun entry(friendship: Friendship) = FriendEntry(uid = friendship.otherUid, profile = profileMap[friendship.otherUid])
        // Ekran durumu
        FriendsUiState(
            // Yükleniyor
            loading = load is Load.Loading,
            // Hata
            loadFailed = load is Load.Failed,
            // Gelen istekler
            incoming = items.filter { it.status == FriendshipStatus.PENDING && it.incoming }.map(::entry).sortedBy { it.profile?.nick },
            // Gönderilen istekler
            outgoing = items.filter { it.status == FriendshipStatus.PENDING && !it.incoming }.map(::entry).sortedBy { it.profile?.nick },
            // Arkadaşlar, ada göre (çalışanlar ekranda öne alınır, çünkü "çalışıyor" zamana bağlıdır)
            friends = items.filter { it.status == FriendshipStatus.ACCEPTED }.map(::entry).sortedBy { it.profile?.nick?.lowercase() },
            // Kod
            code = formState.code,
            // Ekleme sürüyor
            adding = formState.adding,
            // Meşgul kişiler
            busyUids = busy
        )
    }
        // StateFlow'a çevir; ekran 5 saniyeden uzun görünmezse dinleyiciler kapanır
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), FriendsUiState())

    // Kod alanı değişti
    fun onCodeChange(code: String) {
        // Çok uzun yazılmasın (tireyle birlikte 7 karakter, boşluk payıyla biraz fazlası)
        form.update { it.copy(code = code.take(MAX_CODE_INPUT)) }
    }

    // "Ekle" butonu (gelen kutusundaki istek notunda kullanıcının takma adı gönderilir)
    fun onAddClick(myNick: String) {
        // Zaten sürüyorsa veya kod boşsa bir şey yapma
        if (form.value.adding || form.value.code.isBlank()) return
        // Sınır doluysa sunucuya gitmeden söyle
        if (uiState.value.usedSlots >= SocialLimits.MAX_FRIENDS) {
            // Sınır mesajı
            messageChannel.trySend(SocialMessage(AddFriendResult.LIMIT_REACHED.messageRes(), SocialLimits.MAX_FRIENDS))
            // Dur
            return
        }
        // Arka planda gönder
        viewModelScope.launch {
            // Oturumdaki kullanıcı, yoksa dur
            val uid = authRepository.currentUser.first()?.uid ?: return@launch
            // Ekleme başladı
            form.update { it.copy(adding = true) }
            // İsteği gönder
            val result = friendRepository.addByCode(uid, myNick, form.value.code)
            // Başarılıysa alanı temizle, ekleme bitti
            form.update { it.copy(adding = false, code = if (result.clearsInput()) "" else it.code) }
            // Sonucu söyle
            messageChannel.send(SocialMessage(result.messageRes(), SocialLimits.MAX_FRIENDS))
        }
    }

    // Gelen isteği kabul et
    fun onAccept(otherUid: String) {
        // Sınır doluysa kabul etme
        if (uiState.value.usedSlots >= SocialLimits.MAX_FRIENDS) {
            // Sınır mesajı
            messageChannel.trySend(SocialMessage(AddFriendResult.LIMIT_REACHED.messageRes(), SocialLimits.MAX_FRIENDS))
            // Dur
            return
        }
        // Kabul et
        runFor(otherUid) { uid -> friendRepository.accept(uid, otherUid) }
    }

    // İsteği reddet, gönderilen isteği geri al veya arkadaşlıktan çıkar (hepsi kaydı silmektir)
    fun onRemove(otherUid: String) = runFor(otherUid) { uid -> friendRepository.remove(uid, otherUid) }

    // Arkadaşa dürtme gönder. onResult: sonuç gelince (panel "Gönderildi" efektini sadece başarıda gösterir)
    fun onNudge(otherUid: String, myNick: String, message: NudgeMessage, onResult: (NudgeResult) -> Unit = {}) {
        // Zaten işlem sürüyorsa gönderme (panel kapansın)
        if (otherUid in busyUids.value) return onResult(NudgeResult.FAILED)
        // Arka planda gönder
        viewModelScope.launch {
            // Oturumdaki kullanıcı, yoksa dur
            val uid = authRepository.currentUser.first()?.uid ?: return@launch
            // Meşgul işaretle
            busyUids.update { it + otherUid }
            // Gönder
            val result = nudgeRepository.send(fromUid = uid, fromNick = myNick, toUid = otherUid, message = message)
            // Meşgul işaretini kaldır
            busyUids.update { it - otherUid }
            // Panele bildir
            onResult(result)
            // Sonucu söyle
            messageChannel.send(SocialMessage(result.messageRes()))
        }
    }

    // En son sayaca işlenmek üzere gönderilen arkadaş listesi (aynı liste için tekrar denenmez)
    private var lastSyncedFriends: List<String>? = null

    // Sayaç işlemleri sırayla yapılsın (aynı arkadaş iki kez sayılmaya çalışılmasın)
    private val syncMutex = Mutex()

    // Kabul edilmiş arkadaşları Örümcek sayacına işler. Telefonda daha önce sayılmış olanlar için okuma yapılmaz.
    private fun syncFriendCount(uid: String, items: List<Friendship>) {
        // Kabul edilmiş arkadaşların kimlikleri
        val accepted = items.filter { it.status == FriendshipStatus.ACCEPTED }.map { it.otherUid }.sorted()
        // Liste değişmediyse bir şey yapma
        if (accepted == lastSyncedFriends) return
        // Sakla
        lastSyncedFriends = accepted
        // Arka planda, sırayla
        viewModelScope.launch { syncMutex.withLock { friendRepository.syncFriendCount(uid, accepted) } }
    }

    // "Tekrar dene"
    fun onRetry() {
        // Sayacı artır, dinleyici yeniden açılır
        retryCount.update { it + 1 }
    }

    // Bir kişi üzerinde yazma yapar; başarısızsa hata mesajı gösterir
    private fun runFor(otherUid: String, block: suspend (uid: String) -> Boolean) {
        // Zaten işlem sürüyorsa bir şey yapma
        if (otherUid in busyUids.value) return
        // Arka planda çalıştır
        viewModelScope.launch {
            // Oturumdaki kullanıcı, yoksa dur
            val uid = authRepository.currentUser.first()?.uid ?: return@launch
            // Meşgul işaretle
            busyUids.update { it + otherUid }
            // Yaz
            val ok = block(uid)
            // Meşgul işaretini kaldır
            busyUids.update { it - otherUid }
            // Başarısızsa söyle (başarılıysa liste kendiliğinden güncellenir)
            if (!ok) messageChannel.send(SocialMessage(AddFriendResult.FAILED.messageRes()))
        }
    }

    // Sonuçtan sonra kod alanı temizlensin mi (başarılı veya kodla ilgili tekrar denenmeyecek durumlarda)
    private fun AddFriendResult.clearsInput(): Boolean =
        // Gönderildi, kabul edildi, zaten arkadaş veya zaten istenmiş
        this == AddFriendResult.SENT || this == AddFriendResult.ACCEPTED_INCOMING ||
            this == AddFriendResult.ALREADY_FRIENDS || this == AddFriendResult.ALREADY_REQUESTED

    // Kayıtların yüklenme durumu
    private sealed interface Load {
        // Yükleniyor
        data object Loading : Load
        // Okunamadı
        data object Failed : Load
        // Hazır
        data class Ready(val items: List<Friendship>) : Load
    }

    // Kod alanının durumu
    private data class FormState(
        // Yazılan kod
        val code: String = "",
        // Ekleme sürüyor
        val adding: Boolean = false
    )

    // Sınıfa ait sabit değerler
    private companion object {
        // Dinleyici kalmadığında akışın kaç milisaniye sonra durdurulacağı
        const val STOP_TIMEOUT_MILLIS = 5_000L
        // Kod alanına yazılabilecek en fazla karakter
        const val MAX_CODE_INPUT = 12
    }
}
