package com.rabis.yakamoz

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.rabis.yakamoz.core.navigation.AuthNavHost
import com.rabis.yakamoz.core.social.NudgeIntent
import com.rabis.yakamoz.domain.model.Nudge
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.theme.isDark
import com.rabis.yakamoz.core.theme.rememberSplashTheme
import com.rabis.yakamoz.feature.home.MainScreen
import com.rabis.yakamoz.feature.profile.CreateProfileScreen
import com.rabis.yakamoz.feature.profile.ProfileUnavailableScreen
import kotlinx.coroutines.launch
import dagger.hilt.android.AndroidEntryPoint

// Uygulamanın tek aktivitesi. Hilt'in bu aktiviteye ve içindeki ekranlara bağımlılık verebilmesini sağlar.
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    // Hilt'in oluşturduğu MainViewModel. Ekran döndürülse bile aynı nesne kalır.
    private val viewModel: MainViewModel by viewModels()

    // Odak bildirimine dokunuldukça artan sayaç; ana ekran her artışta Odak sekmesini açar
    private var openFocusRequest by mutableIntStateOf(0)

    // Dürtme veya teşekkür bildirimine dokunulunca gösterilecek not (ana ekran alınca null yapılır)
    private var notificationNudge by mutableStateOf<Nudge?>(null)

    // Aktivite oluşturulduğunda çalışır
    override fun onCreate(savedInstanceState: Bundle?) {
        // Açılış ekranını kur (super.onCreate'ten önce çağrılmalı); pencere açılış temasından normal temaya geçer
        val splashScreen = installSplashScreen()
        // Açılış ekranının gösterilmeye başladığı an
        val splashStartedAt = SystemClock.uptimeMillis()
        // Açılış ekranı, ilk anlamlı kare hazır olana kadar ekranda kalsın (aradaki boş kare beyaz parlama yapıyordu)
        splashScreen.setKeepOnScreenCondition {
            // Tema henüz diskten okunmadıysa ekranda hiçbir şey çizilemez, her durumda bekle
            val themeMissing = viewModel.appTheme.value == null
            // Oturum ve profil hâlâ yükleniyor mu
            val sessionLoading = viewModel.sessionState.value == SessionState.Loading
            // Profil için en fazla belirli bir süre bekle (ağ yavaşsa açılış ekranı takılı kalmasın)
            val withinLimit = SystemClock.uptimeMillis() - splashStartedAt < SPLASH_MAX_WAIT_MILLIS
            // Tema yoksa veya profil süre sınırı içinde hâlâ yükleniyorsa açılış ekranı kalsın
            themeMissing || (sessionLoading && withinLimit)
        }
        // Android'in kendi hazırlık işlerini yapmasına izin ver
        super.onCreate(savedInstanceState)
        // İçeriğin durum çubuğunun ve gezinme çubuğunun arkasına kadar uzanmasını sağla
        enableEdgeToEdge()
        // Uygulama odak bildirimiyle açıldıysa Odak sekmesini aç (döndürmede tekrar açılmasın diye sadece ilk açılışta)
        if (savedInstanceState == null) handleOpenFocus(intent)
        // Dürtme bildiriminden açıldıysa notu sakla (ekran döndürülünce tekrar gösterilmesin)
        if (savedInstanceState == null) notificationNudge = NudgeIntent.take(intent)
        // Aktivitenin yaşam döngüsüne bağlı coroutine başlat
        lifecycleScope.launch {
            // Uygulama her öne geldiğinde (STARTED) içindeki işi çalıştır
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // E-postası doğrulanmamış kullanıcının bilgisini sunucudan yenile
                viewModel.onAppForeground()
            }
        }
        // Compose ile ekran içeriğini belirle
        setContent {
            // Seçili temayı, ekranın yaşam döngüsüne uygun şekilde dinle
            val appTheme by viewModel.appTheme.collectAsStateWithLifecycle()
            // Oturum durumunu dinle
            val sessionState by viewModel.sessionState.collectAsStateWithLifecycle()
            // Tema diskten okunduysa ekranı çiz, okunmadıysa (birkaç milisaniye) hiçbir şey çizme
            appTheme?.let { theme ->
                // Tema her değiştiğinde durum çubuğu ikonlarının rengini güncelle
                DisposableEffect(theme) {
                    // Koyu temada açık ikonlar, açık temada koyu ikonlar kullan
                    val barStyle = if (theme.isDark) {
                        // Koyu zemin için şeffaf ve açık ikonlu çubuk
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        // Açık zemin için şeffaf ve koyu ikonlu çubuk
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                    // Seçilen çubuk stilini durum ve gezinme çubuklarına uygula
                    enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
                    // Bir sonraki açılış ekranı bu temanın zemin rengiyle çizilsin (Android 13 ve üstü)
                    rememberSplashTheme(theme)
                    // Bu etkinin temizlenmesi gereken bir şey yok
                    onDispose { }
                }
                // Tüm ekranı seçili temayla çiz
                YakamozTheme(appTheme = theme) {
                    // Oturum ve profil durumuna göre hangi ekranın gösterileceğini seç
                    when (val state = sessionState) {
                        // Oturum veya profil bilgisi henüz gelmedi (ağ yavaş): temanın düz zeminini göster,
                        // böylece açılış ekranı kalktıktan sonra da ekran temanın renginde kalır
                        SessionState.Loading -> Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                        // Oturum yok: giriş ve kayıt ekranları
                        SessionState.SignedOut -> AuthNavHost()
                        // Oturum var, profil yok: profil oluşturma ekranı
                        SessionState.NeedsProfile -> CreateProfileScreen()
                        // Profil okunamadı: tekrar deneme ekranı
                        SessionState.ProfileUnavailable -> ProfileUnavailableScreen(
                            // "Tekrar dene" profil dinleyicisini yeniden başlatır
                            onRetryClick = viewModel::onRetryProfileClick,
                            // "Çıkış yap" oturumu kapatır
                            onSignOutClick = viewModel::onSignOutClick
                        )
                        // Profil hazır: alt navigasyonlu ana iskelet
                        is SessionState.Ready -> MainScreen(
                            // Profil
                            profile = state.profile,
                            // Odak bildirimi
                            openFocusRequest = openFocusRequest,
                            // Dürtme bildirimi
                            notificationNudge = notificationNudge,
                            // Not alındı
                            onNotificationNudgeHandled = { notificationNudge = null }
                        )
                    }
                }
            }
        }
    }

    // Uygulama açıkken odak bildirimine dokunulursa yeni niyet buraya gelir
    override fun onNewIntent(intent: Intent) {
        // Android'in kendi işleri
        super.onNewIntent(intent)
        // Güncel niyet olarak sakla
        setIntent(intent)
        // Odak sekmesini aç
        handleOpenFocus(intent)
        // Dürtme bildirimiyse notu göster
        NudgeIntent.take(intent)?.let { notificationNudge = it }
    }

    // Niyette "Odak sekmesini aç" işareti varsa sayacı artırır
    private fun handleOpenFocus(intent: Intent?) {
        // İşaret yoksa bir şey yapma
        if (intent?.getBooleanExtra(EXTRA_OPEN_FOCUS, false) != true) return
        // Ana ekrana haber ver
        openFocusRequest += 1
        // Aynı niyet tekrar işlenmesin
        intent.removeExtra(EXTRA_OPEN_FOCUS)
    }

    // Sınıfa ait sabit değerler
    companion object {
        // Açılış ekranının profil yüklenmesini en fazla kaç milisaniye bekleyeceği
        private const val SPLASH_MAX_WAIT_MILLIS = 2_000L

        // Bildirimden gelen "Odak sekmesini aç" işaretinin adı
        const val EXTRA_OPEN_FOCUS = "com.rabis.yakamoz.extra.OPEN_FOCUS"
    }
}
