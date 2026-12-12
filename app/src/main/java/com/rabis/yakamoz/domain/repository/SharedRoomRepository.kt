package com.rabis.yakamoz.domain.repository

import com.rabis.yakamoz.domain.model.ItemVisibility
import com.rabis.yakamoz.domain.model.RoomActionResult
import com.rabis.yakamoz.domain.model.RoomWall
import com.rabis.yakamoz.domain.model.RoomsState
import com.rabis.yakamoz.domain.model.SharedRoom
import kotlinx.coroutines.flow.Flow

// Ortak odaların (arkadaşlarla birlikte çalışılan konteynerlar) işlemleri. Firestore'u bilmez.
interface SharedRoomRepository {

    // Kullanıcının üye olduğu ortak odaları canlı dinler (silinmiş olarak işaretlenmişler dahil)
    fun observeRooms(uid: String): Flow<RoomsState>

    // Kullanıcının davet edildiği ve henüz cevaplamadığı odaları canlı dinler
    fun observeInvites(uid: String): Flow<List<SharedRoom>>

    // Tek bir ortak odayı canlı dinler (oda yoksa, okunamazsa veya ortak oda değilse null)
    fun observeRoom(roomId: String): Flow<SharedRoom?>

    // Kullanıcının üye olduğu ortak odaları sadece telefondaki önbellekten okur (okuma maliyeti yok)
    suspend fun roomsFromCache(uid: String): List<SharedRoom>

    // Yeni oda kurar, başarılıysa odanın kimliğini döndürür
    suspend fun createRoom(uid: String, name: String, capacity: Int, wall: RoomWall): String?

    // Bir arkadaşı odaya davet eder
    suspend fun invite(ownerUid: String, roomId: String, friendUid: String): RoomActionResult

    // Daveti kabul eder
    suspend fun accept(uid: String, roomId: String): RoomActionResult

    // Daveti reddeder (davetli) veya geri alır (kurucu)
    suspend fun removeInvite(roomId: String, invitedUid: String): RoomActionResult

    // Odadan ayrılır: önce kendi ögelerini siler, sonra üye listesinden çıkar
    suspend fun leave(uid: String, roomId: String): RoomActionResult

    // Kurucu bir üyeyi çıkarır (çıkarılanın ögelerini kendi uygulaması siler)
    suspend fun removeMember(roomId: String, memberUid: String): RoomActionResult

    // Kurucu odayı siler: kendi ögelerini siler, odayı silindi olarak işaretler (tek başınaysa dokümanı siler)
    suspend fun deleteRoom(uid: String, room: SharedRoom): RoomActionResult

    // Oda listesi her geldiğinde çağrılır: silinmiş odalardan ve çıkarıldığı odalardan kendi ögelerini siler,
    // silinmiş odalardan ayrılır (son üyeyse dokümanı siler). Yapılacak bir şey yoksa yazma da okuma da yapmaz.
    suspend fun cleanUp(uid: String, rooms: List<SharedRoom>)

    // Bu odada yeni öge eklerken en son seçilen görünürlük (hiç seçilmediyse gruba açık)
    suspend fun lastVisibility(roomId: String): ItemVisibility

    // Bu odada seçilen görünürlüğü hatırlar
    suspend fun rememberVisibility(roomId: String, visibility: ItemVisibility)
}
