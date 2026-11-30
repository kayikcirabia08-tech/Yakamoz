package com.rabis.yakamoz.domain.model

// Giriş, kayıt ve şifre sıfırlama işlemlerinde oluşabilecek hata türleri.
// Firebase'in hata kodları data katmanında bu türlere çevrilir, ekran bu türlere göre mesaj gösterir.
enum class AuthError {
    // E-posta veya şifre yanlış. Hangisinin yanlış olduğu bilerek söylenmez.
    INVALID_CREDENTIALS,

    // Kayıtta: bu e-posta ile zaten bir hesap var
    EMAIL_ALREADY_IN_USE,

    // E-posta adresinin biçimi geçersiz
    INVALID_EMAIL,

    // Firebase şifreyi zayıf buldu
    WEAK_PASSWORD,

    // Kısa sürede çok fazla deneme yapıldı, Firebase geçici olarak engelledi
    TOO_MANY_REQUESTS,

    // İnternet bağlantısı yok veya sunucuya ulaşılamadı
    NETWORK,

    // Hesap Firebase konsolundan devre dışı bırakılmış
    USER_DISABLED,

    // Google ile giriş: telefonda hiç Google hesabı yok
    GOOGLE_ACCOUNT_NOT_FOUND,

    // Beklenmeyen başka bir hata
    UNKNOWN
}
