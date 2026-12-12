package com.rabis.yakamoz.domain.repository

import com.rabis.yakamoz.domain.model.Avatar
import com.rabis.yakamoz.domain.model.CreateProfileAttempt
import com.rabis.yakamoz.domain.model.DeskSetup
import com.rabis.yakamoz.domain.model.Element
import com.rabis.yakamoz.domain.model.ProfileResult
import com.rabis.yakamoz.domain.model.ProfileAbout
import com.rabis.yakamoz.domain.model.Title
import com.rabis.yakamoz.domain.model.ProfileState
import com.rabis.yakamoz.domain.model.RoomSetup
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

    // Odamı düzenle ekranındaki seçimleri kaydeder. Sadece null olmayan (değişen) alanlar tek bir yazmada güncellenir.
    suspend fun saveCustomization(
        // Profil sahibinin kimliği
        uid: String,
        // Yeni avatar (değişmediyse null)
        avatar: Avatar?,
        // Yeni masa (değişmediyse null)
        desk: DeskSetup?,
        // Yeni oda (değişmediyse null)
        room: RoomSetup?
    ): ProfileResult

    // "Profili düzenle" ekranındaki değişiklikleri kaydeder. Sadece null olmayan (değişen) alanlar tek yazmada güncellenir.
    suspend fun saveDetails(
        // Profil sahibinin kimliği
        uid: String,
        // Yeni takma ad (değişmediyse null, kontrol edilmiş olmalı)
        nick: String?,
        // Yeni kendini tanıtma alanı (değişmediyse null)
        about: ProfileAbout?
    ): ProfileResult

    // Aktif unvanı ve vitrini kaydeder (sadece kazanılmış unvanlar)
    suspend fun saveTitleSelection(uid: String, active: Title?, showcase: List<Title>): ProfileResult

    // Şartı zaten sağlanmış unvanları kazanılanlara ekler (tek yazma; kurallar her unvanın şartını kontrol eder)
    suspend fun claimTitles(uid: String, titles: Set<Title>): ProfileResult
}
