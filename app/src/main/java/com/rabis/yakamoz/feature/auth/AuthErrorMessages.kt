package com.rabis.yakamoz.feature.auth

import androidx.annotation.StringRes
import com.rabis.yakamoz.R
import com.rabis.yakamoz.domain.model.AuthError
import com.rabis.yakamoz.domain.model.EmailValidationResult
import com.rabis.yakamoz.domain.model.PasswordValidationResult

// Her hata türünü strings.xml'deki kullanıcı dostu mesaja eşler.
// Mesajların Türkçesi values/, İngilizcesi values-en/ klasöründedir.
@StringRes
fun AuthError.toMessageRes(): Int = when (this) {
    // "E-posta veya şifre hatalı." (hangisinin yanlış olduğu söylenmez)
    AuthError.INVALID_CREDENTIALS -> R.string.auth_error_invalid_credentials
    // "Bu e-posta adresiyle zaten bir hesap var."
    AuthError.EMAIL_ALREADY_IN_USE -> R.string.auth_error_email_in_use
    // "E-posta adresi geçersiz."
    AuthError.INVALID_EMAIL -> R.string.auth_error_invalid_email
    // "Bu şifre çok zayıf..."
    AuthError.WEAK_PASSWORD -> R.string.auth_error_weak_password
    // "Çok fazla deneme yapıldı..."
    AuthError.TOO_MANY_REQUESTS -> R.string.auth_error_too_many_requests
    // "İnternet bağlantısı yok gibi görünüyor..."
    AuthError.NETWORK -> R.string.auth_error_network
    // "Bu hesap devre dışı bırakılmış."
    AuthError.USER_DISABLED -> R.string.auth_error_user_disabled
    // "Bu cihazda Google hesabı bulunamadı..."
    AuthError.GOOGLE_ACCOUNT_NOT_FOUND -> R.string.auth_error_google_no_account
    // "Bir şeyler ters gitti..."
    AuthError.UNKNOWN -> R.string.auth_error_unknown
}

// E-posta kontrol sonucunu mesaja eşler. Sonuç VALID ise gösterilecek mesaj yoktur, null döner.
@StringRes
fun EmailValidationResult.toMessageResOrNull(): Int? = when (this) {
    // Hata yok
    EmailValidationResult.VALID -> null
    // "E-posta adresini gir"
    EmailValidationResult.EMPTY -> R.string.auth_validation_email_empty
    // "Geçerli bir e-posta adresi gir"
    EmailValidationResult.INVALID_FORMAT -> R.string.auth_validation_email_invalid
}

// Şifre kontrol sonucunu mesaja eşler. Sonuç VALID ise gösterilecek mesaj yoktur, null döner.
@StringRes
fun PasswordValidationResult.toMessageResOrNull(): Int? = when (this) {
    // Hata yok
    PasswordValidationResult.VALID -> null
    // "Şifreni gir"
    PasswordValidationResult.EMPTY -> R.string.auth_validation_password_empty
    // "Şifre en az 8 karakter olmalı"
    PasswordValidationResult.TOO_SHORT -> R.string.auth_validation_password_too_short
}
