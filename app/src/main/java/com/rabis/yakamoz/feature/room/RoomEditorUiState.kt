package com.rabis.yakamoz.feature.room

import com.rabis.yakamoz.domain.model.Customization
import com.rabis.yakamoz.domain.model.CustomizationSection
import com.rabis.yakamoz.domain.model.ProfileError

// "Odamı düzenle" ekranının durumu
data class RoomEditorUiState(
    // Açık bölüm (Avatar, Masa veya Oda)
    val section: CustomizationSection = CustomizationSection.AVATAR,
    // Ekran açıldığındaki seçimler (profil henüz verilmediyse null)
    val initial: Customization? = null,
    // Şu anki seçimler: önizleme bunlarla çizilir (profil henüz verilmediyse null)
    val draft: Customization? = null,
    // Kaydediliyor mu
    val isSaving: Boolean = false,
    // Son kaydetme hatası (yoksa null)
    val error: ProfileError? = null,
    // Kaydetme başarıyla bitti mi (ekran kapanır)
    val saved: Boolean = false
) {
    // Kaydedilmemiş bir değişiklik var mı
    val hasChanges: Boolean
        // Taslak ilk halden farklıysa
        get() = draft != null && draft != initial
}
