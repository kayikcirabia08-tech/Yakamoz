package com.rabis.yakamoz.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rabis.yakamoz.domain.model.AppTheme
import com.rabis.yakamoz.domain.repository.AuthRepository
import com.rabis.yakamoz.domain.repository.SettingsRepository
import com.rabis.yakamoz.domain.repository.SocialPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

// Profil sekmesinin ViewModel'i: e-posta bilgisi, tema seçimi ve çıkış.
// Firestore okuması yapmaz. E-posta Firebase Auth'tan, tema telefondaki DataStore'dan gelir.
@HiltViewModel
class ProfileViewModel @Inject constructor(
    // Oturum bilgisi ve çıkış için repository
    private val authRepository: AuthRepository,
    // Tema seçimini okuyup yazmak için repository
    private val settingsRepository: SettingsRepository,
    // Dürtme ve istek bildirimi tercihleri (telefonda)
    private val socialPreferences: SocialPreferencesRepository
) : ViewModel() {

    // Kullanıcı ve tema akışlarını birleştirip tek bir ekran durumu üret
    val uiState: StateFlow<ProfileUiState> = combine(
        // Oturumdaki kullanıcı
        authRepository.currentUser,
        // Seçili tema
        settingsRepository.selectedTheme,
        // Dürtme bildirimi tercihi
        socialPreferences.nudgeNotificationsEnabled,
        // İstek bildirimi tercihi
        socialPreferences.requestNotificationsEnabled
    ) { user, theme, nudges, requests ->
        // İki bilgiden ekran durumunu oluştur
        ProfileUiState(
            // Kullanıcının e-postası
            email = user?.email,
            // Kullanıcı yoksa kartı gösterme diye true kabul et
            isEmailVerified = user?.isEmailVerified ?: true,
            // Seçili tema
            selectedTheme = theme,
            // Dürtme bildirimleri
            notifyNudges = nudges,
            // İstek bildirimleri
            notifyRequests = requests
        )
    }.stateIn(
        // ViewModel kapanınca dinleme de durur
        scope = viewModelScope,
        // Ekran 5 saniyeden uzun süre dinlemezse durdur
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        // İlk değer: boş durum
        initialValue = ProfileUiState()
    )

    // Tema seçicide bir temaya basılınca çağrılır
    fun onThemeSelected(theme: AppTheme) {
        // Diske yazma işini arka planda yürüt
        viewModelScope.launch {
            // Temayı kaydet, uygulama kendiliğinden yeni temayla çizilir
            settingsRepository.setTheme(theme)
        }
    }

    // Dürtme bildirimi anahtarı değişti
    fun onNotifyNudgesChange(enabled: Boolean) {
        // Diske yaz
        viewModelScope.launch { socialPreferences.setNudgeNotificationsEnabled(enabled) }
    }

    // İstek bildirimi anahtarı değişti
    fun onNotifyRequestsChange(enabled: Boolean) {
        // Diske yaz
        viewModelScope.launch { socialPreferences.setRequestNotificationsEnabled(enabled) }
    }

    // Çıkış onay penceresinde "Çıkış yap"a basılınca çağrılır
    fun onSignOutConfirmed() {
        // Oturumu kapat, ekran kendiliğinden giriş ekranına döner
        authRepository.signOut()
    }

    // Sınıfa ait sabit değerler
    private companion object {
        // Dinleyici kalmadığında akışın kaç milisaniye sonra durdurulacağı
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
