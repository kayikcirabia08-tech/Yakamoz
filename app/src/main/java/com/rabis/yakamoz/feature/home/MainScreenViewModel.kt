package com.rabis.yakamoz.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rabis.yakamoz.domain.model.AvatarMood
import com.rabis.yakamoz.domain.model.Level
import com.rabis.yakamoz.domain.model.avatarMood
import com.rabis.yakamoz.domain.repository.AuthRepository
import com.rabis.yakamoz.domain.repository.FocusRepository
import com.rabis.yakamoz.domain.usecase.DetectNewUnlocksUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

// Alt navigasyonlu ana iskeletin ViewModel'i: Profil ikonundaki "e-posta doğrulanmadı" noktası, avatarın hali
// ve puan artınca gösterilecek kutlamalar. Firestore okuması yapmaz (profil zaten dinleniyor).
@HiltViewModel
class MainScreenViewModel @Inject constructor(
    // Oturumdaki kullanıcının bilgisi için repository
    authRepository: AuthRepository,
    // Odak sayacı (avatarın hali için)
    focusRepository: FocusRepository,
    // Yeni açılan eşyaları bulan kural
    private val detectNewUnlocks: DetectNewUnlocksUseCase
) : ViewModel() {

    // En son görülen toplam puan ve kime ait olduğu (ilk okumada kutlama yapılmaz, sadece başlangıç olarak saklanır)
    private var seen: Pair<String, Long>? = null

    // Gösterilmeyi bekleyen kutlamalar (ilk sıradaki ekranda)
    private val queue = MutableStateFlow<List<PointsCelebration>>(emptyList())

    // Ekranın okuduğu kutlama sırası
    val celebrations: StateFlow<List<PointsCelebration>> = queue.asStateFlow()

    // Profilden gelen toplam puan değişince çağrılır. Puan arttıysa önce seviye, sonra eşya kutlaması sıraya eklenir.
    fun onPointsObserved(uid: String, points: Long) {
        // Önce görülen değer
        val previous = seen
        // Yeni değeri sakla
        seen = uid to points
        // İlk okuma veya başka bir kullanıcı: kutlama yok
        if (previous == null || previous.first != uid) return
        // Önceki puan
        val before = previous.second
        // Puan artmadıysa kutlama yok
        if (points <= before) return
        // Yeni kutlamalar
        val added = buildList {
            // Ulaşılan seviye
            val level = Level.fromPoints(points)
            // Seviye değiştiyse seviye kutlaması
            if (level != Level.fromPoints(before)) add(PointsCelebration.LevelUp(level))
            // Açılan eşyalar
            val unlocked = detectNewUnlocks(previousPoints = before, currentPoints = points)
            // Eşya açıldıysa eşya kutlaması
            if (unlocked.isNotEmpty()) add(PointsCelebration.Unlocks(unlocked))
        }
        // Sıranın sonuna ekle
        if (added.isNotEmpty()) queue.update { it + added }
    }

    // Ekrandaki kutlama kapatıldı: sıradakine geç
    fun onCelebrationDismissed() {
        // İlkini çıkar
        queue.update { it.drop(1) }
    }

    // Avatarın hali: odak sayacı çalışıyorsa tüm odalarda çalışır, molada dinlenir (telefondaki kayıttan, Firestore okuması yok)
    val avatarMood: StateFlow<AvatarMood> = focusRepository.timer
        // Sayaçtan avatarın hali
        .map { timer -> timer.avatarMood }
        // Akışı her zaman son değeri olan bir StateFlow'a çevir
        .stateIn(
            // ViewModel kapanınca dinleme de durur
            scope = viewModelScope,
            // Ekran 5 saniyeden uzun süre dinlemezse durdur
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            // İlk değer: boşta
            initialValue = AvatarMood.IDLE
        )

    // Profil sekmesinin ikonunda nokta gösterilsin mi
    val showProfileBadge: StateFlow<Boolean> = authRepository.currentUser
        // Kullanıcı varsa ve e-postası doğrulanmamışsa nokta göster
        .map { user -> user != null && !user.isEmailVerified }
        // Akışı her zaman son değeri olan bir StateFlow'a çevir
        .stateIn(
            // ViewModel kapanınca dinleme de durur
            scope = viewModelScope,
            // Ekran 5 saniyeden uzun süre dinlemezse durdur
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            // İlk değer: nokta yok (veri gelmeden bir an görünüp kaybolmasın)
            initialValue = false
        )

    // Sınıfa ait sabit değerler
    private companion object {
        // Dinleyici kalmadığında akışın kaç milisaniye sonra durdurulacağı
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
