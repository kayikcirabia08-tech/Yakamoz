package com.rabis.yakamoz.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rabis.yakamoz.domain.model.AvatarMood
import com.rabis.yakamoz.domain.model.Level
import com.rabis.yakamoz.domain.model.Title
import com.rabis.yakamoz.domain.model.avatarMood
import com.rabis.yakamoz.domain.repository.AuthRepository
import com.rabis.yakamoz.domain.repository.FocusRepository
import com.rabis.yakamoz.domain.repository.NudgeRepository
import com.rabis.yakamoz.domain.repository.FriendRepository
import com.rabis.yakamoz.domain.repository.SocialPreferencesRepository
import com.rabis.yakamoz.domain.model.InboxKind
import com.rabis.yakamoz.domain.model.PendingCounts
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import com.rabis.yakamoz.domain.model.Nudge
import com.rabis.yakamoz.domain.model.NudgeResult
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.transform
import com.rabis.yakamoz.domain.usecase.DetectNewUnlocksUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

// Alt navigasyonlu ana iskeletin ViewModel'i: Profil ikonundaki "e-posta doğrulanmadı" noktası, avatarın hali
// ve puan artınca gösterilecek kutlamalar. Firestore okuması yapmaz (profil zaten dinleniyor).
@HiltViewModel
class MainScreenViewModel @Inject constructor(
    // Oturumdaki kullanıcının bilgisi için repository
    authRepository: AuthRepository,
    // Odak sayacı (avatarın hali için)
    focusRepository: FocusRepository,
    // Yeni açılan eşyaları bulan kural
    private val detectNewUnlocks: DetectNewUnlocksUseCase,
    // Arkadaşlardan gelen dürtmeler
    private val nudgeRepository: NudgeRepository,
    // Bekleyen istekler
    private val friendRepository: FriendRepository,
    // Sessize alınan arkadaşlar
    private val socialPreferences: SocialPreferencesRepository
) : ViewModel() {

    // Bu açılışta gösterilen dürtmeler (gönderen ve an); aynı dürtme ikinci kez gösterilmesin
    private val shownNudges = mutableSetOf<Pair<String, Long>>()

    // Uygulama açıkken gelen yeni dürtme ve istekleri teker teker yayar ve her birini görüldü sayar,
    // böylece arka plan kontrolü aynısı için bir de bildirim göstermez. Sessizdeki kişilerin dürtmeleri gösterilmez.
    // Dinleyici sadece kullanıcının gelen kutusunu dinler; yeni not gelmedikçe okuma harcamaz.
    fun newNudges(uid: String): Flow<Nudge> = nudgeRepository.observeUnseen(uid).transform { nudges ->
        // Sessizdeki arkadaşlar
        val muted = socialPreferences.mutedUids(uid).first()
        // Her görülmemiş not için
        nudges.forEach { nudge ->
            // Gönderen ve an
            val key = nudge.fromUid to nudge.sentAtMillis
            // Bu açılışta zaten gösterildiyse atla
            if (shownNudges.add(key)) {
                // Görüldü say
                nudgeRepository.markSeen(uid, nudge.sentAtMillis)
                // Sessizdeki kişinin dürtmesi veya teşekkürü değilse ekrana ver
                if (!((nudge.kind == InboxKind.NUDGE || nudge.kind == InboxKind.THANKS) && nudge.fromUid in muted)) emit(nudge)
            }
        }
    }

    // Gösterilmeyi bekleyen dürtme ve teşekkür notları (ilk sıradaki ekranda canlı gösterilir)
    private val nudgeQueue = MutableStateFlow<List<Nudge>>(emptyList())

    // Ekranın okuduğu not sırası
    val nudgeShows: StateFlow<List<Nudge>> = nudgeQueue.asStateFlow()

    // Teşekkür sonuçları (ekran mesaj gösterir)
    private val thanksResults = Channel<NudgeResult>(Channel.BUFFERED)

    // Ekranın dinlediği teşekkür sonuçları
    val thanksEvents: Flow<NudgeResult> = thanksResults.receiveAsFlow()

    // Dürtme veya teşekkür notunu canlı gösterim sırasına ekler (aynı not iki kez eklenmez)
    fun onNudgeArrived(nudge: Nudge) {
        // Sıraya ekle
        nudgeQueue.update { queue ->
            // Aynısı varsa ekleme
            if (queue.any { it.fromUid == nudge.fromUid && it.kind == nudge.kind && it.sentAtMillis == nudge.sentAtMillis }) queue else queue + nudge
        }
    }

    // İlk sıradaki gösterim kapandı
    fun onNudgeDismissed() {
        // İlkini çıkar
        nudgeQueue.update { it.drop(1) }
    }

    // "Teşekkürler": gösterimi kapatır ve dürtene hazır teşekkür notunu gönderir (sonuç mesajla söylenir)
    fun onThanks(myUid: String, myNick: String, nudge: Nudge) {
        // Gösterimi kapat
        onNudgeDismissed()
        // Arka planda gönder
        viewModelScope.launch {
            // Gönder ve sonucu ekrana ilet
            thanksResults.send(nudgeRepository.sendThanks(fromUid = myUid, fromNick = myNick, toUid = nudge.fromUid))
        }
    }

    // Kullanıcının kimliği (bekleyen istekleri dinlemek için ekran verir)
    private val pendingUid = MutableStateFlow<String?>(null)

    // Bekleyen istek sayıları: alt çubuktaki ve Arkadaşlar bölümündeki sayılı noktalar için.
    // Uygulama öndeyken tek bir dinleyici açıktır; sadece bekleyen kayıtlar okunur.
    @OptIn(ExperimentalCoroutinesApi::class)
    val pendingCounts: StateFlow<PendingCounts> = pendingUid
        // Kimlik değişince yeniden dinle
        .flatMapLatest { uid ->
            // Kimlik yoksa sıfır
            if (uid == null) flowOf(PendingCounts()) else friendRepository.observePendingRequests(uid)
                // Gelen ve giden say
                .map { list -> PendingCounts(incoming = list.count { it.incoming }, outgoing = list.count { !it.incoming }) }
                // Okunamazsa sıfır
                .catch { emit(PendingCounts()) }
        }
        // StateFlow'a çevir; uygulama 5 saniyeden uzun arka planda kalırsa dinleyici kapanır
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), PendingCounts())

    // Ekran oturumdaki kullanıcıyı bildirir
    fun onUser(uid: String) {
        // Kaydet
        pendingUid.value = uid
    }

    // En son görülen toplam puan ve kime ait olduğu (ilk okumada kutlama yapılmaz, sadece başlangıç olarak saklanır)
    private var seen: Pair<String, Long>? = null

    // Gösterilmeyi bekleyen kutlamalar (ilk sıradaki ekranda)
    private val queue = MutableStateFlow<List<PointsCelebration>>(emptyList())

    // Ekranın okuduğu kutlama sırası
    val celebrations: StateFlow<List<PointsCelebration>> = queue.asStateFlow()

    // Profilden gelen toplam puan değişince çağrılır. Puan arttıysa önce seviye, sonra eşya kutlaması sıraya eklenir.
    fun onPointsObserved(uid: String, points: Long) {
        // Önce görülen değer
        val previous = seen
        // Yeni değeri sakla
        seen = uid to points
        // İlk okuma veya başka bir kullanıcı: kutlama yok
        if (previous == null || previous.first != uid) return
        // Önceki puan
        val before = previous.second
        // Puan artmadıysa kutlama yok
        if (points <= before) return
        // Yeni kutlamalar
        val added = buildList {
            // Ulaşılan seviye
            val level = Level.fromPoints(points)
            // Seviye değiştiyse seviye kutlaması
            if (level != Level.fromPoints(before)) add(PointsCelebration.LevelUp(level))
            // Açılan eşyalar
            val unlocked = detectNewUnlocks(previousPoints = before, currentPoints = points)
            // Eşya açıldıysa eşya kutlaması
            if (unlocked.isNotEmpty()) add(PointsCelebration.Unlocks(unlocked))
        }
        // Sıranın sonuna ekle
        if (added.isNotEmpty()) queue.update { it + added }
    }

    // En son görülen kazanılmış unvanlar ve kime ait oldukları (ilk okumada kutlama yapılmaz)
    private var seenTitles: Pair<String, Set<Title>>? = null

    // Profildeki kazanılmış unvanlar değişince çağrılır. Yeni kazanılan her unvan için kutlama sıraya eklenir.
    fun onTitlesObserved(uid: String, earned: List<Title>) {
        // Önce görülen liste
        val previous = seenTitles
        // Yeni listeyi sakla
        seenTitles = uid to earned.toSet()
        // İlk okuma veya başka bir kullanıcı: kutlama yok
        if (previous == null || previous.first != uid) return
        // Yeni kazanılanlar
        val added = earned.filterNot { it in previous.second }
        // Sıranın sonuna ekle
        if (added.isNotEmpty()) queue.update { queued -> queued + added.map { PointsCelebration.NewTitle(it) } }
    }

    // Ekrandaki kutlama kapatıldı: sıradakine geç
    fun onCelebrationDismissed() {
        // İlkini çıkar
        queue.update { it.drop(1) }
    }

    // Avatarın hali: odak sayacı çalışıyorsa tüm odalarda çalışır, molada dinlenir (telefondaki kayıttan, Firestore okuması yok)
    val avatarMood: StateFlow<AvatarMood> = focusRepository.timer
        // Sayaçtan avatarın hali
        .map { timer -> timer.avatarMood }
        // Akışı her zaman son değeri olan bir StateFlow'a çevir
        .stateIn(
            // ViewModel kapanınca dinleme de durur
            scope = viewModelScope,
            // Ekran 5 saniyeden uzun süre dinlemezse durdur
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            // İlk değer: boşta
            initialValue = AvatarMood.IDLE
        )

    // Profil sekmesinin ikonunda nokta gösterilsin mi
    val showProfileBadge: StateFlow<Boolean> = authRepository.currentUser
        // Kullanıcı varsa ve e-postası doğrulanmamışsa nokta göster
        .map { user -> user != null && !user.isEmailVerified }
        // Akışı her zaman son değeri olan bir StateFlow'a çevir
        .stateIn(
            // ViewModel kapanınca dinleme de durur
            scope = viewModelScope,
            // Ekran 5 saniyeden uzun süre dinlemezse durdur
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            // İlk değer: nokta yok (veri gelmeden bir an görünüp kaybolmasın)
            initialValue = false
        )

    // Sınıfa ait sabit değerler
    private companion object {
        // Dinleyici kalmadığında akışın kaç milisaniye sonra durdurulacağı
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
