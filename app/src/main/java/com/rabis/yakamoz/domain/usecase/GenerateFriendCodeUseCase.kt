package com.rabis.yakamoz.domain.usecase

import javax.inject.Inject
import kotlin.random.Random

// Rastgele 6 karakterlik arkadaşlık kodu üretir.
// Benzersizlik burada değil, Firestore'a yazarken kontrol edilir.
class GenerateFriendCodeUseCase @Inject constructor() {

    // Sınıf bir fonksiyon gibi çağrılabilsin diye "invoke" kullanılır: generateFriendCode()
    operator fun invoke(): String = buildString {
        // İstenen uzunluk kadar karakter ekle
        repeat(CODE_LENGTH) {
            // Alfabeden rastgele bir karakter seç ve ekle
            append(ALPHABET[Random.nextInt(ALPHABET.length)])
        }
    }

    // Diğer sınıfların da görebileceği sabit değerler
    companion object {
        // Kodun uzunluğu
        const val CODE_LENGTH = 6

        // Karıştırılabilecek 0, O, 1, I, L çıkarılmış 31 karakterlik alfabe.
        // firestore.rules içindeki isValidFriendCode ile aynı olmalıdır.
        const val ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
    }
}
