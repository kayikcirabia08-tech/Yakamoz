package com.rabis.yakamoz.data.remote

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

// Firestore'daki users ve friendCodes koleksiyonlarıyla konuşan sınıf.
// Hataları yakalamaz, yakalama ve çevirme işi repository'nindir.
@Singleton
class FirestoreProfileDataSource @Inject constructor(
    // Hilt'in FirebaseModule üzerinden verdiği Firestore nesnesi
    private val firestore: FirebaseFirestore
) {

    // Profil dokümanını dinler. Okuma maliyeti: dinleme başlarken 1, doküman her değiştiğinde 1 okuma.
    fun observeProfile(uid: String): Flow<RemoteProfileSnapshot> = callbackFlow {
        // Kullanıcının profil dokümanının adresi
        val reference = firestore.collection(USERS).document(uid)
        // Dokümanı dinle. MetadataChanges.INCLUDE: önbellekten gelen cevabın sunucuca doğrulandığı anı da bildirir.
        // Bu olmadan "önbellekte yok" cevabı sunucu da "yok" dediğinde tekrar bildirilmez.
        val registration = reference.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            // Bir hata olduysa
            if (error != null) {
                // Hatayı akışa gönder (Firestore bu dinleyiciyi hatadan sonra kapatır)
                trySend(RemoteProfileSnapshot.Failed(error))
                // Bu çağrıyı bitir
                return@addSnapshotListener
            }
            // Ne hata ne veri varsa yapacak bir şey yok
            if (snapshot == null) return@addSnapshotListener
            // Duruma göre akışa gönderilecek değer
            val value = when {
                // Doküman var: profil hazır
                snapshot.exists() -> RemoteProfileSnapshot.Found(snapshot)
                // Doküman yok ama cevap sadece önbellekten: sunucu cevabını bekle
                snapshot.metadata.isFromCache -> RemoteProfileSnapshot.Pending
                // Sunucu dokümanın olmadığını doğruladı
                else -> RemoteProfileSnapshot.NotFound
            }
            // Değeri akışa gönder
            trySend(value)
        }
        // Akışı dinleyen kalmayınca Firestore dinleyicisini kaldır
        awaitClose { registration.remove() }
    }

    // Profili ve arkadaşlık kodunu tek bir transaction içinde yazmayı bir kez dener
    suspend fun tryCreateProfile(
        // Profil sahibinin kimliği
        uid: String,
        // Takma ad
        nick: String,
        // Element adı (ör. "FIRE")
        element: String,
        // Denenecek arkadaşlık kodu
        friendCode: String,
        // Avatar seçenekleri (alan adı -> seçenek adı)
        avatar: Map<String, String>
    ): TransactionOutcome {
        // Profil dokümanının adresi
        val userReference = firestore.collection(USERS).document(uid)
        // Kod dokümanının adresi
        val codeReference = firestore.collection(FRIEND_CODES).document(friendCode)
        // Transaction: içindeki okumalar ve yazmalar bir bütündür, arada başkası aynı kodu alırsa Firestore geri alır
        return firestore.runTransaction { transaction ->
            // Kod dokümanını oku (transaction'da tüm okumalar yazmalardan önce yapılmalı)
            val codeSnapshot = transaction.get(codeReference)
            // Profil dokümanını oku
            val userSnapshot = transaction.get(userReference)
            // Okunanlara göre karar ver
            when {
                // Kullanıcının zaten profili var: hiçbir şey yazma
                userSnapshot.exists() -> TransactionOutcome.ALREADY_EXISTS
                // Kod başkasına ait: hiçbir şey yazma, yeni kodla denenecek
                codeSnapshot.exists() -> TransactionOutcome.CODE_TAKEN
                // İkisi de boş: iki dokümanı birlikte yaz
                else -> {
                    // Profil dokümanı. Alanlar firestore.rules'taki oluşturma kuralıyla birebir aynı olmalı.
                    transaction.set(
                        // Profil adresi
                        userReference,
                        // Profil alanları
                        mapOf(
                            // Takma ad
                            FIELD_NICK to nick,
                            // Arkadaşlık kodu
                            FIELD_FRIEND_CODE to friendCode,
                            // Element adı
                            FIELD_ELEMENT to element,
                            // Element değiştirme hakkı henüz kullanılmadı
                            FIELD_ELEMENT_CHANGED to false,
                            // Toplam puan sıfırdan başlar
                            FIELD_TOTAL_POINTS to 0L,
                            // Aktif puan sıfırdan başlar
                            FIELD_ACTIVE_POINTS to 0L,
                            // Henüz profil fotoğrafı yok
                            FIELD_AVATAR_VERSION to 0L,
                            // Başlangıç avatarı (sadece seçenek adları)
                            FIELD_AVATAR to avatar,
                            // Oluşturma zamanı sunucu saatiyle yazılır (kurallar request.time ile karşılaştırır)
                            FIELD_CREATED_AT to FieldValue.serverTimestamp()
                        )
                    )
                    // Kod dokümanı: sadece sahibinin kimliği
                    transaction.set(codeReference, mapOf(FIELD_UID to uid))
                    // Yazıldı
                    TransactionOutcome.CREATED
                }
            }
        }.await()
    }

    // Profilde verilen alanları günceller (ör. avatar, desk, room haritaları). Yazma maliyeti: 1.
    // Kurallar sadece izin verilen alanları ve açık seçenekleri kabul eder.
    suspend fun updateProfileFields(uid: String, fields: Map<String, Any>) {
        // Profil dokümanında sadece verilen alanları değiştir
        firestore.collection(USERS).document(uid).update(fields).await()
    }

    // Diğer sınıfların da görebileceği sabit değerler (koleksiyon ve alan adları)
    companion object {
        // Profil koleksiyonu
        const val USERS = "users"
        // Arkadaşlık kodu koleksiyonu
        const val FRIEND_CODES = "friendCodes"
        // Takma ad alanı
        const val FIELD_NICK = "nick"
        // Arkadaşlık kodu alanı
        const val FIELD_FRIEND_CODE = "friendCode"
        // Element alanı
        const val FIELD_ELEMENT = "element"
        // Element değiştirme hakkı alanı
        const val FIELD_ELEMENT_CHANGED = "elementChanged"
        // Toplam puan alanı
        const val FIELD_TOTAL_POINTS = "totalPoints"
        // Aktif puan alanı
        const val FIELD_ACTIVE_POINTS = "activePoints"
        // Çalışma serisinin uzunluğu (gün)
        const val FIELD_STREAK_DAYS = "streakDays"
        // Serinin son sayılan günü (Türkiye saatine göre gün numarası)
        const val FIELD_STREAK_LAST_DAY = "streakLastDay"
        // Profil fotoğrafı sürüm alanı
        const val FIELD_AVATAR_VERSION = "avatarVersion"
        // Avatar alanı (harita)
        const val FIELD_AVATAR = "avatar"
        // Avatar haritasındaki renk tonu
        const val AVATAR_TONE = "tone"
        // Avatar haritasındaki göz stili
        const val AVATAR_EYES = "eyes"
        // Avatar haritasındaki ifade
        const val AVATAR_EXPRESSION = "expression"
        // Avatar haritasındaki aksesuar
        const val AVATAR_ACCESSORY = "accessory"
        // Masa alanı (harita)
        const val FIELD_DESK = "desk"
        // Masa haritasındaki lamba
        const val DESK_LAMP = "lamp"
        // Masa haritasındaki bitki
        const val DESK_PLANT = "plant"
        // Masa haritasındaki kitaplar
        const val DESK_BOOKS = "books"
        // Masa haritasındaki kupa
        const val DESK_MUG = "mug"
        // Masa haritasındaki saat
        const val DESK_CLOCK = "clock"
        // Masa haritasındaki süs
        const val DESK_DECO = "deco"
        // Oda alanı (harita)
        const val FIELD_ROOM = "room"
        // Oda haritasındaki duvar rengi
        const val ROOM_WALL = "wall"
        // Oda haritasındaki halı
        const val ROOM_RUG = "rug"
        // Oda haritasındaki duvar süsü
        const val ROOM_WALL_ART = "wallArt"
        // Oda haritasındaki raf
        const val ROOM_SHELF = "shelf"
        // Oda haritasındaki köşe bitkisi
        const val ROOM_CORNER_PLANT = "cornerPlant"
        // Oda haritasındaki ışıklar
        const val ROOM_LIGHTS = "lights"
        // Oluşturma zamanı alanı
        const val FIELD_CREATED_AT = "createdAt"
        // Kod dokümanındaki sahip kimliği alanı
        const val FIELD_UID = "uid"
    }
}

// Profil dinleyicisinden gelen ham sonuç
sealed interface RemoteProfileSnapshot {

    // Doküman bulundu
    data class Found(
        // Firestore dokümanı
        val snapshot: DocumentSnapshot
    ) : RemoteProfileSnapshot

    // Önbellekte yok, sunucu cevabı bekleniyor
    data object Pending : RemoteProfileSnapshot

    // Sunucu dokümanın olmadığını doğruladı
    data object NotFound : RemoteProfileSnapshot

    // Dinleyici hata verdi
    data class Failed(
        // Firestore'un hatası
        val error: Exception
    ) : RemoteProfileSnapshot
}

// Tek bir profil oluşturma transaction'ının sonucu
enum class TransactionOutcome {
    // İki doküman da yazıldı
    CREATED,

    // Kod başkasına ait
    CODE_TAKEN,

    // Kullanıcının zaten profili var
    ALREADY_EXISTS
}
