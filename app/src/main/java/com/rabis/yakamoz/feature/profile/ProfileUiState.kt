package com.rabis.yakamoz.feature.profile

import com.rabis.yakamoz.domain.model.AppTheme

// Profil sekmesinin o anki durumu.
// Nick, element ve arkadaşlık kodu burada değil, ekrana parametre olarak gelen profilde durur.
data class ProfileUiState(
    // Kullanıcının e-postası. Sadece Firebase Auth'tan okunur, Firestore'a yazılmaz ve başkalarına gösterilmez.
    val email: String? = null,
    // E-posta doğrulandı mı. Varsayılan true, böylece veri gelmeden doğrulama kartı bir an görünüp kaybolmaz.
    val isEmailVerified: Boolean = true,
    // Seçili tema (henüz okunmadıysa null)
    val selectedTheme: AppTheme? = null,
    // Uygulama kapalıyken dürtme bildirimi gösterilsin mi (telefonda tutulur)
    val notifyNudges: Boolean = true,
    // Uygulama kapalıyken arkadaşlık isteği bildirimi gösterilsin mi (telefonda tutulur)
    val notifyRequests: Boolean = true
)
