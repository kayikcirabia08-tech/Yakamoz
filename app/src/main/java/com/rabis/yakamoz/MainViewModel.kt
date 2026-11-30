package com.rabis.yakamoz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rabis.yakamoz.domain.model.AppTheme
import com.rabis.yakamoz.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

// MainActivity'nin ViewModel'i. Uygulama genelindeki temayı yönetir.
// @HiltViewModel: Hilt bu ViewModel'i oluşturur ve ihtiyaç duyduğu repository'yi verir.
@HiltViewModel
class MainViewModel @Inject constructor(
    // Yerel ayarları okuyup yazan repository
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    // Seçili tema. Kayıt diskten okunana kadar null olur, böylece ekran yanlış temayla çizilmez.
    val appTheme: StateFlow<AppTheme?> = settingsRepository.selectedTheme
        // Akışı her zaman son değeri olan bir StateFlow'a çevir
        .stateIn(
            // ViewModel kapanınca dinleme de otomatik durur
            scope = viewModelScope,
            // Ekran 5 saniyeden uzun süre dinlemezse durdur (ekran döndürmede yeniden başlatmaz)
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            // İlk değer: henüz okunmadı
            initialValue = null
        )

    // Yeni temayı kaydeder. Kayıt bitince appTheme kendiliğinden güncellenir.
    fun setTheme(theme: AppTheme) {
        // Diske yazma işini arka planda yürüt
        viewModelScope.launch {
            // Temayı repository üzerinden kaydet
            settingsRepository.setTheme(theme)
        }
    }

    // Sınıfa ait sabit değerler
    private companion object {
        // Dinleyici kalmadığında akışın kaç milisaniye sonra durdurulacağı
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
