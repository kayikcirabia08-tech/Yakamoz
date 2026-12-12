package com.rabis.yakamoz.feature.container

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.rabis.yakamoz.core.navigation.ContainerRoute
import com.rabis.yakamoz.domain.model.ContainerIds
import com.rabis.yakamoz.domain.model.ContainerItem
import com.rabis.yakamoz.domain.model.ContainerResult
import com.rabis.yakamoz.domain.model.ItemType
import com.rabis.yakamoz.domain.model.ItemVisibility
import com.rabis.yakamoz.domain.repository.SharedRoomRepository
import kotlinx.coroutines.flow.flowOf
import com.rabis.yakamoz.domain.repository.AuthRepository
import com.rabis.yakamoz.domain.repository.ContainerRepository
import com.rabis.yakamoz.domain.repository.ItemsState
import com.rabis.yakamoz.domain.usecase.BuildTaskBoardUseCase
import com.rabis.yakamoz.domain.usecase.CompleteTaskUseCase
import com.rabis.yakamoz.domain.usecase.ItemDraftValidation
import com.rabis.yakamoz.domain.usecase.ValidateItemDraftUseCase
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import javax.inject.Inject

// Konteyner ekranının ViewModel'i: görevleri dinler, bölümlere ayırır, ekleme, düzenleme, tamamlama ve silme yapar.
// Firestore dinleyicileri sadece ekran açıkken çalışır (ekran kapanınca 5 saniye sonra durur).
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ContainerViewModel @Inject constructor(
    // Rotadaki bilgileri (konteyner kimliği) okumak için
    savedStateHandle: SavedStateHandle,
    // Oturumdaki kullanıcının kimliği için
    private val authRepository: AuthRepository,
    // Görev okuma ve yazma işlemleri
    private val containerRepository: ContainerRepository,
    // Görevleri bölümlere ayıran kural
    private val buildTaskBoard: BuildTaskBoardUseCase,
    // Panelde girilen bilgileri kontrol eden kural
    private val validateItemDraft: ValidateItemDraftUseCase,
    // Görevi tamamlama (ilk tamamlamada 5 puan)
    private val completeTask: CompleteTaskUseCase,
    // Ortak oda (üyeler ve son seçilen görünürlük)
    private val sharedRoomRepository: SharedRoomRepository
) : ViewModel() {

    // Açılan konteynerin kimliği (rotadan okunur)
    private val containerId: String = savedStateHandle.toRoute<ContainerRoute>().containerId

    // Kişisel konteyner mi
    private val isPersonal: Boolean = ContainerIds.isPersonal(containerId)

    // Dinleyicinin okuyacağı en eski tamamlanma zamanı: ekran açıldığı andan 7 gün önce
    private val doneSinceMillis: Long = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(DONE_WINDOW_DAYS)

    // Şu anki zaman. Ekran her öne geldiğinde güncellenir (gün değişince "Bugün" grubu da değişsin).
    private val now = MutableStateFlow(System.currentTimeMillis())

    // "Tekrar dene"ye her basışta artar, dinleyiciler baştan kurulur
    private val retryCount = MutableStateFlow(0)

    // Sunucuya henüz ulaşmamış tamamlama ve geri alma işlemleri (öge kimliği -> bekleyen durum).
    // Ekran bunları beklemeden gösterir, böylece görev dokunur dokunmaz yerine geçer.
    private val pendingDone = MutableStateFlow<Map<String, PendingDone>>(emptyMap())

    // Açık panel
    private val editor = MutableStateFlow<EditorState?>(null)

    // Silme onayı bekleyen öge
    private val pendingDelete = MutableStateFlow<ContainerItem?>(null)

    // Ekranda en son gösterilen ögeler (dokunulan ögeyi kimliğinden bulmak için)
    private var lastShownItems: Map<String, ContainerItem> = emptyMap()

    // Panelin her açılışına verilen numaranın sayacı
    private var editorSessionCounter = 0L

    // Bir kez gösterilecek olayların kanalı
    private val eventChannel = Channel<ContainerEvent>(Channel.BUFFERED)

    // Ekranın dinlediği olay akışı (alt bilgi mesajları)
    val events: Flow<ContainerEvent> = eventChannel.receiveAsFlow()

    // Firestore'dan gelen öge durumu
    private val itemsState: Flow<ItemsState> = retryCount
        // Her "tekrar dene"de dinleyicileri yeniden kur
        .flatMapLatest {
            // Oturumdaki kullanıcının kimliği
            authRepository.currentUser.filterNotNull().map { user -> user.uid }.distinctUntilChanged()
        }
        // Kullanıcının bu konteynerde görebildiği ögeleri dinle
        .flatMapLatest { uid ->
            // Ortak konteynerda başkalarının gruba açık ögeleri de okunur, kişiselde gerek yok
            containerRepository.observeItems(containerId, uid, includeOthersShared = !isPersonal, doneSinceMillis)
        }
        // Sunucuya ulaşan bekleyen işlemleri listeden sil
        .onEach { state -> if (state is ItemsState.Ready) forgetSettledPending(state.items) }

    // Oturumdaki kullanıcının kimliği (satırların "benim mi" bilgisi için)
    private val myUid: Flow<String?> = authRepository.currentUser.map { it?.uid }.distinctUntilChanged()

    // Ortak odanın şu anki üyeleri (kişisel konteynerde null). Oda ekranıyla aynı doküman dinlendiği için
    // Firestore tek dinleyici kurar, ek okuma olmaz. Ayrılan üyenin ögeleri sahibi silene kadar gizlenir.
    private val roomMembers: Flow<Set<String>?> =
        // Kişiselde dinleme yok
        if (isPersonal) flowOf(null) else sharedRoomRepository.observeRoom(containerId).map { room -> room?.memberIds?.toSet() }

    // Görünür ögeler: ortak odada sahibi artık üye olmayan ögeler gösterilmez (benim ögelerim her zaman görünür)
    private val visibleItems: Flow<ItemsState> = combine(itemsState, roomMembers, myUid) { state, members, me ->
        // Liste hazır ve ortak odaysa süz
        if (state is ItemsState.Ready && members != null) state.copy(items = state.items.filter { it.ownerId == me || it.ownerId in members }) else state
    }

    // Liste durumu: Firestore'dan gelenler, bekleyen işlemler ve şu anki zamandan hesaplanır
    private val content: Flow<ContainerContent> = combine(visibleItems, pendingDone, now) { state, pending, nowMillis ->
        // Firestore durumuna göre
        when (state) {
            // Okunuyor
            ItemsState.Loading -> ContainerContent.Loading
            // Okunamadı
            is ItemsState.Failed -> ContainerContent.Failed(state.error)
            // Hazır
            is ItemsState.Ready -> {
                // Bekleyen işlemleri listeye uygula
                val items = applyPending(state.items, pending)
                // Dokunulan ögeyi bulabilmek için sakla
                lastShownItems = items.associateBy { it.id }
                // Bölümlere ayır
                ContainerContent.Ready(
                    // Panoyu hesapla
                    buildTaskBoard(
                        // Ögeler
                        items = items,
                        // Telefonun saat dilimine göre bugün
                        today = Instant.ofEpochMilli(nowMillis).atZone(ZoneId.systemDefault()).toLocalDate(),
                        // Son 7 günün başlangıcı
                        doneSinceMillis = nowMillis - TimeUnit.DAYS.toMillis(DONE_WINDOW_DAYS)
                    )
                )
            }
        }
    }

    // Ekranın tüm durumu
    val uiState: StateFlow<ContainerUiState> = combine(content, editor, pendingDelete, myUid) { content, editor, delete, me ->
        // Parçaları tek durumda birleştir
        ContainerUiState(isPersonal = isPersonal, content = content, editor = editor, pendingDelete = delete, myUid = me)
    }.stateIn(
        // ViewModel kapanınca dinleme de durur
        scope = viewModelScope,
        // Ekran 5 saniyeden uzun süre dinlemezse Firestore dinleyicilerini durdur
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        // İlk değer: okunuyor
        initialValue = ContainerUiState(isPersonal = isPersonal)
    )

    // Ekran öne gelince çağrılır (gün değiştiyse gruplar güncellensin)
    fun onScreenResumed() {
        // Zamanı yenile
        now.value = System.currentTimeMillis()
    }

    // "Tekrar dene"ye basılınca dinleyicileri baştan kur
    fun onRetry() {
        // Sayacı artır
        retryCount.update { it + 1 }
    }

    // Görevin onay kutusuna dokunulunca çağrılır
    fun onToggleDone(itemId: String, done: Boolean) {
        // Ögeyi bul, bulunamazsa (liste o an değiştiyse) bir şey yapma
        val item = lastShownItems[itemId] ?: return
        // Ekranda hemen yerine geçsin
        pendingDone.update { it + (itemId to PendingDone(item = item, done = done, atMillis = System.currentTimeMillis())) }
        // Tamamlandıysa "Geri al" mesajını göster
        if (done) eventChannel.trySend(ContainerEvent.TaskCompleted(itemId))
        // Sunucuya yaz
        viewModelScope.launch {
            // Yazma sonucu: tamamlanıyorsa puanlı tamamlama denenir, geri alınıyorsa normal yazma (puan geri alınmaz)
            val result = if (done) {
                // Oturumdaki kullanıcı
                val uid = authRepository.currentUser.filterNotNull().first().uid
                // Tamamla (puan alabiliyorsa puanla)
                completeTask(uid, containerId, itemId)
            } else {
                // Geri al
                containerRepository.setTaskDone(containerId, itemId, done = false)
            }
            // Başarısızsa ekrandaki geçici durumu geri al ve haber ver
            if (result is ContainerResult.Failure) {
                // Bekleyen işlemi unut
                pendingDone.update { it - itemId }
                // Hata mesajı göster
                eventChannel.trySend(ContainerEvent.WriteFailed(result.error))
            }
        }
    }

    // "Geri al"a basılınca görevi tekrar yapılacaklara taşı
    fun onUndoComplete(itemId: String) {
        // Tamamlamayı geri al
        onToggleDone(itemId, done = false)
    }

    // "Görev ekle"ye (veya boş durumdaki bir öneriye) basılınca boş panel aç
    fun onAddTask(prefillTitle: String = "") {
        // Yeni görev paneli
        openNewEditor(ItemType.TASK, prefillTitle)
    }

    // "Not ekle"ye basılınca boş not paneli aç
    fun onAddNote() {
        // Yeni not paneli
        openNewEditor(ItemType.NOTE, "")
    }

    // Ögeye dokunulunca veya menüden "Düzenle" seçilince dolu panel aç
    fun onEditItem(item: ContainerItem) {
        // Düzenleme paneli, ögenin mevcut bilgileriyle
        editor.value = EditorState(
            // Yeni oturum numarası
            session = nextSession(),
            // Düzenlenen öge
            itemId = item.id,
            // Tür
            type = item.type,
            // Mevcut başlık
            initialTitle = item.title,
            // Mevcut içerik
            initialContent = item.content,
            // Mevcut son tarih
            initialDueDate = item.dueDate
        )
    }

    // Yeni öge panelinde görünürlük seçildi (bana özel veya gruba açık)
    fun onEditorVisibilityChanged(visibility: ItemVisibility) {
        // Açık panelin seçimini değiştir
        editor.update { state -> state?.copy(visibility = visibility) }
    }

    // Uzun basma menüsünde "Bana özel yap" veya "Gruba aç": ögenin görünürlüğünü tersine çevirir (sadece kendi ögesi)
    fun onToggleVisibility(item: ContainerItem) {
        // Yeni görünürlük
        val next = if (item.visibility == ItemVisibility.GROUP) ItemVisibility.PRIVATE else ItemVisibility.GROUP
        // Arka planda yaz
        launchWrite { containerRepository.setVisibility(containerId, item.id, next) }
    }

    // Yeni öge panelini açar. Ortak odada görünürlük, bu odada en son seçilen olur (ilk seferde gruba açık).
    private fun openNewEditor(type: ItemType, prefillTitle: String) {
        // Oturum numarası
        val session = nextSession()
        // Kişisel konteynerde görünürlük seçimi yok
        if (isPersonal) {
            // Paneli hemen aç
            editor.value = EditorState(session = session, itemId = null, type = type, initialTitle = prefillTitle)
            // Bitti
            return
        }
        // Ortak odada son seçimi telefondan oku, sonra aç
        viewModelScope.launch {
            // Son seçim
            val visibility = sharedRoomRepository.lastVisibility(containerId)
            // Paneli aç
            editor.value = EditorState(session = session, itemId = null, type = type, initialTitle = prefillTitle, visibility = visibility)
        }
    }

    // Paneldeki yazı değişince çağrılır (gösterilen hata varsa kaldırılır)
    fun onEditorTextChanged() {
        // Hata varsa temizle
        editor.update { state -> if (state?.error != null) state.copy(error = null) else state }
    }

    // Panel kapatılınca çağrılır
    fun onEditorDismiss() {
        // Paneli kapat
        editor.value = null
    }

    // Paneldeki "Ekle" veya "Kaydet"e basılınca çağrılır
    fun onEditorSubmit(title: String, content: String, dueDate: LocalDate?) {
        // Açık panel yoksa bir şey yapma
        val state = editor.value ?: return
        // Bilgileri kontrol et
        when (val validation = validateItemDraft(state.type, title, content, dueDate)) {
            // Başlık boş: buton zaten pasif, bir şey yapma
            ItemDraftValidation.TitleEmpty -> Unit
            // Başlık çok uzun: hatayı göster
            ItemDraftValidation.TitleTooLong -> editor.value = state.copy(error = EditorError.TITLE_TOO_LONG)
            // Not çok uzun: hatayı göster
            ItemDraftValidation.ContentTooLong -> editor.value = state.copy(error = EditorError.CONTENT_TOO_LONG)
            // Geçerli
            is ItemDraftValidation.Valid -> {
                // Yeni öge mi düzenleme mi
                if (state.itemId == null) {
                    // Arka planda ekle
                    launchWrite {
                        // Oturumdaki kullanıcı
                        val uid = authRepository.currentUser.filterNotNull().first().uid
                        // Ögeyi ekle
                        // Ortak odada seçilen görünürlük (kişiselde hep bana özel)
                        val visibility = state.visibility ?: ItemVisibility.PRIVATE
                        // Ortak odada seçim bir sonraki öge için hatırlanır
                        if (state.visibility != null) sharedRoomRepository.rememberVisibility(containerId, visibility)
                        // Ögeyi ekle
                        containerRepository.addItem(containerId, uid, validation.draft.copy(visibility = visibility))
                    }
                } else {
                    // Arka planda güncelle
                    launchWrite { containerRepository.updateItem(containerId, state.itemId, validation.draft) }
                }
                // Kaydedildi, paneli kapat
                editor.value = null
            }
        }
    }

    // Menüden "Sil" seçilince onay penceresini aç
    fun onDeleteRequest(item: ContainerItem) {
        // Onay bekleyen öge
        pendingDelete.value = item
    }

    // Onay penceresinde "Vazgeç"e basılınca
    fun onDeleteDismiss() {
        // Pencereyi kapat
        pendingDelete.value = null
    }

    // Onay penceresinde "Sil"e basılınca
    fun onDeleteConfirmed() {
        // Silinecek öge
        val item = pendingDelete.value ?: return
        // Pencereyi kapat
        pendingDelete.value = null
        // Bu öge için bekleyen tamamlama varsa unut (silinen öge geri gelmesin)
        pendingDone.update { it - item.id }
        // Arka planda sil
        launchWrite { containerRepository.deleteItem(containerId, item.id) }
    }

    // Bir yazma işlemini arka planda çalıştırır, başarısız olursa hata mesajı gösterir.
    // Firestore değişikliği önce telefondaki önbelleğe yazdığı için liste beklemeden güncellenir.
    private fun launchWrite(block: suspend () -> ContainerResult) {
        // Arka planda yürüt
        viewModelScope.launch {
            // Yazma sonucu
            val result = block()
            // Başarısızsa haber ver
            if (result is ContainerResult.Failure) eventChannel.trySend(ContainerEvent.WriteFailed(result.error))
        }
    }

    // Sunucudan gelen listede artık doğru durumda görünen bekleyen işlemleri unutur
    private fun forgetSettledPending(items: List<ContainerItem>) {
        // Durumu listeyle aynı olan bekleyenleri sil
        pendingDone.update { pending ->
            // Bekleyen işlemlerden, listede aynı durumda görünmeyenleri tut
            pending.filterNot { (id, entry) -> items.any { item -> item.id == id && item.done == entry.done } }
        }
    }

    // Bekleyen tamamlama ve geri alma işlemlerini listeye uygular
    private fun applyPending(items: List<ContainerItem>, pending: Map<String, PendingDone>): List<ContainerItem> {
        // Bekleyen yoksa liste olduğu gibi kalır
        if (pending.isEmpty()) return items
        // Kimliğe göre düzenlenebilir harita
        val byId = items.associateByTo(LinkedHashMap()) { it.id }
        // Her bekleyen işlem için
        pending.forEach { (id, entry) ->
            // Listedeki hali, yoksa (sorgular arasında geçiş anında) dokunulduğu andaki hali
            val base = byId[id] ?: entry.item
            // Listedeki durum zaten istenen gibiyse olduğu gibi bırak, değilse bekleyen durumu uygula
            byId[id] = if (base.done == entry.done) {
                // Değişiklik yok
                base
            } else {
                // İstenen durum ve dokunma anı
                base.copy(done = entry.done, doneAtMillis = if (entry.done) entry.atMillis else null)
            }
        }
        // Listeye geri çevir
        return byId.values.toList()
    }

    // Panel için yeni oturum numarası üretir
    private fun nextSession(): Long = ++editorSessionCounter

    // Sunucuya henüz ulaşmamış bir tamamlama veya geri alma
    private data class PendingDone(
        // Dokunulduğu andaki öge
        val item: ContainerItem,
        // İstenen yeni durum
        val done: Boolean,
        // Dokunulduğu an (milisaniye)
        val atMillis: Long
    )

    // Sınıfa ait sabit değerler
    private companion object {
        // Dinleyici kalmadığında akışın kaç milisaniye sonra durdurulacağı
        const val STOP_TIMEOUT_MILLIS = 5_000L

        // "Yaptıklarım" bölümünde kaç günlük görevlerin gösterileceği
        const val DONE_WINDOW_DAYS = 7L
    }
}
