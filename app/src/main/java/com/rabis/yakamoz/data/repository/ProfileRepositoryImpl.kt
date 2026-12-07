package com.rabis.yakamoz.data.repository

import com.rabis.yakamoz.data.mapper.toProfileError
import com.rabis.yakamoz.data.mapper.toUserProfile
import com.rabis.yakamoz.data.remote.FirestoreProfileDataSource
import com.rabis.yakamoz.data.remote.RemoteProfileSnapshot
import com.rabis.yakamoz.data.remote.TransactionOutcome
import com.rabis.yakamoz.domain.model.Avatar
import com.rabis.yakamoz.domain.model.CreateProfileAttempt
import com.rabis.yakamoz.domain.model.Element
import com.rabis.yakamoz.domain.model.ProfileState
import com.rabis.yakamoz.domain.repository.ProfileRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import javax.inject.Inject

// ProfileRepository arayüzünün Firestore ile çalışan gerçek uygulaması
class ProfileRepositoryImpl @Inject constructor(
    // Firestore ile konuşan veri kaynağı
    private val dataSource: FirestoreProfileDataSource
) : ProfileRepository {

    // Firestore'dan gelen ham sonucu ProfileState'e çevirerek yay
    override fun observeProfile(uid: String): Flow<ProfileState> = dataSource.observeProfile(uid)
        // Her ham sonucu uygulamanın durum tipine çevir
        .map { remote ->
            // Ham sonucun türüne göre
            when (remote) {
                // Doküman var: modele çevir, çevrilemezse (bozuk veri) hata say
                is RemoteProfileSnapshot.Found -> remote.snapshot.toUserProfile()
                    // Çevrildiyse hazır durumu
                    ?.let { ProfileState.Ready(it) }
                    // Çevrilemediyse hata durumu
                    ?: ProfileState.Error
                // Sunucu cevabı bekleniyor
                RemoteProfileSnapshot.Pending -> ProfileState.Loading
                // Sunucu "profil yok" dedi
                RemoteProfileSnapshot.NotFound -> ProfileState.Missing
                // Dinleyici hata verdi
                is RemoteProfileSnapshot.Failed -> ProfileState.Error
            }
        }
        // Dinleme başlarken önce "okunuyor" durumunu yay
        .onStart { emit(ProfileState.Loading) }
        // Aynı durum art arda gelirse (ör. sadece önbellek bilgisi değişti) tekrar yayma
        .distinctUntilChanged()

    // Profili bir kez yazmayı dene ve sonucu domain tipine çevir
    override suspend fun tryCreateProfile(
        // Profil sahibinin kimliği
        uid: String,
        // Takma ad
        nick: String,
        // Element
        element: Element,
        // Denenecek arkadaşlık kodu
        friendCode: String,
        // Başlangıç avatarı
        avatar: Avatar
    ): CreateProfileAttempt = try {
        // Avatarı Firestore'da tutulacak biçime (alan adı -> seçenek adı) çevir
        val avatarFields = mapOf(
            // Ton
            FirestoreProfileDataSource.AVATAR_TONE to avatar.tone.name,
            // Göz
            FirestoreProfileDataSource.AVATAR_EYES to avatar.eyes.name,
            // İfade
            FirestoreProfileDataSource.AVATAR_EXPRESSION to avatar.expression.name,
            // Aksesuar
            FirestoreProfileDataSource.AVATAR_ACCESSORY to avatar.accessory.name
        )
        // Transaction'ı çalıştır ve sonucu çevir
        when (dataSource.tryCreateProfile(uid, nick, element.name, friendCode, avatarFields)) {
            // İki doküman yazıldı
            TransactionOutcome.CREATED -> CreateProfileAttempt.Created
            // Kod dolu
            TransactionOutcome.CODE_TAKEN -> CreateProfileAttempt.FriendCodeTaken
            // Profil zaten var
            TransactionOutcome.ALREADY_EXISTS -> CreateProfileAttempt.AlreadyExists
        }
    } catch (e: CancellationException) {
        // İşlem iptal edildiyse iptali yukarı ilet
        throw e
    } catch (e: Exception) {
        // Firestore hatasını uygulamanın hata türüne çevir
        CreateProfileAttempt.Failure(e.toProfileError())
    }
}
