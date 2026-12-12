package com.rabis.yakamoz.data.repository

import com.rabis.yakamoz.domain.model.ContainerIds
import android.util.Log
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.rabis.yakamoz.data.local.SharedRoomStore
import com.rabis.yakamoz.data.mapper.toSharedRoom
import com.rabis.yakamoz.data.remote.FirestoreContainerDataSource
import com.rabis.yakamoz.data.remote.FirestoreBoardDataSource
import com.rabis.yakamoz.data.remote.FirestoreSharedRoomDataSource
import com.rabis.yakamoz.data.remote.InviteOutcome
import com.rabis.yakamoz.domain.model.RoomActionResult
import com.rabis.yakamoz.domain.model.RoomWall
import com.rabis.yakamoz.domain.model.RoomsState
import com.rabis.yakamoz.domain.model.SharedRoom
import com.rabis.yakamoz.domain.repository.SharedRoomRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import javax.inject.Singleton

// SharedRoomRepository'nin Firestore ile çalışan gerçek hali
@Singleton
class SharedRoomRepositoryImpl @Inject constructor(
    // Oda işlemleri
    private val dataSource: FirestoreSharedRoomDataSource,
    // Öge silme (temizlik)
    private val containerDataSource: FirestoreContainerDataSource,
    // Pano silme (oda tamamen silinirken)
    private val boardDataSource: FirestoreBoardDataSource,
    // Telefondaki kayıtlar
    private val store: SharedRoomStore
) : SharedRoomRepository {

    // Temizlik aynı anda iki kez çalışmasın diye kilit
    private val cleanUpMutex = Mutex()

    // Üye olunan odalar
    override fun observeRooms(uid: String): Flow<RoomsState> = dataSource.observeMemberRooms(uid)
        // Sonucu duruma çevir
        .map { result ->
            // Belgeler
            result.fold(
                // Başarılı: ortak odalar (kişisel konteyner ayıklanır)
                onSuccess = { documents -> RoomsState.Ready(documents.documents.mapNotNull { it.toSharedRoom() }, documents.fromServer) },
                // Hata
                onFailure = { error ->
                    // Günlüğe yaz
                    Log.w(TAG, "Rooms listen failed", error)
                    // Okunamadı
                    RoomsState.Failed
                }
            )
        }
        // İlk liste gelene kadar yükleniyor
        .onStart { emit(RoomsState.Loading) }
        // Aynı durum tekrar gelmesin
        .distinctUntilChanged()

    // Davetler: silinmemiş ve hâlâ davetli olunan odalar
    override fun observeInvites(uid: String): Flow<List<SharedRoom>> = dataSource.observeInvitedRooms(uid)
        // Sonucu listeye çevir (hata olursa boş liste)
        .map { result -> result.getOrNull().orEmpty().mapNotNull { it.toSharedRoom() }.filter { !it.deleted && uid in it.invitedIds } }
        // Aynı liste tekrar gelmesin
        .distinctUntilChanged()

    // Tek oda
    override fun observeRoom(roomId: String): Flow<SharedRoom?> = dataSource.observeRoom(roomId)
        // Sonucu modele çevir (hata veya oda yoksa null)
        .map { result -> result.getOrNull()?.toSharedRoom() }
        // Aynı oda tekrar gelmesin
        .distinctUntilChanged()

    // Önbellekteki odalar
    override suspend fun roomsFromCache(uid: String): List<SharedRoom> =
        // Silinmemiş ortak odalar
        dataSource.memberRoomsFromCache(uid).mapNotNull { it.toSharedRoom() }.filter { !it.deleted }

    // Sunucudaki odalar
    override suspend fun roomsFromServer(uid: String): List<SharedRoom>? = try {
        // Süre sınırıyla oku, silinmemiş ortak odalar
        withTimeout(TIMEOUT_MILLIS) { dataSource.memberRoomsFromServer(uid) }.mapNotNull { it.toSharedRoom() }.filter { !it.deleted }
    } catch (e: CancellationException) {
        // Zaman aşımı dışındaki iptaller yukarı iletilir
        if (e !is TimeoutCancellationException) throw e
        // Zaman aşımı
        null
    } catch (e: Exception) {
        // Okunamadı
        Log.w(TAG, "Rooms fetch failed", e)
        // Yok
        null
    }

    // Oda kurma
    override suspend fun createRoom(uid: String, name: String, capacity: Int, wall: RoomWall): String? = try {
        // Oda yazılır (internet yoksa zaman aşımıyla vazgeçilir)
        withTimeout(TIMEOUT_MILLIS) { dataSource.createRoom(uid, name.trim(), capacity, wall.name) }
            // Bu oda artık bilinen odalardan
            .also { roomId -> store.setKnownRooms(uid, store.knownRooms(uid) + roomId) }
    } catch (e: CancellationException) {
        // Zaman aşımı dışındaki iptaller yukarı iletilir
        if (e !is TimeoutCancellationException) throw e
        // Zaman aşımı
        null
    } catch (e: Exception) {
        // Günlüğe yaz
        Log.w(TAG, "Create room failed", e)
        // Kurulamadı
        null
    }

    // Davet
    override suspend fun invite(ownerUid: String, roomId: String, friendUid: String): RoomActionResult = run(
        // Kural reddederse büyük ihtimalle bu kişiye bir saat içinde davet gönderilmiştir
        deniedAs = RoomActionResult.TOO_SOON
    ) {
        // Transaction
        dataSource.invite(ownerUid, roomId, friendUid).toResult()
    }

    // Kabul
    override suspend fun accept(uid: String, roomId: String): RoomActionResult = run {
        // Transaction
        dataSource.accept(uid, roomId).toResult()
            // Katıldıysa bilinen odalara ekle
            .also { result -> if (result == RoomActionResult.SUCCESS) store.setKnownRooms(uid, store.knownRooms(uid) + roomId) }
    }

    // Davet reddetme veya geri alma
    override suspend fun removeInvite(roomId: String, invitedUid: String): RoomActionResult = run {
        // Tek yazma
        dataSource.removeInvite(roomId, invitedUid)
        // Başarılı
        RoomActionResult.SUCCESS
    }

    // Ayrılma
    override suspend fun leave(uid: String, roomId: String): RoomActionResult = run {
        // Önce kendi ögeleri silinir (üye olmadan da silinebilir ama sıra böyle daha temiz)
        containerDataSource.deleteOwnItems(roomId, uid)
        // Üye listesinden çık
        dataSource.removeMember(roomId, uid)
        // Bilinen odalardan çıkar
        store.forgetRoom(uid, roomId)
        // Başarılı
        RoomActionResult.SUCCESS
    }

    // Üye çıkarma
    override suspend fun removeMember(roomId: String, memberUid: String): RoomActionResult = run {
        // Tek yazma
        dataSource.removeMember(roomId, memberUid)
        // Başarılı
        RoomActionResult.SUCCESS
    }

    // Oda silme
    override suspend fun deleteRoom(uid: String, room: SharedRoom): RoomActionResult = run {
        // Önce kurucunun kendi ögeleri
        containerDataSource.deleteOwnItems(room.id, uid)
        // Tek başınaysa doküman doğrudan silinir, değilse silindi olarak işaretlenir
        if (room.memberIds == listOf(uid)) {
            // Önce pano (kurucu her pano dokümanını silebilir), sonra oda
            boardDataSource.deleteBoard(room.id)
            // Oda dokümanı
            dataSource.deleteRoomDocument(room.id)
        } else dataSource.markDeleted(room.id, uid)
        // Bilinen odalardan çıkar
        store.forgetRoom(uid, room.id)
        // Başarılı
        RoomActionResult.SUCCESS
    }

    // Temizlik
    override suspend fun cleanUp(uid: String, rooms: List<SharedRoom>) = cleanUpMutex.withLock {
        // Kişisel konteyner temizliğe hiçbir koşulda girmez
        val sharedOnly = rooms.filterNot { ContainerIds.isPersonal(it.id) }
        // Bilinen odalar (kişisel konteyner hariç)
        val known = store.knownRooms(uid).filterNot { ContainerIds.isPersonal(it) }.toSet()
        // Listede üye görünen odaların kimlikleri
        val listed = sharedOnly.map { it.id }.toSet()
        // Silinmiş olarak işaretlenmiş odalar
        val deletedRooms = sharedOnly.filter { it.deleted }
        // Bilinen ama artık listede olmayan odalar: kullanıcı çıkarılmış (veya oda tamamen silinmiş)
        val removed = known - listed
        // Temizliği bitmeyen odalar (bir sonraki listede tekrar denenir)
        val unfinished = mutableSetOf<String>()
        // Silinmiş odalar: kendi ögelerini sil, sonra ayrıl (son üyeyse dokümanı sil)
        deletedRooms.forEach { room ->
            // Dene
            val done = attempt {
                // Kendi ögeleri
                containerDataSource.deleteOwnItems(room.id, uid)
                // Son üye mi
                if (room.memberIds == listOf(uid)) {
                    // Son üye: önce pano (silinmiş odada üyeler pano dokümanlarını silebilir), sonra oda
                    boardDataSource.deleteBoard(room.id)
                    // Oda dokümanı
                    dataSource.deleteRoomDocument(room.id)
                } else dataSource.removeMember(room.id, uid)
            }
            // Bitmediyse hatırla
            if (!done) unfinished += room.id
        }
        // Çıkarıldığı odalar: sadece kendi ögelerini sil
        removed.forEach { roomId ->
            // Dene
            val done = attempt { containerDataSource.deleteOwnItems(roomId, uid) }
            // Bitmediyse hatırla
            if (!done) unfinished += roomId
        }
        // Ortak odalarda artık kişisel öge yok: pano öncesinden kalan kendi ögelerini her odada bir kez sil
        sharedOnly.filter { !it.deleted && !store.legacyCleaned(uid, it.id) }.forEach { room ->
            // Dene, başarılıysa bir daha deneme
            if (attempt { containerDataSource.deleteOwnItems(room.id, uid) }) store.markLegacyCleaned(uid, room.id)
        }
        // Yeni bilinen odalar: silinmemiş odalar ve temizliği bitmeyenler
        val nextKnown = sharedOnly.filter { !it.deleted }.map { it.id }.toSet() + unfinished
        // Değiştiyse kaydet
        if (nextKnown != known) store.setKnownRooms(uid, nextKnown)
    }

    // Temizlik adımını dener, başarılıysa true
    private suspend fun attempt(block: suspend () -> Unit): Boolean = try {
        // Zaman aşımıyla çalıştır
        withTimeout(TIMEOUT_MILLIS) { block() }
        // Başarılı
        true
    } catch (e: CancellationException) {
        // Zaman aşımı dışındaki iptaller yukarı iletilir
        if (e !is TimeoutCancellationException) throw e
        // Zaman aşımı
        false
    } catch (e: Exception) {
        // Günlüğe yaz
        Log.w(TAG, "Room clean up failed", e)
        // Başarısız
        false
    }

    // Bir oda işlemini çalıştırır ve hatayı sonuca çevirir
    private suspend fun run(
        // Kural reddederse dönülecek sonuç
        deniedAs: RoomActionResult = RoomActionResult.FAILED,
        // İşlem
        block: suspend () -> RoomActionResult
    ): RoomActionResult = try {
        // Zaman aşımıyla çalıştır (internet yokken yazmalar sunucuyu bekler)
        withTimeout(TIMEOUT_MILLIS) { block() }
    } catch (e: CancellationException) {
        // Zaman aşımı dışındaki iptaller yukarı iletilir
        if (e !is TimeoutCancellationException) throw e
        // Zaman aşımı: büyük ihtimalle internet yok
        RoomActionResult.NETWORK
    } catch (e: Exception) {
        // Günlüğe yaz
        Log.w(TAG, "Room action failed", e)
        // Hatanın türüne göre
        when {
            // İnternet
            e is FirebaseNetworkException -> RoomActionResult.NETWORK
            // Sunucuya ulaşılamadı
            e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.UNAVAILABLE -> RoomActionResult.NETWORK
            // Kural reddetti
            e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED -> deniedAs
            // Diğer
            else -> RoomActionResult.FAILED
        }
    }

    // Davet sonucunu genel sonuca çevirir
    private fun InviteOutcome.toResult(): RoomActionResult = when (this) {
        // Gönderildi veya katıldı
        InviteOutcome.SENT -> RoomActionResult.SUCCESS
        // Zaten üye veya davetli: yapılacak bir şey yok
        InviteOutcome.ALREADY -> RoomActionResult.SUCCESS
        // Dolu
        InviteOutcome.FULL -> RoomActionResult.FULL
        // Oda yok
        InviteOutcome.GONE -> RoomActionResult.GONE
    }

    // Sınıfa ait sabitler
    private companion object {
        // Günlük etiketi
        const val TAG = "SharedRoomRepository"
        // Bir işlemin en uzun süresi
        const val TIMEOUT_MILLIS = 15_000L
    }
}
