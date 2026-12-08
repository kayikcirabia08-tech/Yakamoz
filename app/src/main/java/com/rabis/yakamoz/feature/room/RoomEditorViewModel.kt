package com.rabis.yakamoz.feature.room

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.rabis.yakamoz.core.navigation.RoomEditorRoute
import com.rabis.yakamoz.domain.model.Customization
import com.rabis.yakamoz.domain.model.CustomizationSection
import com.rabis.yakamoz.domain.model.CustomizationSlot
import com.rabis.yakamoz.domain.model.ProfileResult
import com.rabis.yakamoz.domain.model.UserProfile
import com.rabis.yakamoz.domain.repository.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// "Odamı düzenle" ekranının mantığı. Seçimler önce sadece burada (taslakta) değişir, önizleme anında güncellenir.
// "Kaydet"e basılınca sadece değişen alanlar (avatar, desk, room) tek bir yazmada Firestore'a gider.
// Okuma yapmaz: başlangıç seçimleri zaten dinlenen profilden gelir.
@HiltViewModel
class RoomEditorViewModel @Inject constructor(
    // Rotadaki bölüm bilgisini okumak için
    savedStateHandle: SavedStateHandle,
    // Seçimleri kaydetmek için
    private val profileRepository: ProfileRepository
) : ViewModel() {

    // Rotadan gelen başlangıç bölümü (tanınmazsa Avatar)
    private val startSection = CustomizationSection.entries
        // Adı eşleşen bölüm
        .firstOrNull { it.name == savedStateHandle.toRoute<RoomEditorRoute>().section }
        // Yoksa avatar bölümü
        ?: CustomizationSection.AVATAR

    // Ekran durumunun değiştirilebilen iç kopyası
    private val _uiState = MutableStateFlow(RoomEditorUiState(section = startSection))

    // Ekranın okuduğu durum
    val uiState: StateFlow<RoomEditorUiState> = _uiState.asStateFlow()

    // Ekran açılınca profilin o anki seçimleriyle taslağı başlatır (ekran dönünce tekrar başlatmaz)
    fun start(profile: UserProfile) {
        // Zaten başladıysa bir şey yapma
        if (_uiState.value.draft != null) return
        // Profilin seçimleri (kilitli kayıtlar zaten çözülmüş halde gelir)
        val current = Customization(avatar = profile.avatar, desk = profile.desk, room = profile.room)
        // Taslağı ve ilk hali ayarla
        _uiState.update { it.copy(initial = current, draft = current) }
    }

    // Sekme değişince çağrılır
    fun onSectionSelected(section: CustomizationSection) {
        // Bölümü değiştir
        _uiState.update { it.copy(section = section) }
    }

    // Açık bir seçeneğe basılınca çağrılır (kilitli seçenekleri ekran zaten göndermez)
    fun onOptionSelected(slot: CustomizationSlot, option: Enum<*>) {
        // Taslakta bu yuvayı değiştir, eski hatayı temizle
        _uiState.update { state -> state.copy(draft = state.draft?.with(slot, option), error = null) }
    }

    // "Kaydet"e basılınca çağrılır
    fun onSave(uid: String) {
        // Güncel durum
        val state = _uiState.value
        // Taslak yoksa veya zaten kaydediliyorsa bir şey yapma
        val draft = state.draft ?: return
        // İlk hal
        val initial = state.initial ?: return
        // Zaten kaydediliyorsa ikinci kez gönderme
        if (state.isSaving) return
        // Kaydediliyor durumuna geç
        _uiState.update { it.copy(isSaving = true, error = null) }
        // Kaydetme işini arka planda yürüt
        viewModelScope.launch {
            // Sadece değişen alanları gönder
            val result = profileRepository.saveCustomization(
                // Profil sahibi
                uid = uid,
                // Avatar değiştiyse
                avatar = draft.avatar.takeIf { it != initial.avatar },
                // Masa değiştiyse
                desk = draft.desk.takeIf { it != initial.desk },
                // Oda değiştiyse
                room = draft.room.takeIf { it != initial.room }
            )
            // Sonuca göre durumu güncelle
            when (result) {
                // Kaydedildi: ekran kapanacak
                ProfileResult.Success -> _uiState.update { it.copy(isSaving = false, saved = true) }
                // Hata: mesaj göster, taslak kalsın
                is ProfileResult.Failure -> _uiState.update { it.copy(isSaving = false, error = result.error) }
            }
        }
    }
}
