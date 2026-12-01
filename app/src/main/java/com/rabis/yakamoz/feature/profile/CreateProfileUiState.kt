package com.rabis.yakamoz.feature.profile

import com.rabis.yakamoz.domain.model.Element
import com.rabis.yakamoz.domain.model.NickValidationResult
import com.rabis.yakamoz.domain.model.ProfileError

// Profil oluşturma ekranının o anki durumu
data class CreateProfileUiState(
    // Takma ad alanındaki yazı
    val nick: String = "",
    // Takma ad alanının altında gösterilecek hata (yoksa null)
    val nickError: NickValidationResult? = null,
    // Seçilen element (henüz seçilmediyse null)
    val selectedElement: Element? = null,
    // "Bir element seç" uyarısı gösterilsin mi
    val showElementRequired: Boolean = false,
    // Kaydetme sırasında oluşan hata (yoksa null)
    val error: ProfileError? = null,
    // Profil kaydediliyor mu
    val isSaving: Boolean = false
)
