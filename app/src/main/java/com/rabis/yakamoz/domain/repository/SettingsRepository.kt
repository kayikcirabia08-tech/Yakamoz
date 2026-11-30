package com.rabis.yakamoz.domain.repository

import com.rabis.yakamoz.domain.model.AppTheme
import kotlinx.coroutines.flow.Flow

// Telefonda saklanan yerel ayarlara erişim arayüzü.
// Verinin nerede ve nasıl saklandığını bilmez, sadece ne yapılabileceğini tanımlar.
interface SettingsRepository {

    // Seçili temayı yayan akış. Tema her değiştiğinde yeni değeri gönderir.
    val selectedTheme: Flow<AppTheme>

    // Yeni seçilen temayı kalıcı olarak kaydeder
    suspend fun setTheme(theme: AppTheme)
}
