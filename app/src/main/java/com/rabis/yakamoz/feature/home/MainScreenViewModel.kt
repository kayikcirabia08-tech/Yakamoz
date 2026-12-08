package com.rabis.yakamoz.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rabis.yakamoz.domain.model.AvatarMood
import com.rabis.yakamoz.domain.model.avatarMood
import com.rabis.yakamoz.domain.repository.AuthRepository
import com.rabis.yakamoz.domain.repository.FocusRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

// Alt navigasyonlu ana iskeletin ViewModel'i.
// Şimdilik tek görevi, Profil ikonunda "e-posta doğrulanmadı" noktasının gösterilip gösterilmeyeceğini söylemek.
// Bilgi Firebase Auth'tan gelir, Firestore okuması yapılmaz.
@HiltViewModel
class MainScreenViewModel @Inject constructor(
    // Oturumdaki kullanıcının bilgisi için repository
    authRepository: AuthRepository,
    // Odak sayacı (avatarın hali için)
    focusRepository: FocusRepository
) : ViewModel() {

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
