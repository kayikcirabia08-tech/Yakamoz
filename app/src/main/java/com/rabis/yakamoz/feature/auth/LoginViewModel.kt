package com.rabis.yakamoz.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rabis.yakamoz.domain.model.AuthError
import com.rabis.yakamoz.domain.model.AuthResult
import com.rabis.yakamoz.domain.model.EmailValidationResult
import com.rabis.yakamoz.domain.model.PasswordValidationResult
import com.rabis.yakamoz.domain.repository.AuthRepository
import com.rabis.yakamoz.domain.repository.SettingsRepository
import com.rabis.yakamoz.domain.usecase.ValidateEmailUseCase
import com.rabis.yakamoz.domain.usecase.ValidatePasswordUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// Giriş ekranının mantığını yöneten ViewModel.
// Giriş başarılı olunca başka ekrana kendisi geçmez, oturum akışı değişince ana ekran kendiliğinden açılır.
@HiltViewModel
class LoginViewModel @Inject constructor(
    // Giriş ve şifre sıfırlama işlemleri için repository
    private val authRepository: AuthRepository,
    // E-posta biçimi kontrolü
    private val validateEmail: ValidateEmailUseCase,
    // Şifre kontrolü
    private val validatePassword: ValidatePasswordUseCase,
    // Son giriş yapılan e-postayı okumak için yerel ayarlar
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    // Ekran durumunun değiştirilebilen iç kopyası
    private val _uiState = MutableStateFlow(LoginUiState())

    // Ekranın okuduğu, dışarıdan değiştirilemeyen durum
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    // ViewModel oluşturulduğunda bir kez çalışır
    init {
        // Son giriş yapılan e-postayı arka planda oku
        viewModelScope.launch {
            // DataStore'dan kayıtlı e-postanın ilk değerini al
            val savedEmail = settingsRepository.lastSignedInEmail.first()
            // Kayıtlı bir e-posta varsa
            if (!savedEmail.isNullOrBlank()) {
                // Kullanıcı bu arada bir şey yazmadıysa e-posta alanını doldur
                _uiState.update { state -> if (state.email.isEmpty()) state.copy(email = savedEmail) else state }
            }
        }
    }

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

    // "Giriş yap" butonuna basılınca çağrılır
    fun onSignInClick() {
        // Güncel durumu al
        val state = _uiState.value
        // Zaten bir istek sürüyorsa ikinci kez gönderme
        if (state.isBusy) return
        // E-postanın baştaki ve sondaki boşluklarını temizle
        val email = state.email.trim()
        // E-posta hatası (geçerliyse null)
        val emailError = validateEmail(email).takeIf { it != EmailValidationResult.VALID }
        // Girişte sadece boş şifre engellenir. 8 karakter kuralı yeni şifreler içindir, kayıtta kontrol edilir.
        val passwordError = validatePassword(state.password).takeIf { it == PasswordValidationResult.EMPTY }
        // Alanlardan biri hatalıysa
        if (emailError != null || passwordError != null) {
            // Hataları alanların altında göster ve Firebase'e istek gönderme
            _uiState.update { it.copy(emailError = emailError, passwordError = passwordError) }
            // Fonksiyondan çık
            return
        }
        // Yükleniyor durumuna geç, eski genel hatayı temizle
        _uiState.update { it.copy(isLoading = true, authError = null) }
        // Giriş isteğini arka planda gönder
        viewModelScope.launch {
            // Firebase üzerinden giriş yap
            val result = authRepository.signIn(email, state.password)
            // Giriş başarısız olduysa
            if (result is AuthResult.Failure) {
                // Yüklemeyi bitir ve genel hata mesajını göster
                _uiState.update { it.copy(isLoading = false, authError = result.error) }
            }
            // Başarılıysa bir şey yapma: oturum akışı değişir ve ekran kendiliğinden ana ekrana döner
        }
    }

    // "Şifremi unuttum" bağlantısına basılınca çağrılır
    fun onForgotPasswordClick() {
        // Diyaloğu, giriş ekranındaki e-posta önceden yazılmış şekilde aç
        _uiState.update { it.copy(resetDialog = PasswordResetDialogState(email = it.email.trim())) }
    }

    // Diyalogdaki e-posta alanı değişince çağrılır
    fun onResetEmailChange(email: String) {
        // Diyalog açıksa yeni yazıyı kaydet ve eski hataları temizle
        _uiState.update { state ->
            // Diyalog durumunu güncelle (kapalıysa null kalır)
            state.copy(resetDialog = state.resetDialog?.copy(email = email, emailError = null, authError = null))
        }
    }

    // Diyalogdaki "Gönder" butonuna basılınca çağrılır
    fun onSendResetClick() {
        // Diyalog kapalıysa bir şey yapma
        val dialog = _uiState.value.resetDialog ?: return
        // Zaten gönderiliyorsa ikinci kez gönderme
        if (dialog.isSending) return
        // E-postanın baştaki ve sondaki boşluklarını temizle
        val email = dialog.email.trim()
        // E-posta biçimini kontrol et (geçerliyse null)
        val emailError = validateEmail(email).takeIf { it != EmailValidationResult.VALID }
        // E-posta hatalıysa
        if (emailError != null) {
            // Hatayı diyalogdaki alanın altında göster
            _uiState.update { it.copy(resetDialog = it.resetDialog?.copy(emailError = emailError)) }
            // Fonksiyondan çık
            return
        }
        // Gönderiliyor durumuna geç
        _uiState.update { it.copy(resetDialog = it.resetDialog?.copy(isSending = true, authError = null)) }
        // Sıfırlama isteğini arka planda gönder
        viewModelScope.launch {
            // Firebase üzerinden sıfırlama e-postası gönder
            val result = authRepository.sendPasswordReset(email)
            // Sonuca göre diyaloğu güncelle (kullanıcı bu arada diyaloğu kapattıysa null kalır)
            _uiState.update { state ->
                // Diyalog durumunu güncelle
                state.copy(
                    // Sonuca göre yeni diyalog durumu
                    resetDialog = state.resetDialog?.copy(
                        // Gönderim bitti
                        isSending = false,
                        // Başarılıysa bilgi mesajını göster
                        isSent = result is AuthResult.Success,
                        // Başarısızsa hatayı göster
                        authError = (result as? AuthResult.Failure)?.error
                    )
                )
            }
        }
    }

    // Diyalog kapatılınca çağrılır
    fun onDismissResetDialog() {
        // Diyalog durumunu sil, böylece diyalog kapanır
        _uiState.update { it.copy(resetDialog = null) }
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
