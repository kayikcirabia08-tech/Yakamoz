package com.rabis.yakamoz.data.mapper

import com.google.firebase.firestore.DocumentSnapshot
import com.rabis.yakamoz.data.remote.FirestoreContainerDataSource as Remote
import com.rabis.yakamoz.domain.model.RoomWall
import com.rabis.yakamoz.domain.model.SharedRoom

// Firestore'daki oda dokümanını ortak oda modeline çevirir. Ortak oda değilse (kişisel konteyner) veya bozuksa null.
fun DocumentSnapshot.toSharedRoom(): SharedRoom? {
    // Doküman yoksa oda yok
    if (!exists()) return null
    // Sadece davetle girilen ortak odalar
    if (getString(Remote.FIELD_TYPE) != Remote.TYPE_PRIVATE) return null
    // Kurucu yoksa bozuk
    val ownerId = getString(Remote.FIELD_OWNER_ID) ?: return null
    // Modeli oluştur
    return SharedRoom(
        // Kimlik
        id = id,
        // Ad
        name = getString(Remote.FIELD_NAME).orEmpty(),
        // Kurucu
        ownerId = ownerId,
        // Üyeler
        memberIds = stringList(Remote.FIELD_MEMBER_IDS),
        // Davetliler
        invitedIds = stringList(Remote.FIELD_INVITED_IDS),
        // Koltuk sayısı (bozuksa en az 1)
        capacity = ((get(Remote.FIELD_CAPACITY) as? Number)?.toInt() ?: 1).coerceAtLeast(1),
        // Duvar rengi (tanınmazsa temanın rengi)
        wall = RoomWall.entries.firstOrNull { it.name == getString(Remote.FIELD_WALL) } ?: RoomWall.THEME,
        // Silindi mi
        deleted = getBoolean(Remote.FIELD_DELETED) == true,
        // Etkinlik ve hatırlatmaların son değiştiği an (alarmların yeniden okunması gerekip gerekmediği)
        alarmsChangedAtMillis = getTimestamp(Remote.FIELD_ALARMS_CHANGED_AT)?.toDate()?.time
    )
}

// Bir metin listesi alanını okur (yoksa boş)
private fun DocumentSnapshot.stringList(field: String): List<String> =
    // Listedeki metinler
    (get(field) as? List<*>)?.filterIsInstance<String>().orEmpty()
