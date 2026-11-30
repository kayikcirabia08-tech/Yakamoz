package com.rabis.yakamoz.domain.model

// Bir giriş/kayıt işleminin sonucu. Ya başarılıdır ya da bir hata türü taşır, üçüncü bir ihtimal yoktur.
// sealed: bu arayüzü sadece bu dosyadaki sınıflar uygulayabilir, böylece when ile tüm durumlar kontrol edilir.
sealed interface AuthResult {

    // İşlem başarılı oldu
    data object Success : AuthResult

    // İşlem başarısız oldu, sebebi error alanında
    data class Failure(
        // Hatanın türü
        val error: AuthError
    ) : AuthResult
}
