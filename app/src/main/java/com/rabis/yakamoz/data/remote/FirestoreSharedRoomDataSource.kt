package com.rabis.yakamoz.data.remote

import com.rabis.yakamoz.domain.model.ContainerIds
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton
import com.rabis.yakamoz.data.remote.FirestoreContainerDataSource as Containers
import com.rabis.yakamoz.data.remote.FirestoreSocialDataSource as Social

// Ortak odaların (containers koleksiyonunda type PRIVATE olan dokümanlar) Firestore işlemleri.
// Her yazma firestore.rules içindeki oda kurallarından birine birebir uymalıdır: kurma, davet, davet geri alma veya reddetme,
// kabul, ayrılma, üye çıkarma, silindi olarak işaretleme ve son üyenin dokümanı silmesi.
// Hataları yakalamaz, yakalama işi repository'nindir.
@Singleton
class FirestoreSharedRoomDataSource @Inject constructor(
    // Hilt'in verdiği Firestore nesnesi
    private val firestore: FirebaseFirestore
) {

    // Kullanıcının üye olduğu odaları canlı dinler (kişisel konteyner de bu sorguya düşer, repository ayıklar).
    // Okuma maliyeti: açılışta oda sayısı kadar, sonra her değişen oda için 1.
    // Sonuçla birlikte listenin sunucudan mı geldiği de gönderilir.
    fun observeMemberRooms(uid: String): Flow<Result<RoomDocuments>> = callbackFlow {
        // Üye listesinde adı geçen odalar
        val registration = rooms().whereArrayContains(Containers.FIELD_MEMBER_IDS, uid)
            // Önbellekten sunucuya geçiş de haber verilsin (temizlik sunucu listesini bekler)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                // Hata varsa gönder
                if (error != null) {
                    // Hatayı gönder
                    trySend(Result.failure(error))
                    // Bu çağrıyı bitir
                    return@addSnapshotListener
                }
                // Sonuç geldiyse belgeler ve kaynağıyla gönder
                if (snapshot != null) trySend(Result.success(RoomDocuments(snapshot.documents, !snapshot.metadata.isFromCache)))
            }
        // Akış kapanınca dinleyiciyi kaldır
        awaitClose { registration.remove() }
    }

    // Kullanıcının davet edildiği odaları canlı dinler. Okuma maliyeti: açılışta davet sayısı kadar.
    fun observeInvitedRooms(uid: String): Flow<Result<List<DocumentSnapshot>>> =
        // Davet listesinde adı geçen odalar
        listen(rooms().whereArrayContains(Containers.FIELD_INVITED_IDS, uid))

    // Tek bir odayı canlı dinler (ortak oda ekranı). Okuma maliyeti: açılışta 1, her değişiklikte 1.
    fun observeRoom(roomId: String): Flow<Result<DocumentSnapshot>> = callbackFlow {
        // Dokümanı dinle
        val registration = rooms().document(roomId).addSnapshotListener { snapshot, error ->
            // Hata varsa gönder
            if (error != null) {
                // Hatayı gönder
                trySend(Result.failure(error))
                // Bu çağrıyı bitir
                return@addSnapshotListener
            }
            // Doküman geldiyse gönder
            if (snapshot != null) trySend(Result.success(snapshot))
        }
        // Akış kapanınca dinleyiciyi kaldır
        awaitClose { registration.remove() }
    }

    // Kullanıcının üye olduğu odaları sadece önbellekten bir kez okur (okuma maliyeti yok). Okunamazsa boş liste.
    suspend fun memberRoomsFromCache(uid: String): List<DocumentSnapshot> = try {
        // Önbellekten oku
        rooms().whereArrayContains(Containers.FIELD_MEMBER_IDS, uid).get(Source.CACHE).await().documents
    } catch (e: Exception) {
        // Önbellek yoksa boş
        emptyList()
    }

    // Kullanıcının üye olduğu odaları sunucudan bir kez okur (arka plandaki alarm senkronu için; okuma: oda sayısı kadar)
    suspend fun memberRoomsFromServer(uid: String): List<DocumentSnapshot> =
        // Sunucudan oku
        rooms().whereArrayContains(Containers.FIELD_MEMBER_IDS, uid).get(Source.SERVER).await().documents

    // Yeni oda kurar ve kimliğini döndürür. Kurucu tek üyedir, davet listesi boştur (davetler ayrı ayrı gönderilir).
    suspend fun createRoom(uid: String, name: String, capacity: Int, wall: String): String {
        // Yeni bir doküman adresi (kimliği Firestore üretir)
        val reference = rooms().document()
        // Dokümanı yaz. Alanlar kuraldaki oda kurma kuralıyla birebir aynı olmalı.
        reference.set(
            // Oda alanları
            mapOf(
                // Ad
                Containers.FIELD_NAME to name,
                // Tür: davetle girilen ortak oda
                Containers.FIELD_TYPE to Containers.TYPE_PRIVATE,
                // Kurucu
                Containers.FIELD_OWNER_ID to uid,
                // İlk üye kurucu
                Containers.FIELD_MEMBER_IDS to listOf(uid),
                // Henüz davet yok
                Containers.FIELD_INVITED_IDS to emptyList<String>(),
                // Koltuk sayısı
                Containers.FIELD_CAPACITY to capacity.toLong(),
                // Duvar rengi
                Containers.FIELD_WALL to wall,
                // Oluşturma zamanı sunucu saatiyle
                Containers.FIELD_CREATED_AT to FieldValue.serverTimestamp()
            )
        ).await()
        // Kimliği döndür
        return reference.id
    }

    // Bir arkadaşı odaya davet eder: odanın davet listesine eklenir ve arkadaşın gelen kutusuna davet notu yazılır.
    // İkisi aynı transaction'dadır; kural notun tam bu yazmada davet edilen kişiye gittiğini kontrol eder.
    // Okuma: oda ve kurucunun profili (2). Yazma: 2. Dönen değer: davet sonucu.
    suspend fun invite(ownerUid: String, roomId: String, friendUid: String): InviteOutcome {
        // Kişisel konteyner bu işlemlerin dışındadır (hiçbir koşulda dokunulmaz)
        requireSharedRoom(roomId)
        // Odanın adresi
        val roomReference = rooms().document(roomId)
        // Kurucunun profili (nick ve görünüş nota kopyalanır)
        val ownerReference = firestore.collection(FirestoreProfileDataSource.USERS).document(ownerUid)
        // Davet notunun adresi: users/{arkadaş}/nudges/{kurucu}_invite_{oda}
        val noteReference = firestore.collection(FirestoreProfileDataSource.USERS).document(friendUid)
            // Gelen kutusu
            .collection(Social.NUDGES)
            // Oda başına ayrı not
            .document(inviteNoteId(ownerUid, roomId))
        // Transaction
        return firestore.runTransaction { transaction ->
            // Odayı oku
            val room = transaction.get(roomReference)
            // Oda yoksa veya silindiyse
            if (!room.exists() || room.getBoolean(Containers.FIELD_DELETED) == true) return@runTransaction InviteOutcome.GONE
            // Üyeler
            val members = room.stringList(Containers.FIELD_MEMBER_IDS)
            // Davet edilenler
            val invited = room.stringList(Containers.FIELD_INVITED_IDS)
            // Zaten üye veya davetli
            if (friendUid in members || friendUid in invited) return@runTransaction InviteOutcome.ALREADY
            // Koltuk sayısı
            val capacity = (room.get(Containers.FIELD_CAPACITY) as? Number)?.toInt() ?: 0
            // Boş koltuk yok
            if (members.size + invited.size >= capacity) return@runTransaction InviteOutcome.FULL
            // Kurucunun profilini oku
            val owner = transaction.get(ownerReference)
            // Davet listesine ekle (sona eklenir, kural son elemana bakar)
            transaction.update(roomReference, Containers.FIELD_INVITED_IDS, FieldValue.arrayUnion(friendUid))
            // Davet notunu yaz
            transaction.set(
                // Not adresi
                noteReference,
                // Not alanları
                mapOf(
                    // Tür davet
                    Social.FIELD_KIND to Social.KIND_INVITE,
                    // Gönderilme anı sunucu saatiyle
                    Social.FIELD_SENT_AT to FieldValue.serverTimestamp(),
                    // Kurucunun adı (kural profildekiyle aynı olmasını ister)
                    Social.FIELD_FROM_NICK to owner.getString(FirestoreProfileDataSource.FIELD_NICK).orEmpty(),
                    // Oda kimliği
                    Social.FIELD_ROOM_ID to roomId,
                    // Oda adı (kural odadakiyle aynı olmasını ister)
                    Social.FIELD_ROOM_NAME to room.getString(Containers.FIELD_NAME).orEmpty()
                ) + owner.inboxSenderLook()
            )
            // Gönderildi
            InviteOutcome.SENT
        }.await()
    }

    // Daveti kabul eder: kendini davet listesinden çıkarıp üye listesine ekler. Okuma: oda (1). Yazma: 1.
    suspend fun accept(uid: String, roomId: String): InviteOutcome {
        // Kişisel konteyner bu işlemlerin dışındadır (hiçbir koşulda dokunulmaz)
        requireSharedRoom(roomId)
        // Odanın adresi
        val roomReference = rooms().document(roomId)
        // Transaction
        return firestore.runTransaction { transaction ->
            // Odayı oku
            val room = transaction.get(roomReference)
            // Oda yoksa, silindiyse veya davet geri alındıysa
            if (!room.exists() || room.getBoolean(Containers.FIELD_DELETED) == true ||
                uid !in room.stringList(Containers.FIELD_INVITED_IDS)
            ) return@runTransaction InviteOutcome.GONE
            // Koltuk sayısı
            val capacity = (room.get(Containers.FIELD_CAPACITY) as? Number)?.toInt() ?: 0
            // Oda dolmuşsa (eski bir davetle dolmuş olabilir)
            if (room.stringList(Containers.FIELD_MEMBER_IDS).size >= capacity) return@runTransaction InviteOutcome.FULL
            // Davetten çıkar, üyelere ekle
            transaction.update(
                // Oda
                roomReference,
                // Değişen alanlar
                mapOf(
                    // Davet listesinden çıkar
                    Containers.FIELD_INVITED_IDS to FieldValue.arrayRemove(uid),
                    // Üye listesinin sonuna ekle
                    Containers.FIELD_MEMBER_IDS to FieldValue.arrayUnion(uid)
                )
            )
            // Katıldı
            InviteOutcome.SENT
        }.await()
    }

    // Davet listesinden bir kişiyi çıkarır: davetli reddederse kendini, kurucu geri alırsa davetliyi. Okuma yok, yazma 1.
    suspend fun removeInvite(roomId: String, invitedUid: String) {
        // Kişisel konteyner bu işlemlerin dışındadır (hiçbir koşulda dokunulmaz)
        requireSharedRoom(roomId)
        // Davet listesinden çıkar
        rooms().document(roomId).update(Containers.FIELD_INVITED_IDS, FieldValue.arrayRemove(invitedUid)).await()
    }

    // Bir üyeyi üye listesinden çıkarır: üye ayrılırsa kendini, kurucu çıkarırsa başkasını. Okuma yok, yazma 1.
    suspend fun removeMember(roomId: String, memberUid: String) {
        // Kişisel konteyner bu işlemlerin dışındadır (hiçbir koşulda dokunulmaz)
        requireSharedRoom(roomId)
        // Üye listesinden çıkar
        rooms().document(roomId).update(Containers.FIELD_MEMBER_IDS, FieldValue.arrayRemove(memberUid)).await()
    }

    // Kurucu odayı silindi olarak işaretler ve aynı yazmada kendisi ayrılır, davetler temizlenir. Yazma 1.
    suspend fun markDeleted(roomId: String, ownerUid: String) {
        // Kişisel konteyner bu işlemlerin dışındadır (hiçbir koşulda dokunulmaz)
        requireSharedRoom(roomId)
        // Tek yazma
        rooms().document(roomId).update(
            // Değişen alanlar
            mapOf(
                // Silindi
                Containers.FIELD_DELETED to true,
                // Silinme anı sunucu saatiyle
                Containers.FIELD_DELETED_AT to FieldValue.serverTimestamp(),
                // Davetler boşalır
                Containers.FIELD_INVITED_IDS to emptyList<String>(),
                // Kurucu ayrılır
                Containers.FIELD_MEMBER_IDS to FieldValue.arrayRemove(ownerUid)
            )
        ).await()
    }

    // Oda dokümanını siler (son üye çıkarken veya tek başına kalan kurucu silerken). Yazma 1.
    suspend fun deleteRoomDocument(roomId: String) {
        // Kişisel konteyner bu işlemlerin dışındadır (hiçbir koşulda dokunulmaz)
        requireSharedRoom(roomId)
        // Dokümanı sil
        rooms().document(roomId).delete().await()
    }

    // Bir sorguyu canlı dinler
    private fun listen(query: com.google.firebase.firestore.Query): Flow<Result<List<DocumentSnapshot>>> = callbackFlow {
        // Sorguyu dinle
        val registration = query.addSnapshotListener { snapshot, error ->
            // Hata varsa gönder
            if (error != null) {
                // Hatayı gönder
                trySend(Result.failure(error))
                // Bu çağrıyı bitir
                return@addSnapshotListener
            }
            // Sonuç geldiyse gönder
            if (snapshot != null) trySend(Result.success(snapshot.documents))
        }
        // Akış kapanınca dinleyiciyi kaldır
        awaitClose { registration.remove() }
    }

    // Konteyner koleksiyonu
    private fun rooms() = firestore.collection(Containers.CONTAINERS)

    // Bir metin listesi alanını okur (yoksa boş)
    private fun DocumentSnapshot.stringList(field: String): List<String> =
        // Listedeki metinler
        (get(field) as? List<*>)?.filterIsInstance<String>().orEmpty()

    // Sınıfa ait sabitler ve yardımcılar
    // Kimlik kişisel konteynere aitse işlemi durdurur (kişisel konteyner ortak oda işlemlerine asla girmez)
    private fun requireSharedRoom(roomId: String) {
        // personal_ ile başlayan kimlik reddedilir
        require(!ContainerIds.isPersonal(roomId)) { "Personal container is not a shared room" }
    }

    companion object {
        // Davet notunun doküman adı: {kurucu}_invite_{oda}
        fun inviteNoteId(ownerUid: String, roomId: String): String = ownerUid + Social.INVITE_INFIX + roomId
    }
}

// Üye olunan odaların belgeleri ve listenin sunucudan gelip gelmediği
class RoomDocuments(
    // Oda belgeleri
    val documents: List<DocumentSnapshot>,
    // Sunucudan mı geldi
    val fromServer: Boolean
)

// Davet ve kabul denemesinin sonucu
enum class InviteOutcome {
    // Gönderildi veya katıldı
    SENT,

    // Kişi zaten üye veya davetli
    ALREADY,

    // Boş koltuk yok
    FULL,

    // Oda yok, silinmiş veya davet geri alınmış
    GONE
}
