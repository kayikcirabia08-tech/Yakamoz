package com.rabis.yakamoz.feature.home

import com.rabis.yakamoz.feature.social.ThanksToast
import com.rabis.yakamoz.feature.social.NudgeCelebration
import com.rabis.yakamoz.domain.model.NudgeResult
import com.rabis.yakamoz.domain.model.Nudge
import com.rabis.yakamoz.domain.model.InboxKind
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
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
import com.rabis.yakamoz.feature.profile.TitleCelebration
import com.rabis.yakamoz.core.navigation.TitlesRoute
import com.rabis.yakamoz.feature.room.UnlockCelebration

// Oturum açıldıktan sonraki ana iskelet: üstte seçili sekmenin içeriği, altta navigasyon çubuğu.
@Composable
fun MainScreen(
    // Kullanıcının profili (oturum durumundan gelir, burada ayrıca Firestore okunmaz)
    profile: UserProfile,
    // Bildirime dokunulunca artan sayaç: her artışta Odak sekmesi açılır (0 ise hiç istenmedi)
    openFocusRequest: Int = 0,
    // Dürtme veya teşekkür bildirimine dokunulduysa gösterilecek not (yoksa null)
    notificationNudge: Nudge? = null,
    // Bildirimdeki not sıraya alınınca çağrılır
    onNotificationNudgeHandled: () -> Unit = {},
    // Hilt'in oluşturduğu ViewModel
    viewModel: MainScreenViewModel = hiltViewModel()
) {
    // Sekmeler arası geçiş kontrolcüsü. Ekran döndürülse bile sekme ve durumları korunur.
    val navController = rememberNavController()
    // Profil ikonunda nokta gösterilsin mi
    val showProfileBadge by viewModel.showProfileBadge.collectAsStateWithLifecycle()
    // Bekleyen istek sayıları
    val pendingCounts by viewModel.pendingCounts.collectAsStateWithLifecycle()
    // Bekleyen istekleri bu kullanıcı için dinle
    LaunchedEffect(profile.uid) {
        // Kullanıcıyı bildir
        viewModel.onUser(profile.uid)
    }
    // Avatarın hali (odak sayacına göre)
    val avatarMood by viewModel.avatarMood.collectAsStateWithLifecycle()
    // Bekleyen kutlamalar
    val celebrations by viewModel.celebrations.collectAsStateWithLifecycle()
    // Toplam puan değişince (seans, görev) kutlama gerekip gerekmediğine bak; profil zaten canlı dinleniyor
    LaunchedEffect(profile.uid, profile.totalPoints) {
        // Puanı bildir
        viewModel.onPointsObserved(profile.uid, profile.totalPoints)
    }
    // Kazanılmış unvanlar değişince yeni unvan kutlaması gerekip gerekmediğine bak
    LaunchedEffect(profile.uid, profile.titles.earned) {
        // Unvanları bildir
        viewModel.onTitlesObserved(profile.uid, profile.titles.earned)
    }
    // Dürtme mesajlarının gösterildiği alanın durumu
    val snackbarHostState = remember { SnackbarHostState() }
    // Metinleri çözmek için bağlam
    val context = LocalContext.current
    // Ekranın yaşam döngüsü (uygulama arka plandayken dinleyici kapansın, orada arka plan kontrolü devreye girer)
    val lifecycleOwner = LocalLifecycleOwner.current
    // Uygulama açıkken gelen dürtmeleri göster
    LaunchedEffect(profile.uid, lifecycleOwner) {
        // Uygulama öndeyken dinle
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            // Her yeni dürtme için
            viewModel.newNudges(profile.uid).collect { nudge ->
                // İstek ve davet alt mesajla, dürtme ve teşekkür canlı gösterimle
                if (nudge.kind == InboxKind.REQUEST) {
                    // "Ece sana arkadaşlık isteği gönderdi"
                    snackbarHostState.showSnackbar(context.getString(R.string.request_received, nudge.fromNick))
                } else if (nudge.kind == InboxKind.INVITE) {
                    // "Ece seni Matematik odasına davet etti"
                    snackbarHostState.showSnackbar(context.getString(R.string.invite_received, nudge.fromNick, nudge.roomName.orEmpty()))
                } else {
                    // Gösterim sırasına ekle
                    viewModel.onNudgeArrived(nudge)
                }
            }
        }
    }
    // Bildirimden gelinen dürtmeyi göster
    LaunchedEffect(notificationNudge) {
        // Not varsa
        notificationNudge?.let { nudge ->
            // Sıraya ekle
            viewModel.onNudgeArrived(nudge)
            // Alındığını bildir
            onNotificationNudgeHandled()
        }
    }
    // Gösterilmeyi bekleyen dürtme ve teşekkürler
    val nudgeQueue by viewModel.nudgeShows.collectAsStateWithLifecycle()
    // Teşekkür sonuçlarını mesajla söyle
    LaunchedEffect(viewModel) {
        // Her sonuç için
        viewModel.thanksEvents.collect { result ->
            // Sonuca göre metin
            val text = when (result) {
                // Gönderildi
                NudgeResult.SENT -> R.string.thanks_sent
                // Zaten teşekkür edildi veya süresi geçti
                NudgeResult.TOO_SOON -> R.string.thanks_too_soon
                // Günlük hak doldu
                NudgeResult.DAILY_LIMIT -> R.string.nudge_daily_limit
                // Hata
                NudgeResult.FAILED -> R.string.thanks_failed
            }
            // Göster
            snackbarHostState.showSnackbar(context.getString(text))
        }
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
                // Dürtme mesajları alt çubuğun üstünde
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                // Alt navigasyon çubuğu
                bottomBar = {
                    // Dört sekmeli çubuk
                    YakamozBottomBar(
                        // Geçiş kontrolcüsü
                        navController = navController,
                        // Profil ikonundaki nokta
                        showProfileBadge = showProfileBadge,
                        // Gelen istek sayısı
                        incomingRequests = pendingCounts.incoming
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
                    // Bekleyen gelen istekler
                    incomingRequests = pendingCounts.incoming,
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
                // Yeni unvan
                is PointsCelebration.NewTitle -> TitleCelebration(
                    // Element
                    element = profile.element,
                    // Unvan
                    title = celebration.title,
                    // "Unvanlarım": kapat ve unvanlar ekranını aç
                    onOpenTitles = {
                        // Kutlamayı kapat
                        viewModel.onCelebrationDismissed()
                        // Unvanlar ekranı
                        navController.navigate(TitlesRoute) { launchSingleTop = true }
                    },
                    // Kapat
                    onDismiss = viewModel::onCelebrationDismissed
                )
                // Kutlama yok
                null -> Unit
            }
            // Kutlama yokken sıradaki dürtme veya teşekkür (kutlamaların üstüne binmesin)
            if (celebrations.isEmpty()) nudgeQueue.firstOrNull()?.let { nudge ->
                // Türe göre
                if (nudge.kind == InboxKind.THANKS) {
                    // Küçük teşekkür gösterimi ekranın üstünde
                    ThanksToast(
                        // Not
                        nudge = nudge,
                        // Elementi yoksa kullanıcının elementi
                        fallbackElement = profile.element,
                        // Kapat
                        onDismiss = viewModel::onNudgeDismissed,
                        // Üstte, durum çubuğunun altında
                        modifier = Modifier.align(Alignment.TopCenter).windowInsetsPadding(WindowInsets.safeDrawing)
                    )
                } else {
                    // Canlı dürtme gösterimi
                    NudgeCelebration(
                        // Not
                        nudge = nudge,
                        // Elementi yoksa kullanıcının elementi
                        fallbackElement = profile.element,
                        // "Hadi başlıyorum": kapat ve Odak sekmesini aç
                        onStart = {
                            // Kapat
                            viewModel.onNudgeDismissed()
                            // Odak sekmesi
                            navController.navigateToTab(TopLevelTab.FOCUS)
                        },
                        // "Teşekkürler": kapat ve teşekkür notu gönder
                        onThanks = { viewModel.onThanks(myUid = profile.uid, myNick = profile.nick, nudge = nudge) },
                        // Kapat
                        onDismiss = viewModel::onNudgeDismissed
                    )
                }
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
    showProfileBadge: Boolean,
    // Gelen istek sayısı (Profil ikonunda sayılı nokta)
    incomingRequests: Int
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
                        showBadge = tab == TopLevelTab.PROFILE && showProfileBadge,
                        // Sayı sadece Profil sekmesinde
                        count = if (tab == TopLevelTab.PROFILE) incomingRequests else 0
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
    showBadge: Boolean,
    // Köşedeki sayı (0 ise sayı yok)
    count: Int
) {
    // Telefonda animasyonlar açık mı
    val animationsEnabled = rememberAnimationsEnabled()
    // İkonun köşesine nokta koyabilen kutu
    BadgedBox(
        // Nokta
        badge = {
            // Sayı varsa sayılı nokta
            if (count > 0) {
                // Ekran okuyucu: "3 bekleyen arkadaşlık isteği"
                val countDescription = pluralStringResource(R.plurals.friends_pending_badge_description, count, count)
                // Sayılı nokta
                Badge(modifier = Modifier.semantics { contentDescription = countDescription }) {
                    // Sayı (9'dan fazlaysa 9+)
                    Text(text = if (count > MAX_BADGE_COUNT) stringResource(R.string.badge_count_overflow, MAX_BADGE_COUNT) else count.toString())
                }
            } else if (showBadge) {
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

// Sayılı noktada gösterilen en büyük sayı
internal const val MAX_BADGE_COUNT = 9

// İkon geçiş süresi (milisaniye)
private const val ICON_CROSSFADE_MILLIS = 200
