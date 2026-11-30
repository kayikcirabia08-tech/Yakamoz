package com.rabis.yakamoz.data.mapper

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.rabis.yakamoz.domain.model.AuthError

// Firebase'den gelen hatayı uygulamanın AuthError türüne çevirir
fun Throwable.toAuthError(): AuthError = when (this) {
    // İnternet yok veya sunucuya ulaşılamadı
    is FirebaseNetworkException -> AuthError.NETWORK
    // Çok fazla deneme yapıldı
    is FirebaseTooManyRequestsException -> AuthError.TOO_MANY_REQUESTS
    // Firebase Auth'a özel hatalar hata koduna göre ayrılır
    is FirebaseAuthException -> errorCode.toAuthError()
    // Tanımadığımız başka bir hata
    else -> AuthError.UNKNOWN
}

// Firebase Auth hata kodunu (ör. "ERROR_WRONG_PASSWORD") AuthError türüne çevirir
private fun String.toAuthError(): AuthError = when (this) {
    // Kullanıcı bulunamadı, şifre yanlış ve geçersiz bilgi aynı türe çevrilir.
    // Böylece giriş ekranı hangi bilginin yanlış olduğunu belli etmez.
    "ERROR_USER_NOT_FOUND",
    "ERROR_WRONG_PASSWORD",
    "ERROR_INVALID_CREDENTIAL" -> AuthError.INVALID_CREDENTIALS
    // Kayıtta: e-posta zaten kullanılıyor
    "ERROR_EMAIL_ALREADY_IN_USE" -> AuthError.EMAIL_ALREADY_IN_USE
    // E-posta biçimi geçersiz
    "ERROR_INVALID_EMAIL" -> AuthError.INVALID_EMAIL
    // Firebase şifreyi zayıf buldu
    "ERROR_WEAK_PASSWORD" -> AuthError.WEAK_PASSWORD
    // Hesap devre dışı bırakılmış
    "ERROR_USER_DISABLED" -> AuthError.USER_DISABLED
    // Çok fazla deneme (bazen istisna türü yerine bu kodla gelir)
    "ERROR_TOO_MANY_REQUESTS" -> AuthError.TOO_MANY_REQUESTS
    // Ağ hatası (bazen istisna türü yerine bu kodla gelir)
    "ERROR_NETWORK_REQUEST_FAILED" -> AuthError.NETWORK
    // Tanımadığımız başka bir kod
    else -> AuthError.UNKNOWN
}
