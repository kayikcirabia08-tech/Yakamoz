package com.rabis.yakamoz.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.rabis.yakamoz.domain.repository.SocialPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

// Sosyal ayarları uygulamanın ayarlar dosyasında (DataStore) tutar.
// Ayrıca Örümcek sayacına eklenmiş arkadaşları hatırlar, böylece her açılışta tekrar kontrol edilmez.
@Singleton
class SocialPreferencesStore @Inject constructor(
    // Uygulamanın ayarlar dosyası (Hilt verir)
    private val dataStore: DataStore<Preferences>
) : SocialPreferencesRepository {

    // Dürtme bildirimleri (varsayılan açık)
    override val nudgeNotificationsEnabled: Flow<Boolean> = dataStore.data.map { it[KEY_NOTIFY_NUDGES] ?: true }

    // İstek bildirimleri (varsayılan açık)
    override val requestNotificationsEnabled: Flow<Boolean> = dataStore.data.map { it[KEY_NOTIFY_REQUESTS] ?: true }

    // Dürtme bildirimlerini aç veya kapat
    override suspend fun setNudgeNotificationsEnabled(enabled: Boolean) {
        // Yaz
        dataStore.edit { it[KEY_NOTIFY_NUDGES] = enabled }
    }

    // İstek bildirimlerini aç veya kapat
    override suspend fun setRequestNotificationsEnabled(enabled: Boolean) {
        // Yaz
        dataStore.edit { it[KEY_NOTIFY_REQUESTS] = enabled }
    }

    // Sessizdeki arkadaşlar
    override fun mutedUids(uid: String): Flow<Set<String>> = dataStore.data.map { it[mutedKey(uid)].orEmpty() }

    // Sessize al veya sesini aç
    override suspend fun setMuted(uid: String, otherUid: String, muted: Boolean) {
        // Yaz
        dataStore.edit { preferences ->
            // Mevcut liste
            val current = preferences[mutedKey(uid)].orEmpty()
            // Ekle veya çıkar
            preferences[mutedKey(uid)] = if (muted) current + otherUid else current - otherUid
        }
    }

    // Örümcek sayacına eklenmiş arkadaşlar
    suspend fun loggedFriends(uid: String): Set<String> = dataStore.data.first()[loggedKey(uid)].orEmpty()

    // Bir arkadaşı sayılmış olarak işaretle
    suspend fun markFriendLogged(uid: String, otherUid: String) {
        // Yaz
        dataStore.edit { preferences -> preferences[loggedKey(uid)] = preferences[loggedKey(uid)].orEmpty() + otherUid }
    }

    // Kullanıcıya ait sessize alma anahtarı
    private fun mutedKey(uid: String) = stringSetPreferencesKey("muted_nudgers_$uid")

    // Kullanıcıya ait sayılmış arkadaşlar anahtarı
    private fun loggedKey(uid: String) = stringSetPreferencesKey("friend_log_$uid")

    // Sınıfa ait sabit değerler
    private companion object {
        // Dürtme bildirimi anahtarı
        val KEY_NOTIFY_NUDGES = booleanPreferencesKey("notify_nudges")
        // İstek bildirimi anahtarı
        val KEY_NOTIFY_REQUESTS = booleanPreferencesKey("notify_requests")
    }
}
