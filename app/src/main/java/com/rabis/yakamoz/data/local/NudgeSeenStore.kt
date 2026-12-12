package com.rabis.yakamoz.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

// Her kullanıcı için en son görülen dürtmenin anını telefonda saklar (ayarlar dosyasında).
// Böylece uygulama içinde gösterilen dürtme arka plan kontrolünde tekrar bildirilmez.
@Singleton
class NudgeSeenStore @Inject constructor(
    // Uygulamanın ayarlar dosyası (Hilt verir)
    private val dataStore: DataStore<Preferences>
) {

    // Kullanıcının son görülen anı. Hiç kayıt yoksa şu an yazılır ve döndürülür,
    // böylece özellik ilk açıldığında eski dürtmeler toplu halde gösterilmez.
    suspend fun lastSeen(uid: String): Long {
        // Kullanıcıya ait anahtar
        val key = keyFor(uid)
        // Kayıtlı değer varsa onu döndür
        dataStore.data.first()[key]?.let { return it }
        // Şu an
        val now = System.currentTimeMillis()
        // İlk değer olarak yaz
        dataStore.edit { preferences -> preferences[key] = now }
        // Döndür
        return now
    }

    // Son görülen anı ileri al (geri almaz)
    suspend fun advance(uid: String, toMillis: Long) {
        // Kullanıcıya ait anahtar
        val key = keyFor(uid)
        // Yaz
        dataStore.edit { preferences ->
            // Mevcut değerden büyükse güncelle
            if (toMillis > (preferences[key] ?: 0L)) preferences[key] = toMillis
        }
    }

    // Kullanıcıya ait anahtar (aynı telefonda başka hesapla giriş yapılırsa karışmasın)
    private fun keyFor(uid: String) = longPreferencesKey("$KEY_PREFIX$uid")

    // Sınıfa ait sabit değerler
    private companion object {
        // Anahtar öneki
        const val KEY_PREFIX = "nudges_seen_"
    }
}
