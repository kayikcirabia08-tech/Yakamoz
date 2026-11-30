package com.rabis.yakamoz.core.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

// Hilt'e DataStore nesnesinin nasıl oluşturulacağını anlatan modül
@Module
// Bu modüldeki nesneler uygulama açık kaldığı sürece yaşar
@InstallIn(SingletonComponent::class)
object DataStoreModule {

    // Ayar dosyasının telefondaki adı
    private const val SETTINGS_FILE_NAME = "settings"

    // DataStore<Preferences> istendiğinde bu fonksiyon çalışır
    @Provides
    // Aynı dosya için iki DataStore açılırsa hata olur, bu yüzden tek nesne oluşturulur
    @Singleton
    fun provideSettingsDataStore(
        // Hilt'in verdiği uygulama bağlamı (dosya yolunu bulmak için gerekir)
        @ApplicationContext context: Context
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        // Dosya bozulursa uygulama çökmesin, ayarlar sıfırlansın
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        // Ayarların saklanacağı dosyayı belirle
        produceFile = { context.preferencesDataStoreFile(SETTINGS_FILE_NAME) }
    )
}
