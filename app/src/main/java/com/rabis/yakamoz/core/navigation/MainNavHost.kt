package com.rabis.yakamoz.core.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.toRoute
import com.rabis.yakamoz.feature.container.ArchiveScreen
import com.rabis.yakamoz.domain.model.AvatarMood
import com.rabis.yakamoz.domain.model.ContainerIds
import com.rabis.yakamoz.feature.container.ContainerScreen
import com.rabis.yakamoz.core.util.rememberAnimationsEnabled
import com.rabis.yakamoz.domain.model.UserProfile
import com.rabis.yakamoz.feature.coach.CoachScreen
import com.rabis.yakamoz.feature.container.ContainersScreen
import com.rabis.yakamoz.feature.focus.FocusScreen
import com.rabis.yakamoz.feature.profile.ProfileScreen
import com.rabis.yakamoz.feature.room.RoomEditorScreen

// Oturum açıldıktan sonraki dört sekmenin gezinme yapısı.
// Başlangıç sekmesi Konteynerlar'dır. Geri tuşu diğer sekmelerden Konteynerlar'a döner,
// Konteynerlar'dayken uygulamadan çıkar (Android'in alışılmış alt navigasyon davranışı).
@Composable
fun MainNavHost(
    // Sekmeler arası geçiş kontrolcüsü (alt çubuk da aynı kontrolcüyü kullanır)
    navController: NavHostController,
    // Kullanıcının profili (zaten açık olan profil dinleyicisinden gelir, burada ayrıca okunmaz)
    profile: UserProfile,
    // Avatarın hali: odak sayacı çalışıyorsa tüm odalarda çalışır veya dinlenir
    avatarMood: AvatarMood,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Telefonda animasyonlar açık mı
    val animationsEnabled = rememberAnimationsEnabled()
    // Rotaları ve hangi rotada hangi ekranın çizileceğini tanımla
    NavHost(
        // Geçiş kontrolcüsü
        navController = navController,
        // İlk açılan sekme: Konteynerlar
        startDestination = ContainersGraph,
        // Görünüm ayarları
        modifier = modifier,
        // Yeni sekme gelirken: eski sekme kaybolduktan sonra hafifçe büyüyerek belirir
        enterTransition = { tabEnterTransition(animationsEnabled) },
        // Eski sekme giderken: hızla solar
        exitTransition = { tabExitTransition(animationsEnabled) },
        // Geri tuşuyla dönülen sekme de aynı şekilde belirir
        popEnterTransition = { tabEnterTransition(animationsEnabled) },
        // Geri tuşuyla kapanan sekme de aynı şekilde solar
        popExitTransition = { tabExitTransition(animationsEnabled) }
    ) {
        // Konteynerlar sekmesi: kendi ekran yığını olan iç içe graf
        navigation<ContainersGraph>(startDestination = ContainersRoute) {
            // Sekmenin ilk ekranı: selamlama ve kişisel konteyner kartı
            composable<ContainersRoute> {
                // Liste ekranı
                ContainersScreen(
                    // Selamlamadaki ad
                    nick = profile.nick,
                    // Avatarın şekli
                    element = profile.element,
                    // Avatar, masa ve oda seçimleri
                    customization = profile.customization,
                    // Çalışma serisi
                    streak = profile.streak,
                    // Odaya uzun basınca "Odamı düzenle" ekranını aç
                    onEditRoom = { section -> navController.navigate(RoomEditorRoute(section = section.name)) },
                    // Avatarın hali
                    avatarMood = avatarMood,
                    // Kişisel konteyner kartına basınca konteyner ekranını aç
                    onOpenPersonalContainer = {
                        // Kişisel konteynerin rotasına git
                        navController.navigate(ContainerRoute(containerId = ContainerIds.personal(profile.uid)))
                    }
                )
            }
            // Konteyner ekranı (kimlik rotadan okunur)
            composable<ContainerRoute> { backStackEntry ->
                // Rotadaki konteyner kimliği
                val containerId = backStackEntry.toRoute<ContainerRoute>().containerId
                // Konteyner ekranı
                ContainerScreen(
                    // Kutlama efekti ve avatarın şekli kullanıcının elementine göre
                    element = profile.element,
                    // Odadaki avatar, masa ve oda seçimleri
                    customization = profile.customization,
                    // Odaya uzun basınca "Odamı düzenle" ekranını aç
                    onEditRoom = { section -> navController.navigate(RoomEditorRoute(section = section.name)) },
                    // Avatarın hali
                    avatarMood = avatarMood,
                    // Geri butonuna basınca listeye dön
                    onBack = { navController.popBackStack() },
                    // "Arşiv" bağlantısına basınca arşiv ekranını aç
                    onOpenArchive = { navController.navigate(ArchiveRoute(containerId = containerId)) }
                )
            }
            // Arşiv ekranı (kimlik rotadan okunur)
            composable<ArchiveRoute> {
                // Arşiv ekranı
                ArchiveScreen(
                    // Geri butonuna basınca konteyner ekranına dön
                    onBack = { navController.popBackStack() }
                )
            }
        }
        // Odak sekmesi
        composable<FocusRoute> {
            // Oda ve sayaç
            FocusScreen(
                // Kullanıcının profili
                profile = profile,
                // Odaya uzun basınca "Odamı düzenle" ekranını aç
                onEditRoom = { section -> navController.navigate(RoomEditorRoute(section = section.name)) }
            )
        }
        // Koç sekmesi
        composable<CoachRoute> {
            // Şimdilik boş durum ekranı
            CoachScreen()
        }
        // Profil sekmesi
        composable<ProfileRoute> {
            // Profil ekranı, profil bilgisi parametreyle gelir
            ProfileScreen(
                // Kullanıcının profili
                profile = profile,
                // "Odamı düzenle" butonu: avatar bölümüyle aç
                onEditRoom = { section -> navController.navigate(RoomEditorRoute(section = section.name)) }
            )
        }
        // "Odamı düzenle" ekranı (Konteynerlar ve Profil sekmelerinden açılır, açıkken alt çubuk gizlenir)
        composable<RoomEditorRoute> {
            // Düzenleme ekranı
            RoomEditorScreen(
                // Kullanıcının profili (seçimler ve puan)
                profile = profile,
                // Kapatınca geldiği ekrana dön
                onBack = { navController.popBackStack() }
            )
        }
    }
}

// Bir sekmeye geçer. Çıkılan sekmenin durumu saklanır, dönülen sekmenin durumu geri yüklenir.
fun NavHostController.navigateToTab(tab: TopLevelTab) {
    // Sekmenin rotasına git
    navigate(tab.route) {
        // Başlangıç sekmesine kadar olan ekranları yığından çıkar, ama durumlarını sakla.
        // Böylece geri yığını şişmez ve geri tuşu her zaman başlangıç sekmesine döner.
        popUpTo(graph.findStartDestination().id) {
            // Çıkarılan sekmelerin kaydırma konumu, ViewModel'i gibi durumları saklansın
            saveState = true
        }
        // Zaten açık olan sekmeye basılırsa üstüne ikinci bir kopya açılmasın
        launchSingleTop = true
        // Daha önce saklanan durum varsa geri yüklensin
        restoreState = true
    }
}

// Sekme geliş animasyonu. Material'ın "fade through" geçişine benzer.
private fun tabEnterTransition(animationsEnabled: Boolean): EnterTransition =
    // Animasyonlar kapalıysa animasyonsuz geçiş
    if (!animationsEnabled) {
        // Animasyon yok
        EnterTransition.None
    } else {
        // Eski sekme solduktan sonra yeni sekme belirir
        fadeIn(animationSpec = tween(durationMillis = TAB_ENTER_MILLIS, delayMillis = TAB_EXIT_MILLIS)) +
            // Aynı anda hafifçe büyüyerek yerine oturur
            scaleIn(
                // Büyüme süresi ve gecikmesi
                animationSpec = tween(durationMillis = TAB_ENTER_MILLIS, delayMillis = TAB_EXIT_MILLIS),
                // Başlangıç boyu
                initialScale = TAB_ENTER_INITIAL_SCALE
            )
    }

// Sekme gidiş animasyonu
private fun tabExitTransition(animationsEnabled: Boolean): ExitTransition =
    // Animasyonlar kapalıysa animasyonsuz geçiş
    if (!animationsEnabled) {
        // Animasyon yok
        ExitTransition.None
    } else {
        // Kısa sürede sol
        fadeOut(animationSpec = tween(durationMillis = TAB_EXIT_MILLIS))
    }

// Eski sekmenin solma süresi (milisaniye)
private const val TAB_EXIT_MILLIS = 90

// Yeni sekmenin belirme süresi (milisaniye)
private const val TAB_ENTER_MILLIS = 210

// Yeni sekmenin belirmeye başladığı boy (1 tam boydur)
private const val TAB_ENTER_INITIAL_SCALE = 0.96f
