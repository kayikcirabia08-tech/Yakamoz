package com.rabis.yakamoz.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rabis.yakamoz.domain.model.AboutRules
import com.rabis.yakamoz.domain.model.NickValidationResult
import com.rabis.yakamoz.domain.model.ProfileAbout
import com.rabis.yakamoz.domain.model.ProfileError
import com.rabis.yakamoz.domain.model.ProfileResult
import com.rabis.yakamoz.domain.model.StudyTag
import com.rabis.yakamoz.domain.model.StudyTime
import com.rabis.yakamoz.domain.model.UserProfile
import com.rabis.yakamoz.domain.repository.ProfileRepository
import com.rabis.yakamoz.domain.usecase.ValidateNickUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.Normalizer
import javax.inject.Inject

// "Profili düzenle" ekranının durumu
data class EditProfileUiState(
    // Profilin ekran açıldığındaki hali (henüz başlamadıysa null)
    val initialNick: String? = null,
    // Kendini tanıtma alanının ilk hali
    val initialAbout: ProfileAbout = ProfileAbout.Empty,
    // Yazılan takma ad
    val nick: String = "",
    // Yazılan hakkımda metni
    val aboutText: String = "",
    // Seçili etiketler
    val tags: Set<StudyTag> = emptySet(),
    // Seçili çalışma zamanı
    val studyTime: StudyTime? = null,
    // Takma ad kontrolünün sonucu (Kaydet'e basılınca dolar)
    val nickResult: NickValidationResult = NickValidationResult.VALID,
    // Kaydediliyor
    val isSaving: Boolean = false,
    // Son kaydetme hatası
    val error: ProfileError? = null,
    // Kaydedildi (ekran kapanır)
    val saved: Boolean = false
) {
    // Hakkımda metninde link var mı (yazarken gösterilir)
    val aboutHasLink: Boolean
        // Kontrol
        get() = AboutRules.containsLink(aboutText)

    // Kaydedilecek kendini tanıtma alanı (etiketler sabit sırada)
    val about: ProfileAbout
        // Düzenlenmiş hali
        get() = ProfileAbout(text = Normalizer.normalize(aboutText, Normalizer.Form.NFC).trim(), tags = StudyTag.entries.filter { it in tags }, studyTime = studyTime)

    // Bir şey değişti mi
    val hasChanges: Boolean
        // Ad veya kendini tanıtma alanı farklı
        get() = initialNick != null && (nick.trim() != initialNick || about != initialAbout)
}

// "Profili düzenle" ekranının ViewModel'i. Sadece değişen alanları tek yazmada kaydeder.
@HiltViewModel
class EditProfileViewModel @Inject constructor(
    // Profil yazmaları
    private val profileRepository: ProfileRepository,
    // Takma ad kuralları
    private val validateNick: ValidateNickUseCase
) : ViewModel() {

    // Değişebilen iç durum
    private val _uiState = MutableStateFlow(EditProfileUiState())

    // Ekranın okuduğu durum
    val uiState: StateFlow<EditProfileUiState> = _uiState.asStateFlow()

    // Ekran açılınca profilin o anki haliyle başlar (ekran dönünce tekrar başlatmaz)
    fun start(profile: UserProfile) {
        // Zaten başladıysa bir şey yapma
        if (_uiState.value.initialNick != null) return
        // İlk hal
        _uiState.update {
            // Profilden doldur
            it.copy(
                // Ad
                initialNick = profile.nick,
                // Kendini tanıtma alanı
                initialAbout = profile.about,
                // Düzenlenen ad
                nick = profile.nick,
                // Düzenlenen yazı
                aboutText = profile.about.text,
                // Etiketler
                tags = profile.about.tags.toSet(),
                // Çalışma zamanı
                studyTime = profile.about.studyTime
            )
        }
    }

    // Takma ad değişti (hata mesajı yazarken silinir)
    fun onNickChange(value: String) = _uiState.update { it.copy(nick = value, nickResult = NickValidationResult.VALID, error = null) }

    // Hakkımda değişti (sınırdan uzunsa kesilir)
    fun onAboutChange(value: String) = _uiState.update { it.copy(aboutText = value.take(AboutRules.MAX_LENGTH), error = null) }

    // Bir etikete basıldı: seçiliyse kaldır, değilse ekle
    fun onTagToggle(tag: StudyTag) = _uiState.update { it.copy(tags = if (tag in it.tags) it.tags - tag else it.tags + tag, error = null) }

    // Çalışma zamanına basıldı: seçiliyse kaldır, değilse seç
    fun onStudyTimeToggle(time: StudyTime) = _uiState.update { it.copy(studyTime = if (it.studyTime == time) null else time, error = null) }

    // Kaydet
    fun onSave(uid: String) {
        // Güncel durum
        val state = _uiState.value
        // Başlamadıysa, değişiklik yoksa veya zaten kaydediliyorsa bir şey yapma
        if (state.initialNick == null || !state.hasChanges || state.isSaving) return
        // Takma adı düzenle ve kontrol et
        val nick = validateNick.normalize(state.nick)
        // Sonuç
        val nickResult = validateNick(nick)
        // Takma ad uygun değilse hata göster
        if (nickResult != NickValidationResult.VALID) {
            // Hata
            _uiState.update { it.copy(nickResult = nickResult) }
            // Dur
            return
        }
        // Kaydedilecek kendini tanıtma alanı
        val about = state.about
        // Link varsa veya çok uzunsa kaydetme (alan zaten hatayı gösteriyor)
        if (!AboutRules.isValid(about.text)) return
        // Kaydediliyor
        _uiState.update { it.copy(isSaving = true, error = null) }
        // Arka planda yaz
        viewModelScope.launch {
            // Sadece değişenler
            val result = profileRepository.saveDetails(
                // Profil sahibi
                uid = uid,
                // Ad değiştiyse
                nick = nick.takeIf { it != state.initialNick },
                // Kendini tanıtma alanı değiştiyse
                about = about.takeIf { it != state.initialAbout }
            )
            // Sonuca göre
            when (result) {
                // Kaydedildi: ekran kapanacak
                ProfileResult.Success -> _uiState.update { it.copy(isSaving = false, saved = true) }
                // Hata: mesaj göster
                is ProfileResult.Failure -> _uiState.update { it.copy(isSaving = false, error = result.error) }
            }
        }
    }
}
