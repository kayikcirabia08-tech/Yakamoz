package com.rabis.yakamoz.data.local

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.rabis.yakamoz.domain.model.FocusSettings
import com.rabis.yakamoz.domain.model.FocusTimer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

// Odak sayacının telefondaki kaydı: süre seçimi, sayacın durumu ve bir kez gösterilen izin açıklamaları.
// Ayarlardan ayrı bir dosyadadır, çünkü sayaç sık yazılır ve tema gibi ayarları etkilememeli.
// Sayacın durumu JSON metni olarak tek anahtarda tutulur, böylece tüm alanlar her zaman birlikte değişir.
@Singleton
class FocusDataStore @Inject constructor(
    // Dosya yolunu bulmak için uygulama bağlamı
    @ApplicationContext context: Context
) {

    // Sayacın kendi DataStore dosyası (sınıf tek olduğu için dosya da bir kez açılır)
    private val dataStore: DataStore<Preferences> = PreferenceDataStoreFactory.create(
        // Dosya bozulursa sayaç sıfırlansın, uygulama çökmesin
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        // Dosyanın adı
        produceFile = { context.preferencesDataStoreFile(FILE_NAME) }
    )

    // JSON çevirici: uygulamanın eski sürümünde olmayan alanlar okunurken hata vermesin
    private val json = Json { ignoreUnknownKeys = true }

    // Okuma hatalarına karşı korunmuş akış
    private val safeData: Flow<Preferences> = dataStore.data
        // Dosya okunamazsa boş kayıtla devam et
        .catch { error ->
            // Sadece dosya okuma hatası
            if (error is IOException) emit(emptyPreferences()) else throw error
        }

    // Süre seçimi (kayıt yoksa 25/5)
    val settings: Flow<FocusSettings> = safeData
        // JSON'u modele çevir
        .map { preferences -> decode(preferences[SETTINGS_KEY]) ?: FocusSettings() }
        // Aynı değer tekrar yayılmasın
        .distinctUntilChanged()

    // Sayacın durumu (kayıt yoksa hazır bir odak)
    val timer: Flow<FocusTimer> = safeData
        // JSON'u modele çevir
        .map { preferences -> decode(preferences[TIMER_KEY]) ?: FocusTimer() }
        // Aynı değer tekrar yayılmasın
        .distinctUntilChanged()

    // Bildirim izni bir kez soruldu mu
    val notificationPermissionAsked: Flow<Boolean> = safeData
        // Kayıt yoksa sorulmadı
        .map { preferences -> preferences[NOTIFICATION_ASKED_KEY] ?: false }
        // Aynı değer tekrar yayılmasın
        .distinctUntilChanged()

    // Tam vaktinde alarm açıklaması kapatıldı mı
    val exactAlarmNoticeDismissed: Flow<Boolean> = safeData
        // Kayıt yoksa kapatılmadı
        .map { preferences -> preferences[EXACT_ALARM_NOTICE_KEY] ?: false }
        // Aynı değer tekrar yayılmasın
        .distinctUntilChanged()

    // Süre seçimini kaydeder
    suspend fun saveSettings(settings: FocusSettings) {
        // Dosyayı düzenle
        dataStore.edit { preferences ->
            // JSON olarak yaz
            preferences[SETTINGS_KEY] = json.encodeToString(FocusSettings.serializer(), settings)
        }
    }

    // Sayacın durumunu kaydeder
    suspend fun saveTimer(timer: FocusTimer) {
        // Dosyayı düzenle
        dataStore.edit { preferences ->
            // JSON olarak yaz
            preferences[TIMER_KEY] = json.encodeToString(FocusTimer.serializer(), timer)
        }
    }

    // Bildirim izninin sorulduğunu kaydeder
    suspend fun markNotificationPermissionAsked() {
        // Dosyayı düzenle
        dataStore.edit { preferences ->
            // Soruldu
            preferences[NOTIFICATION_ASKED_KEY] = true
        }
    }

    // Tam vaktinde alarm açıklamasının kapatıldığını kaydeder
    suspend fun dismissExactAlarmNotice() {
        // Dosyayı düzenle
        dataStore.edit { preferences ->
            // Kapatıldı
            preferences[EXACT_ALARM_NOTICE_KEY] = true
        }
    }

    // JSON metnini modele çevirir; metin yoksa veya bozuksa null döner (varsayılan kullanılır)
    private inline fun <reified T> decode(text: String?): T? {
        // Kayıt yoksa
        if (text == null) return null
        // Çevirmeyi dene
        return try {
            // JSON'dan modele
            json.decodeFromString<T>(text)
        } catch (error: SerializationException) {
            // Bozuk kayıt: uyar ve varsayılanla devam et
            Log.w(TAG, "Odak kaydı okunamadı, varsayılan kullanıldı", error)
            // Varsayılan
            null
        } catch (error: IllegalArgumentException) {
            // Tanınmayan değer (ör. eski bir enum adı): uyar ve varsayılanla devam et
            Log.w(TAG, "Odak kaydında tanınmayan değer, varsayılan kullanıldı", error)
            // Varsayılan
            null
        }
    }

    // Sınıfa ait sabit değerler
    private companion object {
        // Logcat etiketi
        const val TAG = "FocusDataStore"

        // Dosyanın adı
        const val FILE_NAME = "focus"

        // Süre seçiminin anahtarı
        val SETTINGS_KEY = stringPreferencesKey("focus_settings")

        // Sayaç durumunun anahtarı
        val TIMER_KEY = stringPreferencesKey("focus_timer")

        // Bildirim izni sorulduğunun anahtarı
        val NOTIFICATION_ASKED_KEY = booleanPreferencesKey("notification_permission_asked")

        // Tam vaktinde alarm açıklamasının anahtarı
        val EXACT_ALARM_NOTICE_KEY = booleanPreferencesKey("exact_alarm_notice_dismissed")
    }
}
