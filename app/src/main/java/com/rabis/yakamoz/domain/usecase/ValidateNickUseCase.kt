package com.rabis.yakamoz.domain.usecase

import com.rabis.yakamoz.domain.model.NickValidationResult
import java.text.Normalizer
import javax.inject.Inject

// Takma adı düzenleyen ve kurallara uyup uymadığını kontrol eden kullanım senaryosu.
// Aynı kurallar firestore.rules dosyasında da vardır, ikisi birlikte değiştirilmelidir.
class ValidateNickUseCase @Inject constructor() {

    // Takma adı kaydetmeye hazır hale getirir: NFC biçimine çevirir ve baştaki/sondaki boşlukları siler.
    // NFC: bazı klavyeler "ş" harfini "s + çengel" diye iki karakter gönderir, NFC bunu tek karaktere çevirir.
    fun normalize(nick: String): String = Normalizer.normalize(nick, Normalizer.Form.NFC).trim()

    // Düzenlenmiş takma adı kontrol eder. Önce normalize çağrılmalıdır.
    operator fun invoke(normalizedNick: String): NickValidationResult {
        // Karakter sayısı (Türkçe ve diğer harfler tek karakter sayılır)
        val length = normalizedNick.codePointCount(0, normalizedNick.length)
        // Sonucu duruma göre belirle
        return when {
            // Hiçbir şey yazılmamış
            normalizedNick.isEmpty() -> NickValidationResult.EMPTY
            // 3 karakterden kısa
            length < MIN_LENGTH -> NickValidationResult.TOO_SHORT
            // 20 karakterden uzun
            length > MAX_LENGTH -> NickValidationResult.TOO_LONG
            // İzin verilmeyen karakter var
            !NICK_PATTERN.matches(normalizedNick) -> NickValidationResult.INVALID_CHARACTERS
            // Takma ad uygun
            else -> NickValidationResult.VALID
        }
    }

    // Diğer sınıfların da görebileceği sabit değerler
    companion object {
        // En az karakter sayısı
        const val MIN_LENGTH = 3

        // En fazla karakter sayısı
        const val MAX_LENGTH = 20

        // Harf (Türkçe dahil), rakam, boşluk, alt çizgi ve nokta. İlk ve son karakter boşluk olamaz.
        // firestore.rules içindeki isValidNick ile aynı kalıptır.
        private val NICK_PATTERN = Regex("""^[\p{L}0-9_.][\p{L}0-9 _.]{1,18}[\p{L}0-9_.]$""")
    }
}
