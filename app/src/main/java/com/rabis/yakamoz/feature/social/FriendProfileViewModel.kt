package com.rabis.yakamoz.feature.social

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.navigation.FriendProfileRoute
import com.rabis.yakamoz.domain.model.NudgeMessage
import com.rabis.yakamoz.domain.model.NudgeResult
import com.rabis.yakamoz.domain.model.UserProfile
import com.rabis.yakamoz.domain.repository.AuthRepository
import com.rabis.yakamoz.domain.repository.FriendRepository
import com.rabis.yakamoz.domain.repository.NudgeRepository
import com.rabis.yakamoz.domain.repository.SocialPreferencesRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

// Arkadaş profili ekranının durumu
data class FriendProfileUiState(
    // Profil henüz gelmedi
    val loading: Boolean = true,
    // Arkadaşın profili (okunamadıysa null)
    val profile: UserProfile? = null,
    // Dürtme veya silme sürüyor
    val busy: Boolean = false,
    // Bu arkadaşın dürtmeleri sessize alındı mı (telefonda tutulur)
    val muted: Boolean = false
)

// Arkadaş profili ekranının ViewModel'i. Sadece bu kişinin profil dokümanını dinler (tek okuma, değişince bir okuma daha).
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FriendProfileViewModel @Inject constructor(
    // Rotadaki değerler (arkadaşın kimliği)
    savedStateHandle: SavedStateHandle,
    // Oturumdaki kullanıcı
    private val authRepository: AuthRepository,
    // Arkadaşlık işlemleri
    private val friendRepository: FriendRepository,
    // Dürtmeler
    private val nudgeRepository: NudgeRepository,
    // Sessize alınan arkadaşlar (telefonda)
    private val socialPreferences: SocialPreferencesRepository
) : ViewModel() {

    // Arkadaşın kimliği
    val friendUid: String = savedStateHandle.toRoute<FriendProfileRoute>().uid

    // İşlem sürüyor mu
    private val busy = MutableStateFlow(false)

    // Bilgi mesajları
    private val messageChannel = Channel<SocialMessage>(Channel.BUFFERED)

    // Mesaj akışı (ekran dinler)
    val messages: Flow<SocialMessage> = messageChannel.receiveAsFlow()

    // Arkadaşlıktan çıkarılınca ekran kapansın diye tek seferlik olay
    private val closeChannel = Channel<Unit>(Channel.CONFLATED)

    // Kapatma olayı (ekran dinler)
    val closeEvents: Flow<Unit> = closeChannel.receiveAsFlow()

    // Ekran durumu
    val uiState: StateFlow<FriendProfileUiState> = combine(
        // Arkadaşın profili
        friendRepository.observeProfiles(listOf(friendUid))
            // Bu kişinin profili (yoksa null)
            .map<Map<String, UserProfile>, UserProfile?> { it[friendUid] }
            // Okunamazsa boş
            .catch { emit(null) },
        // İşlem durumu
        busy,
        // Sessize alınmış mı (oturumdaki kullanıcının listesinde)
        authRepository.currentUser.map { it?.uid }.distinctUntilChanged().flatMapLatest { uid ->
            // Oturum yoksa sessiz değil
            if (uid == null) flowOf(false) else socialPreferences.mutedUids(uid).map { friendUid in it }
        }
    ) { profile, isBusy, isMuted ->
        // Hazır profil
        FriendProfileUiState(loading = false, profile = profile, busy = isBusy, muted = isMuted)
    }
        // StateFlow'a çevir; ekran 5 saniyeden uzun görünmezse dinleyici kapanır
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), FriendProfileUiState())

    // Dürtme gönder. onResult: sonuç gelince (panel "Gönderildi" efektini sadece başarıda gösterir)
    fun onNudge(myNick: String, message: NudgeMessage, onResult: (NudgeResult) -> Unit = {}) {
        // Zaten sürüyorsa gönderme (panel kapansın)
        if (busy.value) return onResult(NudgeResult.FAILED)
        // Arka planda gönder
        viewModelScope.launch {
            // Oturumdaki kullanıcı, yoksa dur
            val uid = authRepository.currentUser.first()?.uid ?: return@launch
            // Meşgul
            busy.value = true
            // Gönder
            val result = nudgeRepository.send(fromUid = uid, fromNick = myNick, toUid = friendUid, message = message)
            // Bitti
            busy.value = false
            // Panele bildir
            onResult(result)
            // Sonucu söyle
            messageChannel.send(SocialMessage(result.messageRes()))
        }
    }

    // Dürtmeleri sessize al veya sesini aç (sadece bu telefonda; karşı taraf bilmez)
    fun onToggleMute() {
        // Arka planda yaz
        viewModelScope.launch {
            // Oturumdaki kullanıcı, yoksa dur
            val uid = authRepository.currentUser.first()?.uid ?: return@launch
            // Tersine çevir
            socialPreferences.setMuted(uid, friendUid, muted = !uiState.value.muted)
        }
    }

    // Arkadaşlıktan çıkar (onaylandıktan sonra)
    fun onRemove() {
        // Zaten sürüyorsa bir şey yapma
        if (busy.value) return
        // Arka planda sil
        viewModelScope.launch {
            // Oturumdaki kullanıcı, yoksa dur
            val uid = authRepository.currentUser.first()?.uid ?: return@launch
            // Meşgul
            busy.value = true
            // Sil
            val ok = friendRepository.remove(uid, friendUid)
            // Bitti
            busy.value = false
            // Başarılıysa ekranı kapat, değilse söyle
            if (ok) closeChannel.send(Unit) else messageChannel.send(SocialMessage(R.string.friends_action_failed))
        }
    }

    // Sınıfa ait sabit değerler
    private companion object {
        // Dinleyici kalmadığında akışın kaç milisaniye sonra durdurulacağı
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
