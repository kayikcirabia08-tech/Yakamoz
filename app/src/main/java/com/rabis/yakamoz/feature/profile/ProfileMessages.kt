package com.rabis.yakamoz.feature.profile

import androidx.annotation.StringRes
import com.rabis.yakamoz.R
import com.rabis.yakamoz.domain.model.NickValidationResult
import com.rabis.yakamoz.domain.model.ProfileError

// Takma ad kontrol sonucunu mesaja eşler. Sonuç VALID ise gösterilecek mesaj yoktur, null döner.
@StringRes
fun NickValidationResult.toMessageResOrNull(): Int? = when (this) {
    // Hata yok
    NickValidationResult.VALID -> null
    // "Bir takma ad yaz"
    NickValidationResult.EMPTY -> R.string.profile_nick_error_empty
    // "Takma ad en az 3 karakter olmalı"
    NickValidationResult.TOO_SHORT -> R.string.profile_nick_error_too_short
    // "Takma ad en fazla 20 karakter olabilir"
    NickValidationResult.TOO_LONG -> R.string.profile_nick_error_too_long
    // "Sadece harf, rakam, boşluk, alt çizgi ve nokta..."
    NickValidationResult.INVALID_CHARACTERS -> R.string.profile_nick_error_invalid
}

// Profil hatasını kullanıcı dostu mesaja eşler
@StringRes
fun ProfileError.toMessageRes(): Int = when (this) {
    // "Profil kaydedilemedi. İnternet bağlantını kontrol..."
    ProfileError.NETWORK -> R.string.profile_error_network
    // "Sunucu bu işlemi reddetti..."
    ProfileError.PERMISSION_DENIED -> R.string.profile_error_permission
    // "Arkadaşlık kodu oluşturulamadı..."
    ProfileError.FRIEND_CODE_UNAVAILABLE -> R.string.profile_error_friend_code
    // "Bir şeyler ters gitti..."
    ProfileError.UNKNOWN -> R.string.profile_error_unknown
}
