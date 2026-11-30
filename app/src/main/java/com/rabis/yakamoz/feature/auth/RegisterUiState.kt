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
    val isLoading: Boolean = false,
    // Google ile giriş sürüyor mu (hesap penceresi açık veya Firebase'e istek gidiyor)
    val isGoogleLoading: Boolean = false
) {
    // Herhangi bir işlem sürüyor mu. Sürüyorsa formdaki tüm alan ve butonlar pasif olur.
    val isBusy: Boolean
        // E-posta/şifre veya Google işlemlerinden biri sürüyorsa meşgul
        get() = isLoading || isGoogleLoading
}
