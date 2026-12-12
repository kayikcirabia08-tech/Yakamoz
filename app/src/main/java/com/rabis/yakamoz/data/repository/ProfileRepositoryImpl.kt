package com.rabis.yakamoz.data.repository

import com.rabis.yakamoz.data.mapper.toProfileError
import com.rabis.yakamoz.data.mapper.toUserProfile
import com.rabis.yakamoz.data.remote.FirestoreProfileDataSource
import com.rabis.yakamoz.data.remote.RemoteProfileSnapshot
import com.rabis.yakamoz.data.remote.TransactionOutcome
import com.rabis.yakamoz.domain.model.Avatar
import com.rabis.yakamoz.domain.model.CreateProfileAttempt
import com.rabis.yakamoz.domain.model.DeskSetup
import com.rabis.yakamoz.domain.model.Element
import com.rabis.yakamoz.domain.model.ProfileResult
import com.rabis.yakamoz.domain.model.ProfileState
import com.rabis.yakamoz.domain.model.RoomSetup
import com.rabis.yakamoz.domain.repository.ProfileRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import javax.inject.Inject
import com.rabis.yakamoz.domain.model.Title
import com.rabis.yakamoz.domain.model.ProfileAbout
import com.google.firebase.firestore.FieldValue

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
        // Transaction'ı çalıştır (avatar alan adı -> seçenek adı biçiminde) ve sonucu çevir
        when (dataSource.tryCreateProfile(uid, nick, element.name, friendCode, avatar.toFields())) {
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

    // Seçimleri tek bir yazmada kaydet
    override suspend fun saveCustomization(
        // Profil sahibinin kimliği
        uid: String,
        // Yeni avatar (değişmediyse null)
        avatar: Avatar?,
        // Yeni masa (değişmediyse null)
        desk: DeskSetup?,
        // Yeni oda (değişmediyse null)
        room: RoomSetup?
    ): ProfileResult = try {
        // Yazılacak alanlar
        val fields = buildMap<String, Any> {
            // Avatar değiştiyse
            avatar?.let { put(FirestoreProfileDataSource.FIELD_AVATAR, it.toFields()) }
            // Masa değiştiyse
            desk?.let { put(FirestoreProfileDataSource.FIELD_DESK, it.toFields()) }
            // Oda değiştiyse
            room?.let { put(FirestoreProfileDataSource.FIELD_ROOM, it.toFields()) }
        }
        // Değişen bir alan varsa yaz (yoksa yazma harcanmaz)
        if (fields.isNotEmpty()) dataSource.updateProfileFields(uid, fields)
        // Başarılı
        ProfileResult.Success
    } catch (e: CancellationException) {
        // İşlem iptal edildiyse iptali yukarı ilet
        throw e
    } catch (e: Exception) {
        // Firestore hatasını uygulamanın hata türüne çevir
        ProfileResult.Failure(e.toProfileError())
    }

    // "Profili düzenle" değişikliklerini kaydeder
    override suspend fun saveDetails(uid: String, nick: String?, about: ProfileAbout?): ProfileResult = try {
        // Yaz
        dataSource.saveDetailsFields(uid, nick, about)
        // Başarılı
        ProfileResult.Success
    } catch (e: CancellationException) {
        // İşlem iptal edildiyse iptali yukarı ilet
        throw e
    } catch (e: Exception) {
        // Firestore hatasını uygulamanın hata türüne çevir
        ProfileResult.Failure(e.toProfileError())
    }

    // Aktif unvanı ve vitrini kaydeder
    override suspend fun saveTitleSelection(uid: String, active: Title?, showcase: List<Title>): ProfileResult = try {
        // Tek yazma
        dataSource.updateProfileFields(
            // Profil
            uid,
            // Alanlar
            mapOf(
                // Aktif unvan (yoksa alan silinir)
                FirestoreProfileDataSource.FIELD_ACTIVE_TITLE to (active?.name ?: FieldValue.delete()),
                // Vitrin
                FirestoreProfileDataSource.FIELD_SHOWCASE to showcase.map { it.name }
            )
        )
        // Başarılı
        ProfileResult.Success
    } catch (e: CancellationException) {
        // İşlem iptal edildiyse iptali yukarı ilet
        throw e
    } catch (e: Exception) {
        // Firestore hatasını uygulamanın hata türüne çevir
        ProfileResult.Failure(e.toProfileError())
    }

    // Unvanları listeye ekler. arrayUnion listede olanları tekrar eklemez ve aynı anda başka bir işlemin
    // eklediği unvanları silmez.
    override suspend fun claimTitles(uid: String, titles: Set<Title>): ProfileResult = try {
        // Tek yazma
        dataSource.updateProfileFields(
            // Profil
            uid,
            // Unvanlar, listedeki sırayla
            mapOf(FirestoreProfileDataSource.FIELD_TITLES to FieldValue.arrayUnion(*titles.sortedBy { it.ordinal }.map { it.name }.toTypedArray()))
        )
        // Başarılı
        ProfileResult.Success
    } catch (e: CancellationException) {
        // İşlem iptal edildiyse iptali yukarı ilet
        throw e
    } catch (e: Exception) {
        // Firestore hatasını uygulamanın hata türüne çevir
        ProfileResult.Failure(e.toProfileError())
    }
}

// Kendini tanıtma alanlarını ve takma adı kaydeder (sadece değişenler, tek yazma)
private suspend fun FirestoreProfileDataSource.saveDetailsFields(uid: String, nick: String?, about: ProfileAbout?) {
    // Yazılacak alanlar
    val fields = buildMap<String, Any> {
        // Takma ad değiştiyse
        nick?.let { put(FirestoreProfileDataSource.FIELD_NICK, it) }
        // Kendini tanıtma alanı değiştiyse
        about?.let {
            // Hakkımda yazısı
            put(FirestoreProfileDataSource.FIELD_ABOUT, it.text)
            // Etiketler (adlarıyla)
            put(FirestoreProfileDataSource.FIELD_STUDY_TAGS, it.tags.map { tag -> tag.name })
            // Çalışma zamanı (seçilmediyse alan silinir)
            put(FirestoreProfileDataSource.FIELD_STUDY_TIME, it.studyTime?.name ?: FieldValue.delete())
        }
    }
    // Değişen bir alan varsa yaz
    if (fields.isNotEmpty()) updateProfileFields(uid, fields)
}

// Avatarı Firestore'da tutulacak biçime (alan adı -> seçenek adı) çevirir
private fun Avatar.toFields(): Map<String, String> = mapOf(
    // Ton
    FirestoreProfileDataSource.AVATAR_TONE to tone.name,
    // Göz
    FirestoreProfileDataSource.AVATAR_EYES to eyes.name,
    // İfade
    FirestoreProfileDataSource.AVATAR_EXPRESSION to expression.name,
    // Aksesuar
    FirestoreProfileDataSource.AVATAR_ACCESSORY to accessory.name
)

// Masayı Firestore'da tutulacak biçime çevirir
private fun DeskSetup.toFields(): Map<String, String> = mapOf(
    // Lamba
    FirestoreProfileDataSource.DESK_LAMP to lamp.name,
    // Bitki
    FirestoreProfileDataSource.DESK_PLANT to plant.name,
    // Kitaplar
    FirestoreProfileDataSource.DESK_BOOKS to books.name,
    // Kupa
    FirestoreProfileDataSource.DESK_MUG to mug.name,
    // Saat
    FirestoreProfileDataSource.DESK_CLOCK to clock.name,
    // Süs
    FirestoreProfileDataSource.DESK_DECO to deco.name
)

// Odayı Firestore'da tutulacak biçime çevirir
private fun RoomSetup.toFields(): Map<String, String> = mapOf(
    // Duvar rengi
    FirestoreProfileDataSource.ROOM_WALL to wall.name,
    // Halı
    FirestoreProfileDataSource.ROOM_RUG to rug.name,
    // Duvar süsü
    FirestoreProfileDataSource.ROOM_WALL_ART to wallArt.name,
    // Raf
    FirestoreProfileDataSource.ROOM_SHELF to shelf.name,
    // Köşe bitkisi
    FirestoreProfileDataSource.ROOM_CORNER_PLANT to cornerPlant.name,
    // Işıklar
    FirestoreProfileDataSource.ROOM_LIGHTS to lights.name,
    // Mantar pano
    FirestoreProfileDataSource.ROOM_BOARD to board.name
)
