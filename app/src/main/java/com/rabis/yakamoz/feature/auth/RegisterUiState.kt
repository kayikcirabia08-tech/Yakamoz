package com.rabis.yakamoz.feature.auth

import com.rabis.yakamoz.domain.model.AuthError
import com.rabis.yakamoz.domain.model.EmailValidationResult
import com.rabis.yakamoz.domain.model.PasswordValidationResult

// Kayıt ekranının o anki durumu
data class RegisterUiState(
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
    // Kayıt isteği sürüyor mu
    val isLoading: Boolean = false
)
