package com.rabis.yakamoz.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rabis.yakamoz.domain.model.AuthError
import com.rabis.yakamoz.domain.model.AuthResult
import com.rabis.yakamoz.domain.model.EmailValidationResult
import com.rabis.yakamoz.domain.model.PasswordValidationResult
import com.rabis.yakamoz.domain.repository.AuthRepository
import com.rabis.yakamoz.domain.usecase.ValidateEmailUseCase
import com.rabis.yakamoz.domain.usecase.ValidatePasswordUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// Kayıt ekranının mantığını yöneten ViewModel.
// Kayıt başarılı olunca Firebase oturumu açar ve ana ekran kendiliğinden görünür.
@HiltViewModel
class RegisterViewModel @Inject constructor(
    // Kayıt işlemi için repository
    private val authRepository: AuthRepository,
    // E-posta biçimi kontrolü
    private val validateEmail: ValidateEmailUseCase,
    // Şifre kontrolü (en az 8 karakter)
    private val validatePassword: ValidatePasswordUseCase
) : ViewModel() {

    // Ekran durumunun değiştirilebilen iç kopyası
    private val _uiState = MutableStateFlow(RegisterUiState())

    // Ekranın okuduğu, dışarıdan değiştirilemeyen durum
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    // E-posta alanı değişince çağrılır
    fun onEmailChange(email: String) {
        // Yeni yazıyı kaydet, eski hataları temizle
        _uiState.update { it.copy(email = email, emailError = null, authError = null) }
    }

    // Şifre alanı değişince çağrılır
    fun onPasswordChange(password: String) {
        // Yeni yazıyı kaydet, eski hataları temizle
        _uiState.update { it.copy(password = password, passwordError = null, authError = null) }
    }

    // "Göster/Gizle" düğmesine basılınca çağrılır
    fun onTogglePasswordVisibility() {
        // Şifre görünürlüğünü tersine çevir
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    // "Kayıt ol" butonuna basılınca çağrılır
    fun onRegisterClick() {
        // Güncel durumu al
        val state = _uiState.value
        // Zaten bir istek sürüyorsa ikinci kez gönderme
        if (state.isBusy) return
        // E-postanın baştaki ve sondaki boşluklarını temizle
        val email = state.email.trim()
        // E-posta hatası (geçerliyse null)
        val emailError = validateEmail(email).takeIf { it != EmailValidationResult.VALID }
        // Şifre hatası: boş veya 8 karakterden kısa (geçerliyse null)
        val passwordError = validatePassword(state.password).takeIf { it != PasswordValidationResult.VALID }
        // Alanlardan biri hatalıysa
        if (emailError != null || passwordError != null) {
            // Hataları alanların altında göster ve Firebase'e istek gönderme
            _uiState.update { it.copy(emailError = emailError, passwordError = passwordError) }
            // Fonksiyondan çık
            return
        }
        // Yükleniyor durumuna geç, eski genel hatayı temizle
        _uiState.update { it.copy(isLoading = true, authError = null) }
        // Kayıt isteğini arka planda gönder
        viewModelScope.launch {
            // Firebase üzerinden hesap oluştur (doğrulama e-postası da gönderilir)
            val result = authRepository.register(email, state.password)
            // Kayıt başarısız olduysa
            if (result is AuthResult.Failure) {
                // Yüklemeyi bitir ve genel hata mesajını göster
                _uiState.update { it.copy(isLoading = false, authError = result.error) }
            }
            // Başarılıysa bir şey yapma: Firebase oturum açar ve ana ekran kendiliğinden görünür
        }
    }

    // "Google ile devam et" butonuna basılınca, pencere açılmadan önce çağrılır.
    // Pencerenin açılıp açılmayacağını döndürür (başka bir işlem sürüyorsa açılmaz).
    fun onGoogleSignInStarted(): Boolean {
        // Başka bir işlem sürüyorsa yeni pencere açma
        if (_uiState.value.isBusy) return false
        // Google yükleniyor durumuna geç, eski genel hatayı temizle
        _uiState.update { it.copy(isGoogleLoading = true, authError = null) }
        // Pencere açılabilir
        return true
    }

    // Google hesap penceresi kapanınca sonucu işler
    fun onGoogleCredentialResult(result: GoogleCredentialResult) {
        // Sonucun türüne göre davran
        when (result) {
            // Hesap seçildi: jetonla Firebase'e giriş yap
            is GoogleCredentialResult.Success -> viewModelScope.launch {
                // Firebase üzerinden Google ile giriş yap (ilk girişte hesap otomatik oluşur)
                val signInResult = authRepository.signInWithGoogle(result.idToken)
                // Giriş başarısız olduysa
                if (signInResult is AuthResult.Failure) {
                    // Yüklemeyi bitir ve hatayı göster
                    _uiState.update { it.copy(isGoogleLoading = false, authError = signInResult.error) }
                }
                // Başarılıysa bir şey yapma: oturum akışı değişir ve ana ekran kendiliğinden açılır
            }
            // Kullanıcı pencereyi kapattı: sessizce yüklemeyi bitir
            GoogleCredentialResult.Cancelled -> _uiState.update { it.copy(isGoogleLoading = false) }
            // Telefonda Google hesabı yok: açıklayıcı mesaj göster
            GoogleCredentialResult.NoAccount -> _uiState.update {
                // Yüklemeyi bitir ve hesap bulunamadı mesajını göster
                it.copy(isGoogleLoading = false, authError = AuthError.GOOGLE_ACCOUNT_NOT_FOUND)
            }
            // Beklenmeyen hata: genel mesaj göster
            GoogleCredentialResult.Failed -> _uiState.update {
                // Yüklemeyi bitir ve genel hata mesajını göster
                it.copy(isGoogleLoading = false, authError = AuthError.UNKNOWN)
            }
        }
    }
}
