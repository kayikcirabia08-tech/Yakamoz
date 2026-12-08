package com.rabis.yakamoz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rabis.yakamoz.domain.model.AppTheme
import com.rabis.yakamoz.domain.model.ProfileState
import com.rabis.yakamoz.domain.repository.AuthRepository
import com.rabis.yakamoz.domain.repository.FocusRepository
import com.rabis.yakamoz.domain.repository.ProfileRepository
import com.rabis.yakamoz.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// MainActivity'nin ViewModel'i. Uygulama genelindeki temayı ve oturum/profil durumunu yönetir.
@HiltViewModel
class MainViewModel @Inject constructor(
    // Yerel ayarları (tema, son e-posta) okuyup yazan repository
    settingsRepository: SettingsRepository,
    // Oturum durumu, kullanıcı bilgisini yenileme ve çıkış
    private val authRepository: AuthRepository,
    // Kullanıcı profilini dinleyen repository
    profileRepository: ProfileRepository,
    // Odak sayacı (uygulama öne gelince süresi dolanı tamamlamak için)
    private val focusRepository: FocusRepository
) : ViewModel() {

    // "Tekrar dene" her basıldığında artan sayaç. Profil dinleyicisini yeniden başlatmak için kullanılır.
    private val profileRetryCount = MutableStateFlow(0)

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

    // Oturum ve profil durumu. Hangi ekranın gösterileceğine bu karar verir.
    @OptIn(ExperimentalCoroutinesApi::class)
    val sessionState: StateFlow<SessionState> = combine(
        // Sadece kullanıcı kimliği değişince tepki ver (e-posta doğrulama gibi değişiklikler profil dinleyicisini yeniden başlatmasın)
        authRepository.currentUser.map { user -> user?.uid }.distinctUntilChanged(),
        // "Tekrar dene" sayacı
        profileRetryCount
    ) { uid, _ -> uid }
        // Kimlik değişince (veya tekrar denenince) eski profil dinleyicisini kapatıp yenisini aç
        .flatMapLatest { uid ->
            // Oturum yoksa doğrudan giriş ekranı
            if (uid == null) {
                // Tek değerlik akış
                flowOf(SessionState.SignedOut)
            } else {
                // Kullanıcının profilini dinle ve oturum durumuna çevir
                profileRepository.observeProfile(uid).map { profileState ->
                    // Profil durumuna göre oturum durumu
                    when (profileState) {
                        // Profil okunuyor
                        ProfileState.Loading -> SessionState.Loading
                        // Profil yok: oluşturma ekranı
                        ProfileState.Missing -> SessionState.NeedsProfile
                        // Profil hazır: ana ekran
                        is ProfileState.Ready -> SessionState.Ready(profileState.profile)
                        // Profil okunamadı: tekrar deneme ekranı
                        ProfileState.Error -> SessionState.ProfileUnavailable
                    }
                }
            }
        }
        // Akışı her zaman son değeri olan bir StateFlow'a çevir
        .stateIn(
            // ViewModel kapanınca dinleme de otomatik durur
            scope = viewModelScope,
            // Ekran 5 saniyeden uzun süre dinlemezse durdur
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            // İlk değer: henüz bilinmiyor
            initialValue = SessionState.Loading
        )

    // ViewModel oluşturulduğunda bir kez çalışır
    init {
        // Bir kullanıcı oturum açtığında e-postasını "son giriş yapılan e-posta" olarak kaydet.
        // Bu iş giriş ekranında değil burada yapılır, çünkü giriş başarılı olunca giriş ekranı
        // (ve ViewModel'i) hemen kapanır ve kayıt yarıda kesilebilir. MainViewModel ise uygulama boyunca yaşar.
        authRepository.currentUser
            // Oturum açmış kullanıcıların sadece e-postasını al (oturum yoksa veya e-posta yoksa atla)
            .mapNotNull { user -> user?.email }
            // Aynı e-posta tekrar gelirse bir daha yazma
            .distinctUntilChanged()
            // Her yeni e-postayı DataStore'a kaydet
            .onEach { email -> settingsRepository.setLastSignedInEmail(email) }
            // Akışı ViewModel yaşadığı sürece dinle
            .launchIn(viewModelScope)
    }

    // Uygulama her öne geldiğinde MainActivity tarafından çağrılır
    fun onAppForeground() {
        // Odak sayacı: süresi dolduysa tamamla, çalışıyorsa bildirimi ve alarmı yeniden kur
        viewModelScope.launch { focusRepository.onAppForeground() }
        // Kontrolü arka planda yap
        viewModelScope.launch {
            // Oturumdaki kullanıcının güncel bilgisini al
            val user = authRepository.currentUser.first()
            // Sadece e-postası henüz doğrulanmamış kullanıcılar için sunucudan yenile
            // (Google kullanıcıları zaten doğrulanmıştır, gereksiz istek gönderilmez)
            if (user != null && !user.isEmailVerified) {
                // Kullanıcı bilgisini yenile, doğrulandıysa ana ekrandaki kart kendiliğinden kaybolur
                authRepository.refreshUser()
            }
        }
    }

    // Profil yüklenemedi ekranındaki "Tekrar dene" butonu
    fun onRetryProfileClick() {
        // Sayacı artır, profil dinleyicisi yeniden başlar
        profileRetryCount.update { it + 1 }
    }

    // Profil yüklenemedi ekranındaki "Çıkış yap" bağlantısı
    fun onSignOutClick() {
        // Oturumu kapat
        authRepository.signOut()
    }

    // Sınıfa ait sabit değerler
    private companion object {
        // Dinleyici kalmadığında akışın kaç milisaniye sonra durdurulacağı
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
