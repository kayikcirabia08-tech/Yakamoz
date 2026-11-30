package com.rabis.yakamoz.data.repository

import com.rabis.yakamoz.data.local.SettingsDataStore
import com.rabis.yakamoz.domain.model.AppTheme
import com.rabis.yakamoz.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

// SettingsRepository arayüzünün gerçek uygulaması.
// Ayarları yerel DataStore üzerinden okur ve yazar.
class SettingsRepositoryImpl @Inject constructor(
    // Ayarları telefonda saklayan yerel veri kaynağı
    private val settingsDataStore: SettingsDataStore
) : SettingsRepository {

    // Seçili tema akışını doğrudan yerel kaynaktan al
    override val selectedTheme: Flow<AppTheme> = settingsDataStore.selectedTheme

    // Temayı yerel kaynağa kaydet
    override suspend fun setTheme(theme: AppTheme) {
        // Kaydetme işini DataStore sınıfına devret
        settingsDataStore.setTheme(theme)
    }

    // Son e-posta akışını doğrudan yerel kaynaktan al
    override val lastSignedInEmail: Flow<String?> = settingsDataStore.lastSignedInEmail

    // Son e-postayı yerel kaynağa kaydet
    override suspend fun setLastSignedInEmail(email: String) {
        // Kaydetme işini DataStore sınıfına devret
        settingsDataStore.setLastSignedInEmail(email)
    }
}
