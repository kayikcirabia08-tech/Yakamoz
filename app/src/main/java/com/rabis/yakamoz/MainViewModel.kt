package com.rabis.yakamoz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rabis.yakamoz.domain.model.AppTheme
import com.rabis.yakamoz.domain.repository.AuthRepository
import com.rabis.yakamoz.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

// MainActivity'nin ViewModel'i. Uygulama genelindeki temayı ve oturum durumunu yayar.
@HiltViewModel
class MainViewModel @Inject constructor(
    // Yerel ayarları (tema) okuyan repository
    settingsRepository: SettingsRepository,
    // Oturum durumunu okuyan repository
    authRepository: AuthRepository
) : ViewModel() {

    // Seçili tema. Kayıt diskten okunana kadar null olur, böylece ekran yanlış temayla çizilmez.
    val appTheme: StateFlow<AppTheme?> = settingsRepository.selectedTheme
        // Akışı her zaman son değeri olan bir StateFlow'a çevir
        .stateIn(
            // ViewModel kapanınca dinleme de otomatik durur
            scope = viewModelScope,
            // Ekran 5 saniyeden uzun süre dinlemezse durdur (ekran döndürmede yeniden başlatmaz)
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            // İlk değer: henüz okunmadı
            initialValue = null
        )

    // Oturum durumu. Firebase ilk bilgiyi verene kadar Loading olur.
    val sessionState: StateFlow<SessionState> = authRepository.currentUser
        // Kullanıcı varsa SignedIn, yoksa SignedOut
        .map { user -> if (user != null) SessionState.SignedIn else SessionState.SignedOut }
        // Akışı her zaman son değeri olan bir StateFlow'a çevir
        .stateIn(
            // ViewModel kapanınca dinleme de otomatik durur
            scope = viewModelScope,
            // Ekran 5 saniyeden uzun süre dinlemezse durdur
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            // İlk değer: henüz bilinmiyor
            initialValue = SessionState.Loading
        )

    // ViewModel oluşturulduğunda bir kez çalışır
    init {
        // Bir kullanıcı oturum açtığında e-postasını "son giriş yapılan e-posta" olarak kaydet.
        // Bu iş giriş ekranında değil burada yapılır, çünkü giriş başarılı olunca giriş ekranı
        // (ve ViewModel'i) hemen kapanır ve kayıt yarıda kesilebilir. MainViewModel ise uygulama boyunca yaşar.
        authRepository.currentUser
            // Oturum açmış kullanıcıların sadece e-postasını al (oturum yoksa veya e-posta yoksa atla)
            .mapNotNull { user -> user?.email }
            // Aynı e-posta tekrar gelirse bir daha yazma
            .distinctUntilChanged()
            // Her yeni e-postayı DataStore'a kaydet
            .onEach { email -> settingsRepository.setLastSignedInEmail(email) }
            // Akışı ViewModel yaşadığı sürece dinle
            .launchIn(viewModelScope)
    }

    // Sınıfa ait sabit değerler
    private companion object {
        // Dinleyici kalmadığında akışın kaç milisaniye sonra durdurulacağı
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
