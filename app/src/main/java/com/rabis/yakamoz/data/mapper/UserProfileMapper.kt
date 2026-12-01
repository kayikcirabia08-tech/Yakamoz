package com.rabis.yakamoz.data.mapper

import com.google.firebase.firestore.DocumentSnapshot
import com.rabis.yakamoz.data.remote.FirestoreProfileDataSource
import com.rabis.yakamoz.domain.model.Element
import com.rabis.yakamoz.domain.model.UserProfile

// Firestore'daki profil dokümanını UserProfile modeline çevirir.
// Zorunlu bir alan eksik veya bozuksa null döner (profil okunamadı sayılır).
fun DocumentSnapshot.toUserProfile(): UserProfile? {
    // Takma adı oku, yoksa çevirme
    val nick = getString(FirestoreProfileDataSource.FIELD_NICK) ?: return null
    // Arkadaşlık kodunu oku, yoksa çevirme
    val friendCode = getString(FirestoreProfileDataSource.FIELD_FRIEND_CODE) ?: return null
    // Element adını oku
    val elementName = getString(FirestoreProfileDataSource.FIELD_ELEMENT)
    // Adı Element değerine çevir, tanınmıyorsa çevirme
    val element = Element.entries.firstOrNull { it.name == elementName } ?: return null
    // Tüm alanlardan modeli oluştur
    return UserProfile(
        // Doküman adı kullanıcı kimliğidir
        uid = id,
        // Takma ad
        nick = nick,
        // Arkadaşlık kodu
        friendCode = friendCode,
        // Element
        element = element,
        // Element değiştirme hakkı kullanıldı mı (yoksa false)
        elementChanged = getBoolean(FirestoreProfileDataSource.FIELD_ELEMENT_CHANGED) ?: false,
        // Toplam puan (yoksa 0)
        totalPoints = getLong(FirestoreProfileDataSource.FIELD_TOTAL_POINTS) ?: 0L,
        // Aktif puan (yoksa 0)
        activePoints = getLong(FirestoreProfileDataSource.FIELD_ACTIVE_POINTS) ?: 0L,
        // Profil fotoğrafı sürümü (yoksa 0)
        avatarVersion = getLong(FirestoreProfileDataSource.FIELD_AVATAR_VERSION) ?: 0L,
        // Oluşturma zamanını milisaniyeye çevir (sunucu saati henüz gelmediyse null)
        createdAtMillis = getTimestamp(FirestoreProfileDataSource.FIELD_CREATED_AT)?.toDate()?.time
    )
}
