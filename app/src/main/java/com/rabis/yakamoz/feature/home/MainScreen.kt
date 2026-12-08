package com.rabis.yakamoz.feature.home

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.navigation.MainNavHost
import com.rabis.yakamoz.core.navigation.RoomEditorRoute
import com.rabis.yakamoz.core.navigation.TopLevelTab
import com.rabis.yakamoz.core.navigation.navigateToTab
import com.rabis.yakamoz.core.scene.LocalSceneTime
import com.rabis.yakamoz.core.scene.ThemeScene
import com.rabis.yakamoz.core.scene.rememberSceneTime
import com.rabis.yakamoz.core.util.rememberAnimationsEnabled
import com.rabis.yakamoz.domain.model.UserProfile
import com.rabis.yakamoz.feature.profile.LevelUpCelebration
import com.rabis.yakamoz.feature.room.UnlockCelebration

// Oturum açıldıktan sonraki ana iskelet: üstte seçili sekmenin içeriği, altta navigasyon çubuğu.
@Composable
fun MainScreen(
    // Kullanıcının profili (oturum durumundan gelir, burada ayrıca Firestore okunmaz)
    profile: UserProfile,
    // Bildirime dokunulunca artan sayaç: her artışta Odak sekmesi açılır (0 ise hiç istenmedi)
    openFocusRequest: Int = 0,
    // Hilt'in oluşturduğu ViewModel
    viewModel: MainScreenViewModel = hiltViewModel()
) {
    // Sekmeler arası geçiş kontrolcüsü. Ekran döndürülse bile sekme ve durumları korunur.
    val navController = rememberNavController()
    // Profil ikonunda nokta gösterilsin mi
    val showProfileBadge by viewModel.showProfileBadge.collectAsStateWithLifecycle()
    // Avatarın hali (odak sayacına göre)
    val avatarMood by viewModel.avatarMood.collectAsStateWithLifecycle()
    // Bekleyen kutlamalar
    val celebrations by viewModel.celebrations.collectAsStateWithLifecycle()
    // Toplam puan değişince (seans, görev) kutlama gerekip gerekmediğine bak; profil zaten canlı dinleniyor
    LaunchedEffect(profile.uid, profile.totalPoints) {
        // Puanı bildir
        viewModel.onPointsObserved(profile.uid, profile.totalPoints)
    }
    // Bildirimden gelindiyse Odak sekmesini aç
    LaunchedEffect(openFocusRequest) {
        // İstek varsa
        if (openFocusRequest > 0) navController.navigateToTab(TopLevelTab.FOCUS)
    }
    // Telefonda animasyonlar açık mı
    val animated = rememberAnimationsEnabled()
    // Tüm sekmelerin paylaştığı tek sahne saati (arka plan sahnesi, oda penceresi ve avatar bunu kullanır)
    val sceneTime = rememberSceneTime(animated = animated)
    // Saati alt ekranlara ver
    CompositionLocalProvider(LocalSceneTime provides sceneTime) {
        // Sahne arkada, iskelet önde
        Box(modifier = Modifier.fillMaxSize()) {
            // Temanın yaşayan sahnesi. Sekmelerin dışında durduğu için sekme değişince baştan başlamaz.
            ThemeScene()
            // Ekranın temel iskeleti
            Scaffold(
                // Tüm ekranı kapla
                modifier = Modifier.fillMaxSize(),
                // İskeletin zemini saydam, sahne arkadan görünsün (kartlar ve alt çubuk opak kalır)
                containerColor = Color.Transparent,
                // Zemin saydam olduğu için yazı rengi açıkça verilir
                contentColor = MaterialTheme.colorScheme.onBackground,
                // İçerik sistem çubuklarının yanı sıra ekran çentiğinden (kamera deliği) de uzak dursun.
                // Varsayılan sadece sistem çubuklarıdır; telefon yan çevrilince çentik içeriğin üstüne gelebilir.
                contentWindowInsets = WindowInsets.safeDrawing,
                // Alt navigasyon çubuğu
                bottomBar = {
                    // Dört sekmeli çubuk
                    YakamozBottomBar(
                        // Geçiş kontrolcüsü
                        navController = navController,
                        // Profil ikonundaki nokta
                        showProfileBadge = showProfileBadge
                    )
                }
            ) { innerPadding ->
                // Sekmelerin içeriği
                MainNavHost(
                    // Geçiş kontrolcüsü
                    navController = navController,
                    // Kullanıcının profili
                    profile = profile,
                    // Avatarın hali
                    avatarMood = avatarMood,
                    // İçerik
                    modifier = Modifier
                        // Durum çubuğuna ve alt çubuğa çarpmasın
                        .padding(innerPadding)
                        // Bu boşluklar kullanıldı, iç ekranlar aynı boşluğu ikinci kez eklemesin
                        .consumeWindowInsets(innerPadding)
                )
            }
            // Sıradaki kutlama her şeyin üstünde (hangi sekmede olursa olsun)
            when (val celebration = celebrations.firstOrNull()) {
                // Seviye atlama
                is PointsCelebration.LevelUp -> LevelUpCelebration(
                    // Element
                    element = profile.element,
                    // Yeni seviye
                    level = celebration.level,
                    // Kapat
                    onDismiss = viewModel::onCelebrationDismissed
                )
                // Yeni eşyalar
                is PointsCelebration.Unlocks -> UnlockCelebration(
                    // Element
                    element = profile.element,
                    // Açılan eşyalar
                    unlocked = celebration.items,
                    // "Odamı düzenle": kapat ve ilk eşyanın bölümüyle editörü aç
                    onOpenEditor = {
                        // Kutlamayı kapat
                        viewModel.onCelebrationDismissed()
                        // Editörü aç
                        navController.navigate(RoomEditorRoute(section = celebration.items.first().first.section.name))
                    },
                    // Kapat
                    onDismiss = viewModel::onCelebrationDismissed
                )
                // Kutlama yok
                null -> Unit
            }
        }
    }
}

// Sade alt navigasyon çubuğu: dört sekme, her zaman görünen etiketler
@Composable
private fun YakamozBottomBar(
    // Geçiş kontrolcüsü
    navController: NavHostController,
    // Profil ikonunda nokta gösterilsin mi
    showProfileBadge: Boolean
) {
    // Şu an açık olan ekranı dinle (sekme değişince çubuk yeniden çizilir)
    val backStackEntry by navController.currentBackStackEntryAsState()
    // Açık ekranın tanımı
    val currentDestination = backStackEntry?.destination
    // "Odamı düzenle" ekranı açıkken çubuk gizlenir (ekranın altında kendi kaydet butonu var)
    if (currentDestination?.hasRoute(RoomEditorRoute::class) == true) return
    // Çubuğun kendisi
    NavigationBar(
        // Çubuğun zemini, temanın standart kart tonu
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        // Her sekme için bir öge
        TopLevelTab.entries.forEach { tab ->
            // Bu sekme şu an seçili mi
            val selected = currentDestination.isTab(tab)
            // Sekme ögesi
            NavigationBarItem(
                // Seçili mi
                selected = selected,
                // Basılınca o sekmeye geç. Zaten seçiliyse sekmenin ilk ekranına dön (ör. konteynerden listeye).
                onClick = {
                    // Seçili sekmeye tekrar basıldı mı
                    if (selected) {
                        // Sekmenin ilk ekranına kadar geri git (zaten oradaysa bir şey olmaz)
                        navController.popBackStack(route = tab.rootRoute, inclusive = false)
                    } else {
                        // Başka bir sekmeye geç
                        navController.navigateToTab(tab)
                    }
                },
                // Sekmenin ikonu
                icon = {
                    // Dolu/boş geçişli ikon, Profil'de gerekirse nokta ile
                    TabIcon(
                        // Sekme
                        tab = tab,
                        // Seçili mi
                        selected = selected,
                        // Nokta sadece Profil sekmesinde
                        showBadge = tab == TopLevelTab.PROFILE && showProfileBadge
                    )
                },
                // Sekmenin adı
                label = { Text(text = stringResource(tab.labelRes)) },
                // Etiketler seçili olmasa da görünsün
                alwaysShowLabel = true
            )
        }
    }
}

// Sekme ikonu. Seçilince boş ikondan dolu ikona yumuşakça geçer.
@Composable
private fun TabIcon(
    // Sekme
    tab: TopLevelTab,
    // Seçili mi
    selected: Boolean,
    // Köşede nokta gösterilsin mi
    showBadge: Boolean
) {
    // Telefonda animasyonlar açık mı
    val animationsEnabled = rememberAnimationsEnabled()
    // İkonun köşesine nokta koyabilen kutu
    BadgedBox(
        // Nokta
        badge = {
            // Sadece gerekiyorsa göster
            if (showBadge) {
                // İçeriksiz Badge küçük bir nokta olarak çizilir, ekran okuyucu açıklamasını okur
                val badgeDescription = stringResource(R.string.tab_profile_badge_description)
                // Nokta (renk Material'ın varsayılanı: error)
                Badge(modifier = Modifier.semantics { contentDescription = badgeDescription })
            }
        }
    ) {
        // Seçim değişince eski ikon solar, yenisi belirir
        Crossfade(
            // Hangi ikonun gösterileceği seçime bağlı
            targetState = selected,
            // Animasyonlar açıksa kısa solma, kapalıysa anında geçiş
            animationSpec = if (animationsEnabled) tween(ICON_CROSSFADE_MILLIS) else snap(),
            // Android Studio animasyon aracında görünen ad
            label = "tabIcon"
        ) { isSelected ->
            // Seçiliyse dolu, değilse boş ikon
            Icon(
                // İkon dosyası
                painter = painterResource(if (isSelected) tab.selectedIconRes else tab.unselectedIconRes),
                // Sekmenin adı zaten etiket olarak okunuyor, ikonun ayrıca açıklamaya ihtiyacı yok
                contentDescription = null
            )
        }
    }
}

// Açık ekran bu sekmeye mi ait
private fun NavDestination?.isTab(tab: TopLevelTab): Boolean =
    // Ekranın kendisine veya bağlı olduğu üst gruplara bak (ileride sekme içinde alt ekranlar olabilir)
    this?.hierarchy?.any { destination -> destination.hasRoute(tab.route::class) } == true

// İkon geçiş süresi (milisaniye)
private const val ICON_CROSSFADE_MILLIS = 200
