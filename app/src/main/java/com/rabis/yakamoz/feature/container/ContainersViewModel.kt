package com.rabis.yakamoz.feature.container

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rabis.yakamoz.domain.model.ContainerIds
import com.rabis.yakamoz.domain.model.PersonalSpaceSummary
import com.rabis.yakamoz.domain.repository.AuthRepository
import com.rabis.yakamoz.domain.repository.ContainerRepository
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
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ContainersViewModel @Inject constructor(
    // Oturumdaki kullanıcının kimliği için
    private val authRepository: AuthRepository,
    // Kişisel konteyneri hazırlamak ve görevleri önbellekten okumak için
    private val containerRepository: ContainerRepository,
    // Bugünkü ilerlemeyi hesaplayan kural
    private val calculateTodayProgress: CalculateTodayProgressUseCase,
    // Sıradaki görevi seçen kural
    private val findNextTask: FindNextTaskUseCase
) : ViewModel() {

    // Bugünün tarihi. Sekme her gösterildiğinde yenilenir (gün değiştiyse halka sıfırlansın).
    private val today = MutableStateFlow(LocalDate.now())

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
