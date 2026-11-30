package com.rabis.yakamoz.domain.model

// E-posta alanının kontrol sonucu
enum class EmailValidationResult {
    // E-posta kullanılabilir
    VALID,

    // Alan boş bırakılmış
    EMPTY,

    // Biçim yanlış (ör. "@" işareti yok)
    INVALID_FORMAT
}

// Şifre alanının kontrol sonucu
enum class PasswordValidationResult {
    // Şifre kullanılabilir
    VALID,

    // Alan boş bırakılmış
    EMPTY,

    // Şifre en az uzunluktan kısa
    TOO_SHORT
}
