package com.rabis.yakamoz.domain.model

// Profil işlemlerinde oluşabilecek hata türleri
enum class ProfileError {
    // İnternet yok veya sunucuya ulaşılamadı
    NETWORK,

    // Güvenlik kuralları işlemi reddetti
    PERMISSION_DENIED,

    // Denemelerin hepsinde üretilen arkadaşlık kodu doluydu
    FRIEND_CODE_UNAVAILABLE,

    // Beklenmeyen başka bir hata
    UNKNOWN
}

// Profil oluşturma işleminin sonucu
sealed interface ProfileResult {

    // Profil oluşturuldu (veya zaten vardı)
    data object Success : ProfileResult

    // İşlem başarısız oldu, sebebi error alanında
    data class Failure(
        // Hatanın türü
        val error: ProfileError
    ) : ProfileResult
}

// Tek bir profil oluşturma denemesinin sonucu (repository'nin döndürdüğü)
sealed interface CreateProfileAttempt {

    // Profil ve arkadaşlık kodu birlikte yazıldı
    data object Created : CreateProfileAttempt

    // Bu arkadaşlık kodu başka birine ait, yeni kodla tekrar denenmeli
    data object FriendCodeTaken : CreateProfileAttempt

    // Kullanıcının zaten bir profili var, hiçbir şey yazılmadı
    data object AlreadyExists : CreateProfileAttempt

    // Deneme hata verdi
    data class Failure(
        // Hatanın türü
        val error: ProfileError
    ) : CreateProfileAttempt
}
