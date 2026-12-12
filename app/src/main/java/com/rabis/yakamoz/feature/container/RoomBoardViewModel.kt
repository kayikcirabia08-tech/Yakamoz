package com.rabis.yakamoz.feature.container

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.rabis.yakamoz.core.board.BoardAlarmSync
import com.rabis.yakamoz.core.navigation.RoomBoardRoute
import com.rabis.yakamoz.domain.model.BoardEvent
import com.rabis.yakamoz.domain.model.BoardLimits
import com.rabis.yakamoz.domain.model.BoardReminder
import com.rabis.yakamoz.domain.model.BoardResult
import com.rabis.yakamoz.domain.model.BoardState
import com.rabis.yakamoz.domain.model.BoardTodo
import com.rabis.yakamoz.domain.model.ContainerIds
import com.rabis.yakamoz.domain.model.Rsvp
import com.rabis.yakamoz.domain.model.SharedRoom
import com.rabis.yakamoz.domain.model.UserProfile
import com.rabis.yakamoz.domain.repository.AuthRepository
import com.rabis.yakamoz.domain.repository.BoardRepository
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
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject

// Ortak panonun ViewModel'i. Ekran açıkken oda, üyelerin profilleri ve panonun dört sorgusu dinlenir; ekran kapanınca
// dinleyiciler 5 saniye sonra kapanır. Dinlenen etkinlik ve hatırlatmalarla telefonun alarmları da (okuma harcamadan) güncellenir.
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class RoomBoardViewModel @Inject constructor(
    // Rotadaki oda kimliği
    savedStateHandle: SavedStateHandle,
    // Oturumdaki kullanıcı
    authRepository: AuthRepository,
    // Oda dokümanı
    sharedRoomRepository: SharedRoomRepository,
    // Üyelerin profilleri
    friendRepository: FriendRepository,
    // Pano
    private val boardRepository: BoardRepository,
    // Alarm senkronu
    private val boardAlarmSync: BoardAlarmSync
) : ViewModel() {

    // Odanın kimliği
    private val roomId: String = savedStateHandle.toRoute<RoomBoardRoute>().roomId

    // Ekranın kendi tuttuğu kısımlar (sekme, paneller)
    private val local = MutableStateFlow(RoomBoardUiState())

    // Tek seferlik olaylar
    private val eventChannel = Channel<BoardScreenEvent>(Channel.BUFFERED)

    // Ekranın dinlediği olaylar
    val events: Flow<BoardScreenEvent> = eventChannel.receiveAsFlow()

    // Oda kapandı mı (olay bir kez gönderilsin)
    private var closed = false

    // Oturumdaki kullanıcının kimliği
    private val uid = authRepository.currentUser.filterNotNull().map { it.uid }.distinctUntilChanged()

    // Oda (kişisel konteynerde pano yoktur)
    private val room: Flow<SharedRoom?> =
        // Kişisel kimlik gelirse hiç dinleme
        if (ContainerIds.isPersonal(roomId)) flowOf(null)
        // Ortak oda
        else uid.flatMapLatest { id -> sharedRoomRepository.observeRoom(roomId).onEach { current -> checkClosed(current, id) } }

    // Üyelerin profilleri (avatarlar için)
    private val profiles: Flow<Map<String, UserProfile>> = room
        // Üye kimlikleri
        .map { current -> current?.memberIds?.sorted().orEmpty() }
        // Değişince yeniden kur
        .distinctUntilChanged()
        // Profilleri dinle
        .flatMapLatest { uids -> if (uids.isEmpty()) flowOf(emptyMap()) else friendRepository.observeProfiles(uids) }
        // İlk anda boş
        .onStart { emit(emptyMap()) }

    // Pano (kişisel kimlikte hiç okunmaz)
    private val board: Flow<BoardState> =
        // Kişisel kimlik
        if (ContainerIds.isPersonal(roomId)) flowOf(BoardState.Failed)
        // Ortak oda: açılış anına göre son 7 gün ve son 24 saat
        else boardRepository.observeBoard(roomId, System.currentTimeMillis())

    // Ekran durumu
    val uiState: StateFlow<RoomBoardUiState> = combine(local, uid, room, profiles, board) { state, id, current, people, content ->
        // Birleştir
        state.copy(myUid = id, room = current, members = people, board = content)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), RoomBoardUiState())

    // Açılışta: dinlenen veriyle telefonun alarmlarını güncel tut
    init {
        // Oda, kullanıcı ve pano birlikte
        combine(uid, room, board) { id, current, content -> Triple(id, current, content) }
            // Hazır olanlar
            .onEach { (id, current, content) ->
                // Oda ve pano hazır değilse bekle
                if (current == null || current.deleted || content !is BoardState.Ready) return@onEach
                // Alarmları bu veriyle yeniden hesapla (okuma yok)
                boardAlarmSync.applyRoom(id, current, content.content.events, content.content.reminders)
            }
            // ViewModel yaşadıkça
            .launchIn(viewModelScope)
    }

    // Oda silindiyse veya kullanıcı artık üye değilse ekranı kapat
    private fun checkClosed(current: SharedRoom?, myUid: String) {
        // Zaten kapandıysa
        if (closed) return
        // Oda yok, silinmiş veya üye değilim
        val gone = current == null || current.deleted || myUid !in current.memberIds
        // Gittiyse
        if (gone) {
            // Bir kez
            closed = true
            // Bildir
            eventChannel.trySend(BoardScreenEvent.Closed)
        }
    }

    // Sekme seçildi
    fun onTabSelected(tab: BoardTab) = local.update { it.copy(tab = tab) }

    // Ekleme veya düzenleme paneli açıldı
    fun onEditorOpen(editor: BoardEditor) = local.update { it.copy(editor = editor) }

    // Panel kapandı
    fun onEditorDismiss() = local.update { it.copy(editor = null) }

    // Silme onayı istendi
    fun onDeleteRequest(deletion: BoardDeletion) = local.update { it.copy(deletion = deletion) }

    // Silme onayı kapandı
    fun onDeleteDismiss() = local.update { it.copy(deletion = null) }

    // O anki pano içeriği (yoksa null)
    private fun content() = (uiState.value.board as? BoardState.Ready)?.content

    // Görev kaydet (yeni veya düzenleme)
    fun onTodoSave(todo: BoardTodo?, title: String) = run {
        // Yeni görevde sınır: en fazla 50 açık görev
        if (todo == null && (content()?.openTodos?.size ?: 0) >= BoardLimits.MAX_OPEN_TODOS) return@run report(BoardResult.LIMIT)
        // Paneli kapat
        onEditorDismiss()
        // Yaz
        launchResult {
            // Yeni veya düzenleme
            if (todo == null) boardRepository.addTodo(uid.first(), roomId, title.trim()) else boardRepository.editTodo(roomId, todo.id, title.trim())
        }
    }

    // Görev tamamla
    fun onTodoComplete(todo: BoardTodo) {
        // Arka planda
        viewModelScope.launch {
            // Tamamla (şartlar tutuyorsa puanlı)
            val completion = boardRepository.completeTodo(uid.first(), roomId, todo)
            // Puan kazanıldıysa kutla, değilse sonucu bildir
            eventChannel.trySend(if (completion.rewarded) BoardScreenEvent.Rewarded else BoardScreenEvent.Result(completion.result))
        }
    }

    // Görevi geri al
    fun onTodoUndo(todo: BoardTodo) = launchResult { boardRepository.undoTodo(uid.first(), roomId, todo.id) }

    // Etkinlik kaydet (yeni veya düzenleme)
    fun onEventSave(event: BoardEvent?, draft: EventDraft) = run {
        // Yeni etkinlikte sınır: en fazla 20
        if (event == null && (content()?.events?.size ?: 0) >= BoardLimits.MAX_EVENTS) return@run report(BoardResult.LIMIT)
        // Başlangıç anı (telefonun saat dilimine göre)
        val startsAt = LocalDateTime.of(draft.date, draft.time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        // Paneli kapat
        onEditorDismiss()
        // Yaz
        launchResult {
            // Yeni
            if (event == null) boardRepository.addEvent(uid.first(), roomId, draft.title.trim(), draft.place.trim(), draft.note.trim(), startsAt)
            // Düzenleme
            else boardRepository.editEvent(roomId, event.id, draft.title.trim(), draft.place.trim(), draft.note.trim(), startsAt)
        }
    }

    // Katılım cevabı
    fun onRsvp(event: BoardEvent, rsvp: Rsvp) = launchResult { boardRepository.setRsvp(uid.first(), roomId, event.id, rsvp) }

    // Hatırlatma kaydet (yeni veya düzenleme)
    fun onReminderSave(reminder: BoardReminder?, text: String, date: java.time.LocalDate?) = run {
        // Yeni hatırlatmada sınır: en fazla 30
        if (reminder == null && (content()?.reminders?.size ?: 0) >= BoardLimits.MAX_REMINDERS) return@run report(BoardResult.LIMIT)
        // Paneli kapat
        onEditorDismiss()
        // Yaz
        launchResult {
            // Yeni veya düzenleme
            if (reminder == null) boardRepository.addReminder(uid.first(), roomId, text.trim(), date)
            // Düzenleme
            else boardRepository.editReminder(roomId, reminder.id, text.trim(), date)
        }
    }

    // Silme onaylandı
    fun onDeleteConfirm() {
        // Onay bekleyen öge
        val deletion = local.value.deletion ?: return
        // Onayı kapat
        onDeleteDismiss()
        // Sil
        launchResult {
            // Türe göre
            when (deletion) {
                // Görev
                is BoardDeletion.Todo -> boardRepository.deleteTodo(roomId, deletion.todo.id)
                // Etkinlik
                is BoardDeletion.Event -> boardRepository.deleteEvent(roomId, deletion.event.id)
                // Hatırlatma
                is BoardDeletion.Reminder -> boardRepository.deleteReminder(roomId, deletion.reminder.id)
            }
        }
    }

    // Bir işlemi çalıştırıp sonucunu ekrana bildirir
    private fun launchResult(block: suspend () -> BoardResult) {
        // Arka planda
        viewModelScope.launch { report(block()) }
    }

    // Sonucu bildirir
    private fun report(result: BoardResult) {
        // Olay
        eventChannel.trySend(BoardScreenEvent.Result(result))
    }

    // Sabitler
    private companion object {
        // Ekran kapanınca dinleyicilerin kapanmadan önce bekleyeceği süre
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
