package com.rabis.yakamoz.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.rabis.yakamoz.domain.usecase.BoardAlarm
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

// Telefonda kurulu pano alarmlarının listesi ve her odanın en son hangi değişikliğe göre senkronlandığı.
// Telefon yeniden başlayınca alarmlar bu listeden tekrar kurulur. Kullanıcı başına ayrı tutulur.
@Singleton
class BoardAlarmStore @Inject constructor(
    // Uygulamanın ayar dosyası
    private val dataStore: DataStore<Preferences>
) {

    // JSON çevirici (bilinmeyen alanlar yok sayılır, eski sürümle uyumlu kalsın)
    private val json = Json { ignoreUnknownKeys = true }

    // Kayıtlı durumu okur (yoksa veya bozuksa boş)
    suspend fun read(uid: String): BoardAlarmState =
        // Metni oku ve çöz
        dataStore.data.first()[key(uid)]?.let { text -> runCatching { json.decodeFromString(BoardAlarmState.serializer(), text) }.getOrNull() } ?: BoardAlarmState()

    // Durumu yazar
    suspend fun write(uid: String, state: BoardAlarmState) {
        // JSON olarak yaz
        dataStore.edit { preferences -> preferences[key(uid)] = json.encodeToString(BoardAlarmState.serializer(), state) }
    }

    // Kullanıcının anahtarı
    private fun key(uid: String) = stringPreferencesKey("board_alarms_$uid")
}

// Kayıtlı pano alarm durumu
@Serializable
data class BoardAlarmState(
    // Kurulu alarmlar
    val alarms: List<BoardAlarm> = emptyList(),
    // Oda başına son senkronlanan alarmsChangedAt değeri (milisaniye)
    val syncedChanges: Map<String, Long> = emptyMap()
)
