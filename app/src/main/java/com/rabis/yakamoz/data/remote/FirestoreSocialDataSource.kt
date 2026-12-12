package com.rabis.yakamoz.data.remote

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.rabis.yakamoz.domain.model.AddFriendResult
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton

// Arkadaşlık ve dürtme işlemleri için Firestore ile konuşan sınıf.
// Arkadaşlık kaydı friendships/{a_b} adresindedir: a ve b iki kullanıcının kimliğidir, alfabetik sırayla.
// Böylece aynı iki kişi arasında tek bir kayıt olur ve çift istek oluşamaz.
// Gelen kutusu alıcının profilinin altında, gönderen başına tek dokümandır: users/{alıcı}/nudges/{gönderen}.
// Kutuda dürtmeler (kind NUDGE) ve arkadaşlık isteği notları (kind REQUEST) durur; böylece arka plan kontrolü
// ikisine tek sorguyla bakar.
@Singleton
class FirestoreSocialDataSource @Inject constructor(
    // Firestore bağlantısı (Hilt verir)
    private val firestore: FirebaseFirestore
) {

    // Kullanıcının bütün arkadaşlık kayıtlarını (gelen ve giden istekler, arkadaşlar) canlı dinler.
    // İlk açılışta kayıt sayısı kadar, sonra sadece değişen kayıtlar okunur.
    fun observeFriendships(uid: String): Flow<List<DocumentSnapshot>> = callbackFlow {
        // Kullanıcının üye olduğu kayıtlar (kurallar da tam bu koşulu ister)
        val registration = firestore.collection(FRIENDSHIPS)
            // memberIds listesinde kullanıcı var
            .whereArrayContains(FIELD_MEMBER_IDS, uid)
            // Dinle
            .addSnapshotListener { snapshot, error ->
                // Hata varsa akışı hatayla kapat
                if (error != null) {
                    // Kapat
                    close(error)
                    // Dur
                    return@addSnapshotListener
                }
                // Belgeleri gönder
                if (snapshot != null) trySend(snapshot.documents)
            }
        // Akış kapanınca dinleyiciyi kaldır
        awaitClose { registration.remove() }
    }

    // Kullanıcının bekleyen isteklerini (gelen ve giden) canlı dinler. Alt çubuktaki sayılı nokta için kullanılır.
    // Sadece bekleyen kayıtlar okunur; bekleyen istek yoksa açılışta 1 okuma sayılır.
    // Firestore iki koşulu tek alanlı indexleri birleştirerek çalıştırır, bileşik index gerekmez.
    fun observePendingFriendships(uid: String): Flow<List<DocumentSnapshot>> = callbackFlow {
        // Kullanıcının üye olduğu ve beklemedeki kayıtlar (kural memberIds koşulunu ister)
        val registration = firestore.collection(FRIENDSHIPS)
            // memberIds listesinde kullanıcı var
            .whereArrayContains(FIELD_MEMBER_IDS, uid)
            // Beklemede
            .whereEqualTo(FIELD_STATUS, STATUS_PENDING)
            // Dinle
            .addSnapshotListener { snapshot, error ->
                // Hata varsa akışı hatayla kapat
                if (error != null) {
                    // Kapat
                    close(error)
                    // Dur
                    return@addSnapshotListener
                }
                // Belgeleri gönder
                if (snapshot != null) trySend(snapshot.documents)
            }
        // Akış kapanınca dinleyiciyi kaldır
        awaitClose { registration.remove() }
    }

    // Verilen kullanıcıların profillerini canlı dinler. Firestore "whereIn" sorgusu en fazla 30 kimlik aldığı için
    // kimlikler 30'arlık gruplara bölünür ve her grup tek bir sorguyla dinlenir (kişi başı bir dinleyici açılmaz).
    fun observeProfiles(uids: List<String>): Flow<List<DocumentSnapshot>> {
        // Kimlik yoksa boş liste
        if (uids.isEmpty()) return flowOf(emptyList())
        // Her 30'luk grup için bir dinleyici
        val chunks = uids.distinct().chunked(WHERE_IN_LIMIT).map { chunk -> observeProfileChunk(chunk) }
        // Grupların sonuçlarını tek listede birleştir
        return combine(chunks) { results -> results.flatMap { it } }
    }

    // En fazla 30 kimliklik bir grubun profillerini dinler
    private fun observeProfileChunk(uids: List<String>): Flow<List<DocumentSnapshot>> = callbackFlow {
        // Doküman adı listede olan profiller
        val registration = firestore.collection(FirestoreProfileDataSource.USERS)
            // Doküman adı (kullanıcı kimliği) bu gruptan biri
            .whereIn(FieldPath.documentId(), uids)
            // Dinle
            .addSnapshotListener { snapshot, error ->
                // Hata varsa akışı hatayla kapat
                if (error != null) {
                    // Kapat
                    close(error)
                    // Dur
                    return@addSnapshotListener
                }
                // Belgeleri gönder
                if (snapshot != null) trySend(snapshot.documents)
            }
        // Akış kapanınca dinleyiciyi kaldır
        awaitClose { registration.remove() }
    }

    // Arkadaşlık koduyla istek gönderir. Tek bir transaction içinde:
    // kodun sahibini bulur, aradaki kaydı okur ve duruma göre yeni istek yazar veya gelen isteği kabul eder.
    // Yeni istekte alıcının gelen kutusuna da bir not bırakılır (bildirim için). myNick: gönderenin takma adı.
    // Aynı kişiye bir saat içinde ikinci istek notu kurallarca reddedilir (PERMISSION_DENIED).
    suspend fun addByCode(uid: String, myNick: String, code: String): AddFriendResult {
        // Kodun adresi
        val codeReference = firestore.collection(FirestoreProfileDataSource.FRIEND_CODES).document(code)
        // Transaction (internet yoksa hata verir, sıraya alınmaz)
        return firestore.runTransaction { transaction ->
            // Kodun sahibi (kod yoksa kullanıcı da yok)
            val otherUid = transaction.get(codeReference).getString(FirestoreProfileDataSource.FIELD_UID)
                // Kod yok
                ?: return@runTransaction AddFriendResult.NOT_FOUND
            // Kendi kodu
            if (otherUid == uid) return@runTransaction AddFriendResult.SELF
            // İkisinin arasındaki kaydın adresi
            val pairReference = friendship(uid, otherUid)
            // Kayıt (yoksa exists false)
            val pair = transaction.get(pairReference)
            // Kayıt yoksa yeni istek yaz
            if (!pair.exists()) {
                // Yeni istek
                transaction.set(
                    // Kayıt adresi
                    pairReference,
                    // Alanlar (kuraldaki 4 alan)
                    mapOf(
                        // İki kişi
                        FIELD_MEMBER_IDS to listOf(uid, otherUid),
                        // İsteği gönderen
                        FIELD_REQUESTER_ID to uid,
                        // Beklemede
                        FIELD_STATUS to STATUS_PENDING,
                        // Oluşturma anı sunucu saatiyle
                        FIELD_CREATED_AT to FieldValue.serverTimestamp()
                    )
                )
                // Alıcının gelen kutusuna istek notu
                transaction.set(
                    // users/{alıcı}/nudges/{ben}
                    nudges(otherUid).document(uid),
                    // Alanlar
                    mapOf(
                        // Tür: istek
                        FIELD_KIND to KIND_REQUEST,
                        // Gönderilme anı sunucu saatiyle
                        FIELD_SENT_AT to FieldValue.serverTimestamp(),
                        // Gönderenin takma adı (kural profildeki adla aynı olduğunu doğrular)
                        FIELD_FROM_NICK to myNick
                    )
                )
                // Gönderildi
                return@runTransaction AddFriendResult.SENT
            }
            // Zaten arkadaşlar
            if (pair.getString(FIELD_STATUS) == STATUS_ACCEPTED) return@runTransaction AddFriendResult.ALREADY_FRIENDS
            // İsteği bu kullanıcı göndermişse zaten istenmiş
            if (pair.getString(FIELD_REQUESTER_ID) == uid) return@runTransaction AddFriendResult.ALREADY_REQUESTED
            // Karşı taraf istek göndermişti: kabul et
            transaction.update(pairReference, acceptFields())
            // Kabul edildi
            AddFriendResult.ACCEPTED_INCOMING
        }.await()
    }

    // Gelen isteği kabul eder (kurallar sadece isteği almış kişinin kabul etmesine izin verir)
    suspend fun accept(uid: String, otherUid: String) {
        // Durumu ACCEPTED yap
        friendship(uid, otherUid).update(acceptFields()).await()
    }

    // İki kişi kabul edilmiş arkadaş mı: kaydı bir kez okur (1 okuma). Önbellekte varsa oradan gelebilir.
    suspend fun isAccepted(uid: String, otherUid: String): Boolean =
        // Kaydı oku, durumuna bak
        friendship(uid, otherUid).get().await().getString(FIELD_STATUS) == STATUS_ACCEPTED

    // Arkadaşlık kaydını siler: isteği reddetmek, gönderilen isteği geri almak ve arkadaşlıktan çıkarmak aynı iştir
    suspend fun delete(uid: String, otherUid: String) {
        // Kaydı sil
        friendship(uid, otherUid).delete().await()
    }

    // Dürtme gönderir: alıcının altındaki, bu gönderene ait tek dokümanın üzerine yazar ve aynı transaction'da
    // gönderenin günlük dürtme sayacını artırır. Kendi profilini okur (1 okuma).
    // Kurallar aynı kişiye bir saat dolmadıysa veya günlük 10 dürtme dolduysa reddeder (PERMISSION_DENIED).
    // Dönen değer: gönderildiyse true, günlük hak telefondaki sayaca göre zaten dolmuşsa false (hiçbir şey yazılmaz).
    suspend fun sendNudge(fromUid: String, fromNick: String, toUid: String, message: String, day: Long, maxPerDay: Int): Boolean {
        // Gönderenin profili
        val profileReference = firestore.collection(FirestoreProfileDataSource.USERS).document(fromUid)
        // Transaction
        return firestore.runTransaction { transaction ->
            // Profili sunucudan oku
            val profile = transaction.get(profileReference)
            // Bugünkü dürtme sayısı (gün değiştiyse 0)
            val usedToday = if ((profile.get(FirestoreProfileDataSource.FIELD_NUDGE_DAY) as? Number)?.toLong() == day) {
                // Kayıtlı sayı
                (profile.get(FirestoreProfileDataSource.FIELD_NUDGES_TODAY) as? Number)?.toInt() ?: 0
            } else 0
            // Hak dolduysa yazma
            if (usedToday >= maxPerDay) return@runTransaction false
            // Alıcının gelen kutusundaki gönderen dokümanı
            transaction.set(
                // users/{alıcı}/nudges/{gönderen}
                nudges(toUid).document(fromUid),
                // Alanlar
                mapOf(
                    // Tür: dürtme
                    FIELD_KIND to KIND_NUDGE,
                    // Gönderilme anı sunucu saatiyle
                    FIELD_SENT_AT to FieldValue.serverTimestamp(),
                    // Mesajın adı
                    FIELD_MESSAGE to message,
                    // Gönderenin takma adı (kural profildeki adla aynı olduğunu doğrular)
                    FIELD_FROM_NICK to fromNick
                ) + profile.senderLook()
            )
            // Günlük sayaç
            transaction.update(
                // Profil
                profileReference,
                // Alanlar
                mapOf(
                    // Gün
                    FirestoreProfileDataSource.FIELD_NUDGE_DAY to day,
                    // Sayı
                    FirestoreProfileDataSource.FIELD_NUDGES_TODAY to (usedToday + 1).toLong()
                )
            )
            // Gönderildi
            true
        }.await()
    }

    // Dürtme gönderen arkadaşa teşekkür notu yazar: users/{alıcı}/nudges/{gönderen}_thanks. Dürtme dokümanından
    // ayrıdır, bu yüzden dürtmenin saatlik sınırını etkilemez. Aynı transaction'da günlük dürtme sayacı artar.
    // Kendi profilini okur (1 okuma). Kurallar son 24 saatte o kişiden dürtme gelmediyse, bu dürtmeye zaten
    // teşekkür edildiyse veya günlük hak dolduysa reddeder.
    // Dönen değer: gönderildiyse true, günlük hak telefondaki sayaca göre zaten dolmuşsa false.
    suspend fun sendThanks(fromUid: String, toUid: String, fromNick: String, day: Long, maxPerDay: Int): Boolean {
        // Gönderenin profili
        val profileReference = firestore.collection(FirestoreProfileDataSource.USERS).document(fromUid)
        // Transaction
        return firestore.runTransaction { transaction ->
            // Profili sunucudan oku
            val profile = transaction.get(profileReference)
            // Bugünkü dürtme sayısı (gün değiştiyse 0)
            val usedToday = if ((profile.get(FirestoreProfileDataSource.FIELD_NUDGE_DAY) as? Number)?.toLong() == day) {
                // Kayıtlı sayı
                (profile.get(FirestoreProfileDataSource.FIELD_NUDGES_TODAY) as? Number)?.toInt() ?: 0
            } else 0
            // Hak dolduysa yazma
            if (usedToday >= maxPerDay) return@runTransaction false
            // Alıcının gelen kutusundaki teşekkür dokümanı
            transaction.set(
                // users/{alıcı}/nudges/{gönderen}_thanks
                nudges(toUid).document(fromUid + THANKS_SUFFIX),
                // Alanlar
                mapOf(
                    // Tür: teşekkür
                    FIELD_KIND to KIND_THANKS,
                    // Gönderilme anı sunucu saatiyle
                    FIELD_SENT_AT to FieldValue.serverTimestamp(),
                    // Gönderenin takma adı
                    FIELD_FROM_NICK to fromNick
                ) + profile.senderLook()
            )
            // Günlük sayaç
            transaction.update(
                // Profil
                profileReference,
                // Alanlar
                mapOf(
                    // Gün
                    FirestoreProfileDataSource.FIELD_NUDGE_DAY to day,
                    // Sayı
                    FirestoreProfileDataSource.FIELD_NUDGES_TODAY to (usedToday + 1).toLong()
                )
            )
            // Gönderildi
            true
        }.await()
    }

    // Gönderenin profilindeki element ve avatar, olduğu gibi (kural profildekiyle aynı olmasını ister).
    // Alıcı gösterimde avatarı çizmek için ayrıca profil okumaz. Alan yoksa nota da yazılmaz.
    private fun DocumentSnapshot.senderLook(): Map<String, Any> = inboxSenderLook()

    // Bir arkadaşı Örümcek sayacına ekler: users/{ben}/friendLog/{o} kaydı bir kez oluşturulur ve sayaç bir artar.
    // Kayıt silinemediği için aynı kişi ikinci kez sayılmaz. 2 okuma (kayıt ve profil), 2 yazma.
    // Dönen değer: sayıldıysa veya zaten sayılmışsa true.
    // newTitles: sayaç artınca kazanılacak unvanları hesaplayan fonksiyon (eski unvanlar, yeni sayı) -> yazılacak liste veya null
    suspend fun logFriend(uid: String, otherUid: String, titlesFor: (DocumentSnapshot, Int) -> List<String>?): Boolean {
        // Profil
        val profileReference = firestore.collection(FirestoreProfileDataSource.USERS).document(uid)
        // Kayıt
        val logReference = profileReference.collection(FRIEND_LOG).document(otherUid)
        // Transaction
        return firestore.runTransaction { transaction ->
            // Kayıt var mı
            if (transaction.get(logReference).exists()) return@runTransaction true
            // Profil
            val profile = transaction.get(profileReference)
            // Yeni sayı
            val count = ((profile.get(FirestoreProfileDataSource.FIELD_FRIEND_COUNT) as? Number)?.toInt() ?: 0) + 1
            // Kaydı oluştur
            transaction.set(logReference, mapOf(FIELD_CREATED_AT to FieldValue.serverTimestamp()))
            // Profil alanları
            val update = mutableMapOf<String, Any>(
                // Sayaç
                FirestoreProfileDataSource.FIELD_FRIEND_COUNT to count.toLong(),
                // Hangi kayıtla arttığı (kural bu kaydı bulur)
                FirestoreProfileDataSource.FIELD_LAST_FRIEND_LOG to otherUid
            )
            // Yeni unvan varsa
            titlesFor(profile, count)?.let { update[FirestoreProfileDataSource.FIELD_TITLES] = it }
            // Profili güncelle
            transaction.update(profileReference, update)
            // Sayıldı
            true
        }.await()
    }

    // Verilen andan sonra gelen dürtmeleri canlı dinler (uygulama açıkken). Yeni dürtme yoksa okuma harcanmaz,
    // sadece dinleyici açılırken bir okuma sayılır.
    fun observeNudgesSince(uid: String, sinceMillis: Long): Flow<List<DocumentSnapshot>> = callbackFlow {
        // Sorgu
        val registration = nudgesSince(uid, sinceMillis)
            // Dinle
            .addSnapshotListener { snapshot, error ->
                // Hata varsa akışı hatayla kapat
                if (error != null) {
                    // Kapat
                    close(error)
                    // Dur
                    return@addSnapshotListener
                }
                // Belgeleri gönder
                if (snapshot != null) trySend(snapshot.documents)
            }
        // Akış kapanınca dinleyiciyi kaldır
        awaitClose { registration.remove() }
    }

    // Verilen andan sonra gelen dürtmeleri bir kez sunucudan okur (arka plan kontrolü)
    suspend fun fetchNudgesSince(uid: String, sinceMillis: Long): List<DocumentSnapshot> =
        // Sorguyu çalıştır ve belgeleri döndür
        nudgesSince(uid, sinceMillis).get().await().documents

    // Verilen andan sonra gönderilmiş dürtmelerin sorgusu
    private fun nudgesSince(uid: String, sinceMillis: Long): Query =
        // Kullanıcının dürtme kutusu
        nudges(uid).whereGreaterThan(FIELD_SENT_AT, Timestamp(Date(sinceMillis)))

    // Kabul yazmasının alanları
    private fun acceptFields(): Map<String, Any> = mapOf(
        // Arkadaşlar
        FIELD_STATUS to STATUS_ACCEPTED,
        // Kabul anı sunucu saatiyle
        FIELD_ACCEPTED_AT to FieldValue.serverTimestamp()
    )

    // İki kişi arasındaki arkadaşlık kaydının adresi
    private fun friendship(uid: String, otherUid: String) =
        // friendships/{a_b}
        firestore.collection(FRIENDSHIPS).document(friendshipId(uid, otherUid))

    // Kullanıcının dürtme kutusu
    private fun nudges(uid: String) =
        // users/{uid}/nudges
        firestore.collection(FirestoreProfileDataSource.USERS).document(uid).collection(NUDGES)

    // Sınıfa ait sabit değerler
    companion object {
        // Arkadaşlık kayıtları koleksiyonu
        const val FRIENDSHIPS = "friendships"
        // Gelen kutusu alt koleksiyonu
        const val NUDGES = "nudges"
        // Örümcek sayacına eklenen arkadaşlar
        const val FRIEND_LOG = "friendLog"
        // Gelen kutusundaki notun türü
        const val FIELD_KIND = "kind"
        // Dürtme
        const val KIND_NUDGE = "NUDGE"
        // Ortak oda daveti
        const val KIND_INVITE = "INVITE"
        // Davet notunun doküman adındaki ara ek: {gönderen}_invite_{oda}
        const val INVITE_INFIX = "_invite_"
        // Davet notundaki oda kimliği
        const val FIELD_ROOM_ID = "roomId"
        // Davet notundaki oda adı
        const val FIELD_ROOM_NAME = "roomName"
        // Arkadaşlık isteği
        const val KIND_REQUEST = "REQUEST"
        // Teşekkür notu
        const val KIND_THANKS = "THANKS"
        // Teşekkür dokümanının adının sonu (gönderenin kimliğinin arkasına eklenir)
        const val THANKS_SUFFIX = "_thanks"
        // Gönderenin elementi
        const val FIELD_FROM_ELEMENT = "fromElement"
        // Gönderenin avatarı
        const val FIELD_FROM_AVATAR = "fromAvatar"
        // İki kişinin kimlikleri
        const val FIELD_MEMBER_IDS = "memberIds"
        // İsteği gönderen
        const val FIELD_REQUESTER_ID = "requesterId"
        // Durum
        const val FIELD_STATUS = "status"
        // Oluşturma anı
        const val FIELD_CREATED_AT = "createdAt"
        // Kabul anı
        const val FIELD_ACCEPTED_AT = "acceptedAt"
        // Bekleyen istek
        const val STATUS_PENDING = "PENDING"
        // Arkadaşlar
        const val STATUS_ACCEPTED = "ACCEPTED"
        // Dürtmenin gönderilme anı
        const val FIELD_SENT_AT = "sentAt"
        // Dürtmenin mesajı
        const val FIELD_MESSAGE = "message"
        // Gönderenin takma adı
        const val FIELD_FROM_NICK = "fromNick"
        // whereIn sorgusunun alabileceği en fazla değer
        private const val WHERE_IN_LIMIT = 30

        // İki kullanıcının arkadaşlık kaydının adı: kimlikler alfabetik sırayla, araya alt çizgi.
        // Firebase kimliklerinde alt çizgi olmadığı için kurallar adı bölerek iki kişiyi bulabilir.
        fun friendshipId(a: String, b: String): String = if (a < b) "${a}_$b" else "${b}_$a"

        // Hata kuralların reddi mi (dürtmede "bir saat dolmadı" anlamına gelir)
        fun isPermissionDenied(error: Throwable): Boolean =
            // Firestore hatası ve kodu PERMISSION_DENIED
            (error as? FirebaseFirestoreException)?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
    }
}

// Gönderenin profilindeki element ve avatar, olduğu gibi (kural profildekiyle aynı olmasını ister).
// Alıcı gösterimde avatarı çizmek için ayrıca profil okumaz. Alan yoksa nota da yazılmaz. Dürtme, teşekkür ve davet notları kullanır.
internal fun DocumentSnapshot.inboxSenderLook(): Map<String, Any> = buildMap {
    // Element
    get(FirestoreProfileDataSource.FIELD_ELEMENT)?.let { put(FirestoreSocialDataSource.FIELD_FROM_ELEMENT, it) }
    // Avatar haritası
    get(FirestoreProfileDataSource.FIELD_AVATAR)?.let { put(FirestoreSocialDataSource.FIELD_FROM_AVATAR, it) }
}
