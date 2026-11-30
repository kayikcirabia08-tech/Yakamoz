package com.rabis.yakamoz.feature.auth

import com.rabis.yakamoz.domain.model.AuthError
import com.rabis.yakamoz.domain.model.EmailValidationResult
import com.rabis.yakamoz.domain.model.PasswordValidationResult

// Giriş ekranının o anki durumu. Ekran sadece bu bilgiye bakarak çizilir.
data class LoginUiState(
    // E-posta alanındaki yazı
    val email: String = "",
    // Şifre alanındaki yazı
    val password: String = "",
    // E-posta alanının altında gösterilecek hata (yoksa null)
    val emailError: EmailValidationResult? = null,
    // Şifre alanının altında gösterilecek hata (yoksa null)
    val passwordError: PasswordValidationResult? = null,
    // Firebase'den gelen ve formun altında gösterilecek genel hata (yoksa null)
    val authError: AuthError? = null,
    // Şifre açık mı gösteriliyor
    val isPasswordVisible: Boolean = false,
    // Giriş isteği sürüyor mu
    val isLoading: Boolean = false,
    // Şifre sıfırlama diyaloğunun durumu. Null ise diyalog kapalıdır.
    val resetDialog: PasswordResetDialogState? = null
)

// "Şifremi unuttum" diyaloğunun durumu
data class PasswordResetDialogState(
    // Diyalogdaki e-posta alanının yazısı
    val email: String = "",
    // E-posta alanının altında gösterilecek hata (yoksa null)
    val emailError: EmailValidationResult? = null,
    // Gönderim sırasında oluşan hata (ör. internet yok)
    val authError: AuthError? = null,
    // Sıfırlama isteği sürüyor mu
    val isSending: Boolean = false,
    // İstek tamamlandı mı (tamamlandıysa bilgi mesajı gösterilir)
    val isSent: Boolean = false
)
