package com.rabis.yakamoz.feature.focus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rabis.yakamoz.domain.model.ClockReading
import com.rabis.yakamoz.domain.model.ContainerIds
import com.rabis.yakamoz.domain.model.FocusPhase
import com.rabis.yakamoz.domain.model.FocusSettings
import com.rabis.yakamoz.domain.model.FocusTask
import com.rabis.yakamoz.domain.model.ItemType
import com.rabis.yakamoz.domain.repository.AuthRepository
import com.rabis.yakamoz.domain.repository.ContainerRepository
import com.rabis.yakamoz.domain.repository.FocusRepository
import com.rabis.yakamoz.domain.repository.SharedRoomRepository
import kotlinx.coroutines.flow.flow
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

// Odak ekranının ViewModel'i. Sayacın tüm işleri FocusRepository'dedir; burası sadece ekranın
// butonlarını repository'ye iletir ve ekranın ihtiyaç duyduğu verileri tek bir durumda birleştirir.
// Firestore okuması yoktur: görev listesi telefondaki önbellekten gelir.
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FocusViewModel @Inject constructor(
    // Sayacın sahibi
    private val focusRepository: FocusRepository,
    // Oturumdaki kullanıcının kimliği için
    authRepository: AuthRepository,
    // Görevleri önbellekten okumak için
    containerRepository: ContainerRepository,
    // Ortak odaların listesi (önbellekten)
    sharedRoomRepository: SharedRoomRepository
) : ViewModel() {

    // Kişisel konteynerdeki ve ortak odalardaki kendi yapılmamış görevlerim (son tarihi yakın olan önce).
    // Odaların listesi ve görevler sadece önbellekten okunur, okuma maliyeti yoktur.
    private val tasks: Flow<List<FocusTask>> = authRepository.currentUser
        // Oturumdaki kullanıcının kimliği
        .filterNotNull().map { user -> user.uid }.distinctUntilChanged()
        // Her konteynerin görevlerini önbellekten dinle
        .flatMapLatest { uid ->
            // Önce ortak odaların listesi (önbellekte ne varsa)
            flow { emit(sharedRoomRepository.roomsFromCache(uid)) }.flatMapLatest { rooms ->
                // Kişisel konteyner (oda adı yok)
                val personal = containerRepository.observeOwnTasksFromCache(ContainerIds.personal(uid), uid)
                    // Görevlere oda adı yok
                    .map { items -> items.map { it to null as String? } }
                // Her ortak oda (silinmemiş)
                val shared = rooms.filterNot { it.deleted }.map { room ->
                    // Odadaki kendi görevlerim, oda adıyla
                    containerRepository.observeOwnTasksFromCache(room.id, uid).map { items -> items.map { it to room.name } }
                }
                // Hepsini birleştir
                combine(listOf(personal) + shared) { lists -> lists.toList().flatten() }
            }
        }
        // Sadece yapılmamış görevler, sıralı
        .map { pairs ->
            // Görevleri seç
            pairs.filter { (item, _) -> item.type == ItemType.TASK && !item.done }
                // Son tarihi olanlar önce, en yakın tarih en üstte; sonra eklenme sırası
                .sortedWith(compareBy(nullsLast()) { (item, _) -> item.dueDate })
                // Sayacın görev modeline çevir
                .map { (item, roomName) -> FocusTask(id = item.id, title = item.title, roomName = roomName) }
        }
        // Önbellek gelene kadar boş liste
        .onStart { emit(emptyList()) }

    // Ekranın durumu
    val uiState: StateFlow<FocusUiState> = combine(
        // Sayaç
        focusRepository.timer,
        // Süre seçimi
        focusRepository.settings,
        // Görevler
        tasks,
        // Bildirim izni soruldu mu
        focusRepository.notificationPermissionAsked,
        // Tam vaktinde alarm açıklaması kapatıldı mı
        focusRepository.exactAlarmNoticeDismissed
    ) { timer, settings, taskList, asked, dismissed ->
        // Tek durumda birleştir
        FocusUiState(
            // Sayaç
            timer = timer,
            // Süre seçimi
            settings = settings,
            // Görevler
            tasks = taskList,
            // İzin soruldu mu
            notificationPermissionAsked = asked,
            // Açıklama kapatıldı mı
            exactAlarmNoticeDismissed = dismissed,
            // Kayıt okundu
            loaded = true
        )
    }.combine(focusRepository.pointsFeedback) { state, feedback ->
        // Puan bilgisini ekle
        state.copy(pointsFeedback = feedback)
    }.stateIn(
        // ViewModel kapanınca dinleme de durur
        scope = viewModelScope,
        // Ekran 5 saniyeden uzun süre dinlemezse durdur
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        // İlk değer: henüz okunmadı
        initialValue = FocusUiState()
    )

    // Şu anın saat okuması (ekran kalan süreyi bununla hesaplar)
    fun now(): ClockReading = focusRepository.now()

    // "Başlat" (odak veya mola)
    fun onStart() = launch { focusRepository.start() }

    // "Duraklat"
    fun onPause() = launch { focusRepository.pause() }

    // "Devam et"
    fun onResume() = launch { focusRepository.resume() }

    // Onaylanan "Bitir"
    fun onFinishConfirmed() = launch { focusRepository.finish() }

    // "Molayı atla"
    fun onSkipBreak() = launch { focusRepository.skipBreak() }

    // Uzun mola yerine "Kısa mola al"
    fun onChooseShortBreak() = launch { focusRepository.chooseBreak(FocusPhase.SHORT_BREAK) }

    // "Çalıştın mı?" cevabı
    fun onReportAnswered(worked: Boolean) = launch { focusRepository.answerReport(worked) }

    // Görev seçimi (null: görevsiz)
    fun onTaskSelected(task: FocusTask?) = launch { focusRepository.selectTask(task) }

    // Süre seçimi
    fun onSettingsChanged(settings: FocusSettings) = launch { focusRepository.saveSettings(settings) }

    // Bildirim izni soruldu
    fun onNotificationPermissionAsked() = launch { focusRepository.markNotificationPermissionAsked() }

    // Tam vaktinde alarm açıklaması kapatıldı (veya ayarlar açıldı)
    fun onExactAlarmNoticeDismissed() = launch { focusRepository.dismissExactAlarmNotice() }

    // Puan rozeti gösterildi
    fun onPointsFeedbackShown(id: Long) = focusRepository.consumePointsFeedback(id)

    // Ekran öne geldi: süre dolduysa tamamla, izin değiştiyse alarmı yeniden kur
    fun onScreenResumed() = launch { focusRepository.onAppForeground() }

    // ViewModel kapsamında kısa iş başlatan yardımcı
    private fun launch(block: suspend () -> Unit) {
        // İşi başlat
        viewModelScope.launch { block() }
    }

    // Sınıfa ait sabit değerler
    private companion object {
        // Dinleyici kalmadığında akışın kaç milisaniye sonra durdurulacağı
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
