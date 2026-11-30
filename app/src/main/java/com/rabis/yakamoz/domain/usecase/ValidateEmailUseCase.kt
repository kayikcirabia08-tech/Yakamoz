package com.rabis.yakamoz.domain.usecase

import com.rabis.yakamoz.domain.model.EmailValidationResult
import javax.inject.Inject

// E-posta adresinin biçimini kontrol eden kullanım senaryosu.
// Sadece biçime bakar, adresin gerçekten var olup olmadığını bilemez.
class ValidateEmailUseCase @Inject constructor() {

    // Sınıf bir fonksiyon gibi çağrılabilsin diye "invoke" kullanılır: validateEmail("a@b.com")
    operator fun invoke(email: String): EmailValidationResult {
        // Baştaki ve sondaki boşlukları yok say
        val trimmed = email.trim()
        // Sonucu duruma göre belirle
        return when {
            // Hiçbir şey yazılmamış
            trimmed.isEmpty() -> EmailValidationResult.EMPTY
            // "isim@alan.uzanti" kalıbına uymuyor
            !EMAIL_PATTERN.matches(trimmed) -> EmailValidationResult.INVALID_FORMAT
            // Biçim doğru
            else -> EmailValidationResult.VALID
        }
    }

    // Sınıfa ait sabit değerler
    private companion object {
        // Basit e-posta kalıbı: boşluk ve @ içermeyen bir parça, @, nokta içeren bir alan adı
        val EMAIL_PATTERN = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
    }
}
