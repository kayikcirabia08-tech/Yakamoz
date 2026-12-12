package com.rabis.yakamoz.domain.repository

import com.rabis.yakamoz.domain.model.AddFriendResult
import com.rabis.yakamoz.domain.model.Friendship
import com.rabis.yakamoz.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

// Arkadaşlık işlemlerinin arayüzü. Firestore'u bilmez.
interface FriendRepository {

    // Kullanıcının bütün arkadaşlık kayıtlarını (gelen, giden istekler ve arkadaşlar) canlı yayar.
    // Okunamazsa akış hatayla biter.
    fun observeFriendships(uid: String): Flow<List<Friendship>>

    // Bekleyen istekleri (gelen ve giden) canlı yayar. Okunamazsa akış hatayla biter.
    fun observePendingRequests(uid: String): Flow<List<Friendship>>

    // Verilen kullanıcıların profillerini canlı yayar (kimlik -> profil). Okunamayan profiller listede olmaz.
    fun observeProfiles(uids: List<String>): Flow<Map<String, UserProfile>>

    // Arkadaşlık koduyla istek gönderir (kod tireli, tiresiz, büyük veya küçük harfle yazılabilir).
    // myNick: kullanıcının takma adı (alıcının bildiriminde görünür)
    suspend fun addByCode(uid: String, myNick: String, rawCode: String): AddFriendResult

    // Arkadaşları Örümcek sayacına ekler (her kişi bir kez sayılır). Bu telefonda sayılmış olanlar atlanır.
    suspend fun syncFriendCount(uid: String, friendUids: List<String>)

    // Gelen isteği kabul eder. Başarılıysa true.
    suspend fun accept(uid: String, otherUid: String): Boolean

    // İsteği reddeder, gönderilen isteği geri alır veya arkadaşlıktan çıkarır. Başarılıysa true.
    suspend fun remove(uid: String, otherUid: String): Boolean

    // İki kişi kabul edilmiş arkadaş mı (1 okuma; okunamazsa false)
    suspend fun isFriend(uid: String, otherUid: String): Boolean
}
