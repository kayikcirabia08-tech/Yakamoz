package com.rabis.yakamoz

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rabis.yakamoz.core.navigation.AuthNavHost
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.theme.isDark
import com.rabis.yakamoz.feature.home.HomeScreen
import dagger.hilt.android.AndroidEntryPoint

// Uygulamanın tek aktivitesi. Hilt'in bu aktiviteye ve içindeki ekranlara bağımlılık verebilmesini sağlar.
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    // Hilt'in oluşturduğu MainViewModel. Ekran döndürülse bile aynı nesne kalır.
    private val viewModel: MainViewModel by viewModels()

    // Aktivite oluşturulduğunda çalışır
    override fun onCreate(savedInstanceState: Bundle?) {
        // Android'in kendi hazırlık işlerini yapmasına izin ver
        super.onCreate(savedInstanceState)
        // İçeriğin durum çubuğunun ve gezinme çubuğunun arkasına kadar uzanmasını sağla
        enableEdgeToEdge()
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
                    // Bu etkinin temizlenmesi gereken bir şey yok
                    onDispose { }
                }
                // Tüm ekranı seçili temayla çiz
                YakamozTheme(appTheme = theme) {
                    // Oturum durumuna göre hangi ekranların gösterileceğini seç
                    when (sessionState) {
                        // Firebase henüz bilgi vermedi, birkaç milisaniye hiçbir şey çizme
                        SessionState.Loading -> Unit
                        // Oturum yok: giriş ve kayıt ekranları
                        SessionState.SignedOut -> AuthNavHost()
                        // Oturum açık: geçici ana ekran
                        SessionState.SignedIn -> HomeScreen()
                    }
                }
            }
        }
    }
}
