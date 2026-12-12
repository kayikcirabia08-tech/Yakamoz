package com.rabis.yakamoz.data.local

import com.rabis.yakamoz.domain.model.ContainerIds
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

// Ortak odalarla ilgili telefonda tutulan küçük kayıtlar (Firestore'a yazılmaz):
// kullanıcının üye olduğu bilinen odalar (çıkarıldığını fark edip kendi ögelerini silmek için) ve
// her odada yeni öge eklerken en son seçilen görünürlük.
@Singleton
class SharedRoomStore @Inject constructor(
    // Uygulamanın ayarlar dosyası (Hilt verir)
    private val dataStore: DataStore<Preferences>
) {

    // Kullanıcının üye olduğu bilinen odaların kimlikleri
    suspend fun knownRooms(uid: String): Set<String> = dataStore.data.first()[knownKey(uid)].orEmpty()

    // Bilinen odaları kaydeder
    suspend fun setKnownRooms(uid: String, roomIds: Set<String>) {
        // Kümeyi yaz
        dataStore.edit { preferences -> preferences[knownKey(uid)] = roomIds.filterNot { ContainerIds.isPersonal(it) }.toSet() }
    }

    // Bir odadan ayrılındığını kaydeder (bilinen odalardan çıkar)
    suspend fun forgetRoom(uid: String, roomId: String) {
        // Kümeden çıkar
        dataStore.edit { preferences -> preferences[knownKey(uid)] = preferences[knownKey(uid)].orEmpty() - roomId }
    }

    // Bu odada en son seçilen görünürlüğün adı (hiç seçilmediyse null)
    suspend fun lastVisibility(roomId: String): String? = dataStore.data.first()[visibilityKey(roomId)]

    // Bu odada seçilen görünürlüğü kaydeder
    suspend fun setLastVisibility(roomId: String, visibility: String) {
        // Değeri yaz
        dataStore.edit { preferences -> preferences[visibilityKey(roomId)] = visibility }
    }

    // Kullanıcının bilinen odalarının anahtarı
    private fun knownKey(uid: String) = stringSetPreferencesKey("shared_rooms_$uid")

    // Odanın son görünürlüğünün anahtarı
    private fun visibilityKey(roomId: String) = stringPreferencesKey("room_visibility_$roomId")
}
