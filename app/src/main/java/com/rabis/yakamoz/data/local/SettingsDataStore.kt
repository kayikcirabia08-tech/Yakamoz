package com.rabis.yakamoz.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.rabis.yakamoz.domain.model.AppTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

// Yerel ayarları DataStore'a yazan ve okuyan sınıf.
// @Singleton: uygulama boyunca bu sınıftan tek bir nesne oluşturulur.
@Singleton
// @Inject: Hilt bu sınıfı oluştururken DataStore nesnesini kendisi verir
class SettingsDataStore @Inject constructor(
    // Hilt'in DataStoreModule üzerinden sağladığı tek DataStore nesnesi
    private val dataStore: DataStore<Preferences>
) {

    // Dosya okuma hatalarına karşı korunmuş ayar akışı. Tüm ayarlar buradan okunur.
    private val safeData: Flow<Preferences> = dataStore.data
        // Dosya okunurken hata olursa uygulama çökmesin, boş ayarlarla devam edilsin
        .catch { error ->
            // Sadece dosya okuma hatalarını yakala
            if (error is IOException) {
                // Boş ayarlar gönder, böylece varsayılan değerler kullanılır
                emit(emptyPreferences())
            } else {
                // Beklenmeyen başka bir hataysa gizleme, yukarı ilet
                throw error
            }
        }

    // Seçili temayı yayan akış
    val selectedTheme: Flow<AppTheme> = safeData
        // Kayıtlı yazıyı AppTheme değerine çevir
        .map { preferences ->
            // Kayıtlı tema adını oku (ör. "WATER"), hiç kayıt yoksa null gelir
            val savedName = preferences[THEME_KEY]
            // Ada uyan temayı bul, bulunamazsa (kayıt yok veya bozuk) varsayılan temayı kullan
            AppTheme.entries.firstOrNull { it.name == savedName } ?: AppTheme.DEFAULT
        }

    // Yeni temayı kalıcı olarak kaydeder
    suspend fun setTheme(theme: AppTheme) {
        // DataStore'daki ayarları güvenli şekilde düzenle
        dataStore.edit { preferences ->
            // Temanın adını yazı olarak kaydet (ör. "FIRE")
            preferences[THEME_KEY] = theme.name
        }
    }

    // En son oturum açan hesabın e-postasını yayan akış (kayıt yoksa null)
    val lastSignedInEmail: Flow<String?> = safeData
        // Kayıtlı e-postayı oku
        .map { preferences -> preferences[LAST_EMAIL_KEY] }

    // En son oturum açan hesabın e-postasını kaydeder
    suspend fun setLastSignedInEmail(email: String) {
        // DataStore'daki ayarları güvenli şekilde düzenle
        dataStore.edit { preferences ->
            // E-postayı kaydet
            preferences[LAST_EMAIL_KEY] = email
        }
    }

    // Kişisel konteyneri bu telefonda hazırlandığı bilinen kullanıcıların kimlikleri
    val personalContainerReadyUids: Flow<Set<String>> = safeData
        // Kayıtlı kimlik kümesini oku, yoksa boş küme
        .map { preferences -> preferences[PERSONAL_CONTAINER_READY_KEY].orEmpty() }

    // Bu kullanıcının kişisel konteynerinin hazır olduğunu kaydeder (bir daha Firestore'a sorulmaz)
    suspend fun markPersonalContainerReady(uid: String) {
        // DataStore'daki ayarları güvenli şekilde düzenle
        dataStore.edit { preferences ->
            // Var olan kümeye bu kimliği ekle
            preferences[PERSONAL_CONTAINER_READY_KEY] = preferences[PERSONAL_CONTAINER_READY_KEY].orEmpty() + uid
        }
    }

    // Sınıfa ait sabit değerler
    private companion object {
        // Kişisel konteyneri hazır olan kullanıcıların DataStore'da saklandığı anahtar
        val PERSONAL_CONTAINER_READY_KEY = stringSetPreferencesKey("personal_container_ready_uids")

        // Temanın DataStore'da saklandığı anahtar
        val THEME_KEY = stringPreferencesKey("selected_theme")

        // Son oturum açan e-postanın DataStore'da saklandığı anahtar
        val LAST_EMAIL_KEY = stringPreferencesKey("last_signed_in_email")
    }
}
