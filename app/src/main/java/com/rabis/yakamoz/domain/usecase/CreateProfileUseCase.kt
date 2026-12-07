package com.rabis.yakamoz.domain.usecase

import com.rabis.yakamoz.domain.model.CreateProfileAttempt
import com.rabis.yakamoz.domain.model.Element
import com.rabis.yakamoz.domain.model.ProfileError
import com.rabis.yakamoz.domain.model.ProfileResult
import com.rabis.yakamoz.domain.repository.ProfileRepository
import javax.inject.Inject

// Profil oluşturma kuralı: rastgele bir başlangıç avatarı seç, rastgele bir arkadaşlık kodu üret, profille birlikte yazmayı dene,
// kod başkasına aitse yeni kodla tekrar dene (en fazla 5 kez).
class CreateProfileUseCase @Inject constructor(
    // Profil yazma işlemleri
    private val profileRepository: ProfileRepository,
    // Rastgele arkadaşlık kodu üretici
    private val generateFriendCode: GenerateFriendCodeUseCase,
    // Rastgele başlangıç avatarı seçici
    private val generateStarterAvatar: GenerateStarterAvatarUseCase
) {

    // Sınıf bir fonksiyon gibi çağrılabilsin diye "invoke" kullanılır
    suspend operator fun invoke(
        // Profil sahibinin kimliği
        uid: String,
        // Kontrol edilmiş ve düzenlenmiş takma ad
        nick: String,
        // Seçilen element
        element: Element
    ): ProfileResult {
        // Başlangıç avatarı bir kez seçilir (kod denemeleri arasında değişmez)
        val avatar = generateStarterAvatar()
        // En fazla MAX_ATTEMPTS kez dene
        for (attempt in 1..MAX_ATTEMPTS) {
            // Bu deneme için yeni bir kod üret
            val code = generateFriendCode()
            // Profili bu kodla yazmayı dene ve sonuca göre davran
            when (val result = profileRepository.tryCreateProfile(uid, nick, element, code, avatar)) {
                // Yazıldı: başarılı
                CreateProfileAttempt.Created -> return ProfileResult.Success
                // Zaten profil var: kullanıcı açısından sonuç aynı, başarılı say
                CreateProfileAttempt.AlreadyExists -> return ProfileResult.Success
                // Kod dolu: döngü devam eder ve yeni kodla denenir
                CreateProfileAttempt.FriendCodeTaken -> Unit
                // Başka bir hata: tekrar denemenin anlamı yok, hatayı döndür
                is CreateProfileAttempt.Failure -> return ProfileResult.Failure(result.error)
            }
        }
        // Tüm denemelerde kod doluydu (çok düşük ihtimal)
        return ProfileResult.Failure(ProfileError.FRIEND_CODE_UNAVAILABLE)
    }

    // Sınıfa ait sabit değerler
    private companion object {
        // En fazla kaç farklı kod deneneceği
        const val MAX_ATTEMPTS = 5
    }
}
