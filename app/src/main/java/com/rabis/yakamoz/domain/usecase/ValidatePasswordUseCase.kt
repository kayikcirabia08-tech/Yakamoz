package com.rabis.yakamoz.domain.usecase

import com.rabis.yakamoz.domain.model.PasswordValidationResult
import javax.inject.Inject

// Şifrenin boş olup olmadığını ve en az uzunluğu kontrol eden kullanım senaryosu
class ValidatePasswordUseCase @Inject constructor() {

    // Sınıf bir fonksiyon gibi çağrılabilsin diye "invoke" kullanılır: validatePassword("12345678")
    operator fun invoke(password: String): PasswordValidationResult {
        // Sonucu duruma göre belirle
        return when {
            // Hiçbir şey yazılmamış
            password.isEmpty() -> PasswordValidationResult.EMPTY
            // En az uzunluktan kısa
            password.length < MIN_PASSWORD_LENGTH -> PasswordValidationResult.TOO_SHORT
            // Şifre uygun
            else -> PasswordValidationResult.VALID
        }
    }

    // Diğer sınıfların da görebileceği sabit değerler
    companion object {
        // Uygulamanın şifre için istediği en az karakter sayısı
        const val MIN_PASSWORD_LENGTH = 8
    }
}
