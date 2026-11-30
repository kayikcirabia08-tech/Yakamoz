package com.rabis.yakamoz.feature.home

import com.rabis.yakamoz.domain.model.AppTheme

// Geçici ana ekranın o anki durumu
data class HomeUiState(
    // Giriş yapan kullanıcının e-postası (henüz okunmadıysa null)
    val email: String? = null,
    // E-posta doğrulandı mı. Varsayılan true, böylece veri gelmeden bilgi kartı bir an görünüp kaybolmaz.
    val isEmailVerified: Boolean = true,
    // Seçili tema (henüz okunmadıysa null)
    val selectedTheme: AppTheme? = null
)
