package com.rabis.yakamoz.domain.repository

import com.rabis.yakamoz.domain.model.Avatar
import com.rabis.yakamoz.domain.model.CreateProfileAttempt
import com.rabis.yakamoz.domain.model.Element
import com.rabis.yakamoz.domain.model.ProfileState
import kotlinx.coroutines.flow.Flow

// Kullanıcı profili işlemlerinin arayüzü. Firestore'u bilmez.
interface ProfileRepository {

    // Verilen kullanıcının profil durumunu yayar. Profil değişince yeni durumu kendiliğinden gönderir.
    fun observeProfile(uid: String): Flow<ProfileState>

    // Profili ve arkadaşlık kodunu tek bir işlemde yazmayı bir kez dener.
    // Kod doluysa FriendCodeTaken döner, yeni kodla tekrar denemek çağıranın işidir.
    suspend fun tryCreateProfile(
        // Profil sahibinin kimliği
        uid: String,
        // Kontrol edilmiş ve düzenlenmiş takma ad
        nick: String,
        // Seçilen element
        element: Element,
        // Denenecek arkadaşlık kodu
        friendCode: String,
        // Başlangıç avatarı
        avatar: Avatar
    ): CreateProfileAttempt
}
