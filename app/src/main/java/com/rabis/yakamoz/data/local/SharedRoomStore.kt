package com.rabis.yakamoz.data.local

import com.rabis.yakamoz.domain.model.ContainerIds
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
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

    // Bu odada eski (pano öncesi) kendi ögelerinin bir kez silinip silinmediği
    suspend fun legacyCleaned(uid: String, roomId: String): Boolean = dataStore.data.first()[legacyKey(uid, roomId)] == true

    // Bu odada eski ögelerin silindiğini kaydeder
    suspend fun markLegacyCleaned(uid: String, roomId: String) {
        // Değeri yaz
        dataStore.edit { preferences -> preferences[legacyKey(uid, roomId)] = true }
    }

    // Kullanıcının bilinen odalarının anahtarı
    private fun knownKey(uid: String) = stringSetPreferencesKey("shared_rooms_$uid")

    // Eski öge temizliğinin anahtarı (kullanıcı ve oda başına)
    private fun legacyKey(uid: String, roomId: String) = booleanPreferencesKey("room_legacy_cleaned_${uid}_$roomId")
}
