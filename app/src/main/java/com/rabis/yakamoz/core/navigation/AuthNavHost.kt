package com.rabis.yakamoz.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.rabis.yakamoz.feature.auth.AuthBackground
import com.rabis.yakamoz.feature.auth.LoginScreen
import com.rabis.yakamoz.feature.auth.RegisterScreen
import kotlinx.serialization.Serializable

// Giriş ekranının rotası. @Serializable sayesinde rota adı yazıyla değil sınıfla belirtilir.
@Serializable
data object LoginRoute

// Kayıt ekranının rotası
@Serializable
data object RegisterRoute

// Oturum açılmamışken gösterilen ekranlar (giriş ve kayıt) arasındaki geçişi yönetir.
// Oturum açılınca bu yapı tamamen ekrandan kalkar, yerine ana ekran gelir.
@Composable
fun AuthNavHost(
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Ekranlar arası geçişi ve geri yığınını tutan kontrolcü
    val navController = rememberNavController()
    // Ortak arka plan (zemin ve yakamoz ışıkları) bir kez çizilir.
    // Böylece giriş ile kayıt arasında geçerken ışık animasyonu baştan başlamaz.
    AuthBackground(modifier = modifier) {
        // Rotaları ve hangi rotada hangi ekranın çizileceğini tanımla
        AuthRoutes(navController = navController)
    }
}

// Giriş ve kayıt rotalarını tanımlayan gezinme yapısı
@Composable
private fun AuthRoutes(
    // Ekranlar arası geçiş kontrolcüsü
    navController: NavHostController
) {
    // Rotaları ve hangi rotada hangi ekranın çizileceğini tanımla
    NavHost(
        // Geçiş kontrolcüsü
        navController = navController,
        // İlk açılan ekran: giriş
        startDestination = LoginRoute
    ) {
        // Giriş rotasında giriş ekranını çiz
        composable<LoginRoute> {
            // Giriş ekranı
            LoginScreen(
                // "Kayıt ol" bağlantısı kayıt ekranını açar
                onNavigateToRegister = {
                    // Kayıt ekranına geç, üst üste iki kez açılmasın
                    navController.navigate(RegisterRoute) { launchSingleTop = true }
                }
            )
        }
        // Kayıt rotasında kayıt ekranını çiz
        composable<RegisterRoute> {
            // Kayıt ekranı
            RegisterScreen(
                // "Giriş yap" bağlantısı bir önceki ekrana (girişe) döner
                onNavigateToLogin = { navController.popBackStack() }
            )
        }
    }
}
