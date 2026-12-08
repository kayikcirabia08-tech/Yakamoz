package com.rabis.yakamoz.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rabis.yakamoz.domain.model.AppTheme
import com.rabis.yakamoz.domain.model.Element
import com.rabis.yakamoz.domain.model.NickValidationResult
import com.rabis.yakamoz.domain.model.ProfileError
import com.rabis.yakamoz.domain.model.ProfileResult
import com.rabis.yakamoz.domain.repository.AuthRepository
import com.rabis.yakamoz.domain.repository.SettingsRepository
import com.rabis.yakamoz.domain.usecase.CreateProfileUseCase
import com.rabis.yakamoz.domain.usecase.ValidateNickUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalTime
import javax.inject.Inject

// Profil oluşturma ekranının mantığını yöneten ViewModel.
// Profil kaydedilince başka ekrana kendisi geçmez: profil dinleyicisi yeni dokümanı görür ve ana ekran açılır.
@HiltViewModel
class CreateProfileViewModel @Inject constructor(
    // Oturumdaki kullanıcının kimliği ve çıkış için
    private val authRepository: AuthRepository,
    // Takma ad düzenleme ve kontrolü
    private val validateNick: ValidateNickUseCase,
    // Arkadaşlık koduyla birlikte profil oluşturma
    private val createProfile: CreateProfileUseCase,
    // Telefonda saklanan tema seçimi
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    // Ekran durumunun değiştirilebilen iç kopyası
    private val _uiState = MutableStateFlow(CreateProfileUiState())

    // Ekranın okuduğu, dışarıdan değiştirilemeyen durum
    val uiState: StateFlow<CreateProfileUiState> = _uiState.asStateFlow()

    // Takma ad alanı değişince çağrılır
    fun onNickChange(nick: String) {
        // Yeni yazıyı kaydet, eski hataları temizle
        _uiState.update { it.copy(nick = nick, nickError = null, error = null) }
    }

    // Bir element kartına basılınca çağrılır
    fun onElementSelected(element: Element) {
        // Seçimi kaydet, "element seç" uyarısını ve eski hatayı temizle
        _uiState.update { it.copy(selectedElement = element, showElementRequired = false, error = null) }
        // Ekran hemen o elementin temasına geçsin, kullanıcı seçiminin nasıl görüneceğini görsün
        applyElementTheme(element)
    }

    // Elementin temasını (Hava için saate göre) telefona kaydeder. Bütün uygulama anında bu temaya geçer.
    private fun applyElementTheme(element: Element) {
        // Kaydetme işini arka planda yürüt
        viewModelScope.launch {
            // Şu anki saate göre elementin temasını kaydet
            settingsRepository.setTheme(AppTheme.forElement(element, LocalTime.now().hour))
        }
    }

    // "Profili oluştur" butonuna basılınca çağrılır
    fun onCreateClick() {
        // Güncel durumu al
        val state = _uiState.value
        // Zaten kaydediliyorsa ikinci kez gönderme
        if (state.isSaving) return
        // Takma adı NFC biçimine çevir ve baştaki/sondaki boşlukları sil
        val nick = validateNick.normalize(state.nick)
        // Takma ad hatası (geçerliyse null)
        val nickError = validateNick(nick).takeIf { it != NickValidationResult.VALID }
        // Seçilen element
        val element = state.selectedElement
        // Takma ad hatalıysa veya element seçilmediyse
        if (nickError != null || element == null) {
            // Hataları göster ve kaydetme
            _uiState.update { it.copy(nickError = nickError, showElementRequired = element == null) }
            // Fonksiyondan çık
            return
        }
        // Kaydediliyor durumuna geç
        _uiState.update { it.copy(isSaving = true, error = null) }
        // Kaydetme işini arka planda yürüt
        viewModelScope.launch {
            // Oturumdaki kullanıcının kimliğini al
            val uid = authRepository.currentUser.first()?.uid
            // Oturum yoksa (beklenmeyen durum) hata göster
            if (uid == null) {
                // Kaydetmeyi bitir ve genel hata göster
                _uiState.update { it.copy(isSaving = false, error = ProfileError.UNKNOWN) }
                // Coroutine'den çık
                return@launch
            }
            // Profili arkadaşlık koduyla birlikte oluştur
            val result = createProfile(uid, nick, element)
            // Başarısız olduysa
            if (result is ProfileResult.Failure) {
                // Kaydetmeyi bitir ve hatayı göster
                _uiState.update { it.copy(isSaving = false, error = result.error) }
                // Fonksiyondan çık
                return@launch
            }
            // Başarılıysa tema profil oluşturulduğu andaki saate göre bir kez daha kaydedilir (Hava için önemli).
            // Ekran geçişini profil dinleyicisi yapar.
            settingsRepository.setTheme(AppTheme.forElement(element, LocalTime.now().hour))
        }
    }

    // "Çıkış yap" bağlantısına basılınca çağrılır
    fun onSignOutClick() {
        // Oturumu kapat, ekran kendiliğinden giriş ekranına döner
        authRepository.signOut()
    }
}
