package com.rabis.yakamoz.feature.focus

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.focus.formatClock
import com.rabis.yakamoz.core.focus.titleRes
import com.rabis.yakamoz.core.room.IsometricRoom
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.ui.celebration.CelebrationLayer
import com.rabis.yakamoz.core.ui.celebration.rememberCelebrationState
import com.rabis.yakamoz.domain.model.ClockReading
import com.rabis.yakamoz.domain.model.CustomizationSection
import com.rabis.yakamoz.domain.model.FocusLimits
import com.rabis.yakamoz.domain.model.FocusPhase
import com.rabis.yakamoz.domain.model.FocusPreset
import com.rabis.yakamoz.domain.model.FocusSettings
import com.rabis.yakamoz.domain.model.FocusStatus
import com.rabis.yakamoz.domain.model.FocusTask
import com.rabis.yakamoz.domain.model.FocusTimer
import com.rabis.yakamoz.domain.model.UserProfile
import com.rabis.yakamoz.domain.model.avatarMood
import com.rabis.yakamoz.domain.usecase.FocusTimerRules
import kotlinx.coroutines.delay

// Odak sekmesi: üstte kullanıcının odası, altında büyük sayaç halkası ve butonlar.
// Sayaç çalışırken avatar masasına dönüp çalışır (lamba varsa yanar), molada dinlenir.
// Kalan süre saniye sayılarak değil, kayıtlı bitiş anından her saniye yeniden hesaplanır.
@Composable
fun FocusScreen(
    // Kullanıcının profili (oda, avatar ve element)
    profile: UserProfile,
    // Odaya uzun basınca "Odamı düzenle" ekranını açar
    onEditRoom: (CustomizationSection) -> Unit,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier,
    // Hilt'in oluşturduğu ViewModel
    viewModel: FocusViewModel = hiltViewModel()
) {
    // Ekranın durumu
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Sistem ayarlarına ve izinlere ulaşmak için bağlam
    val context = LocalContext.current
    // Bildirim gösterilebilir mi (ekran her öne geldiğinde yeniden bakılır, kullanıcı ayarlardan açmış olabilir)
    var notificationsEnabled by remember { mutableStateOf(context.notificationsEnabled()) }
    // Tam vaktinde alarm kurulabilir mi (ekran her öne geldiğinde yeniden bakılır)
    var exactAlarmAllowed by remember { mutableStateOf(context.exactAlarmAllowed()) }
    // Ekran öne geldiğinde
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        // İzinleri yeniden oku
        notificationsEnabled = context.notificationsEnabled()
        // Alarm iznini yeniden oku
        exactAlarmAllowed = context.exactAlarmAllowed()
        // Süre dolduysa tamamla, alarmı güncel izne göre yeniden kur
        viewModel.onScreenResumed()
    }
    // Bildirim izni açıklaması gösteriliyor mu
    var showRationale by remember { mutableStateOf(false) }
    // Sistem izin penceresi: cevap ne olursa olsun sayaç başlar
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        // Bir daha sorma (cevap geldikten sonra kaydedilir, böylece "bildirimler kapalı" notu pencere açıkken belirmez)
        viewModel.onNotificationPermissionAsked()
        // Sonucu ekrana yansıt
        notificationsEnabled = granted && context.notificationsEnabled()
        // Sayacı başlat
        viewModel.onStart()
    }
    // "Başlat"a basılınca: izin hiç sorulmadıysa önce açıklama, sonra sayaç
    val onStartClick = {
        // Android 13+ izni yoksa ve daha önce sorulmadıysa
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsEnabled && !state.notificationPermissionAsked) {
            // Önce neden istediğimizi anlat
            showRationale = true
        } else {
            // Doğrudan başlat
            viewModel.onStart()
        }
    }
    // İçerik
    FocusContent(
        // Profil
        profile = profile,
        // Ekranın durumu
        state = state,
        // Şu anın saat okuması
        now = viewModel::now,
        // Bildirimler kapalı notu gösterilsin mi (izin soruldu veya Android 13 öncesi, ama kapalı)
        showNotificationsOff = !notificationsEnabled && (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || state.notificationPermissionAsked),
        // Tam vaktinde alarm açıklaması gösterilsin mi (bildirimler açık, izin yok, daha önce kapatılmadı)
        showExactAlarmNotice = notificationsEnabled && !exactAlarmAllowed && !state.exactAlarmNoticeDismissed,
        // Butonlar
        actions = FocusActions(
            // Başlat
            onStart = onStartClick,
            // Duraklat
            onPause = viewModel::onPause,
            // Devam et
            onResume = viewModel::onResume,
            // Onaylanan Bitir
            onFinish = viewModel::onFinishConfirmed,
            // Molayı atla
            onSkipBreak = viewModel::onSkipBreak,
            // Kısa mola al
            onChooseShortBreak = viewModel::onChooseShortBreak,
            // Çalıştın mı cevabı
            onReport = viewModel::onReportAnswered,
            // Görev seçimi
            onTaskSelected = viewModel::onTaskSelected,
            // Süre seçimi
            onSettingsChanged = viewModel::onSettingsChanged,
            // Bildirim ayarlarını aç
            onOpenNotificationSettings = { context.openNotificationSettings() },
            // Alarm iznini aç
            onOpenExactAlarmSettings = {
                // Açıklama bir daha gösterilmesin
                viewModel.onExactAlarmNoticeDismissed()
                // Ayar sayfasını aç
                context.openExactAlarmSettings()
            },
            // Açıklamayı kapat
            onDismissExactAlarmNotice = viewModel::onExactAlarmNoticeDismissed,
            // Odaya uzun basma
            onEditRoom = onEditRoom,
            // Puan rozeti gösterildi
            onPointsFeedbackShown = viewModel::onPointsFeedbackShown
        ),
        // Görünüm ayarları
        modifier = modifier
    )
    // Bildirim izni açıklaması
    if (showRationale) {
        // Açıklama penceresi
        NotificationRationaleDialog(
            // "Devam et": sistem izin penceresini aç
            onConfirm = {
                // Pencereyi kapat
                showRationale = false
                // Bu izin Android 13 ve sonrasında vardır (pencere de zaten sadece orada açılır)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    // Sistem penceresi (cevaptan sonra sayaç başlar)
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            // "Şimdi değil": izinsiz başlat
            onDismiss = {
                // Pencereyi kapat
                showRationale = false
                // Bir daha sorma
                viewModel.onNotificationPermissionAsked()
                // Sayacı başlat
                viewModel.onStart()
            }
        )
    }
}

// Ekranın butonlarının işleri (parametre listesi uzamasın diye bir arada)
class FocusActions(
    // Başlat
    val onStart: () -> Unit,
    // Duraklat
    val onPause: () -> Unit,
    // Devam et
    val onResume: () -> Unit,
    // Onaylanan Bitir
    val onFinish: () -> Unit,
    // Molayı atla
    val onSkipBreak: () -> Unit,
    // Kısa mola al
    val onChooseShortBreak: () -> Unit,
    // Çalıştın mı cevabı
    val onReport: (Boolean) -> Unit,
    // Görev seçimi
    val onTaskSelected: (FocusTask?) -> Unit,
    // Süre seçimi
    val onSettingsChanged: (FocusSettings) -> Unit,
    // Bildirim ayarlarını aç
    val onOpenNotificationSettings: () -> Unit,
    // Alarm iznini aç
    val onOpenExactAlarmSettings: () -> Unit,
    // Alarm açıklamasını kapat
    val onDismissExactAlarmNotice: () -> Unit,
    // Odaya uzun basma
    val onEditRoom: (CustomizationSection) -> Unit,
    // Puan rozeti gösterildi
    val onPointsFeedbackShown: (Long) -> Unit
)

// Ekranın içeriği (ViewModel'den bağımsız, önizlenebilir)
@Composable
private fun FocusContent(
    // Profil
    profile: UserProfile,
    // Durum
    state: FocusUiState,
    // Şu anın saat okuması
    now: () -> ClockReading,
    // Bildirimler kapalı notu
    showNotificationsOff: Boolean,
    // Tam vaktinde alarm açıklaması
    showExactAlarmNotice: Boolean,
    // Butonlar
    actions: FocusActions,
    // Görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Ortak boşluklar
    val spacing = YakamozTheme.spacing
    // Sayaç
    val timer = state.timer
    // Toplam süre
    val duration = FocusTimerRules.durationMillis(timer, state.settings)
    // Kalan süre (saniyede bir yenilenir)
    var remaining by remember { mutableLongStateOf(duration) }
    // Ekranın yaşam döngüsü (arka plandayken saniye yenilemesi durur)
    val lifecycleOwner = LocalLifecycleOwner.current
    // Sayaç veya ayar değişince kalan süreyi yeniden hesapla; çalışıyorsa her saniye başında yenile
    LaunchedEffect(timer, state.settings) {
        // Sadece ekran görünürken
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            // Sayaç çalıştığı sürece
            while (true) {
                // Kayıtlı bitiş anından hesapla
                val current = FocusTimerRules.remainingMillis(timer, state.settings, now())
                // Ekrana yansıt
                remaining = current
                // Çalışmıyorsa bir kez yeter
                if (timer.status != FocusStatus.RUNNING || current <= 0L) break
                // Bir sonraki saniye başına kadar bekle
                delay(current % MILLIS_PER_SECOND + 1L)
            }
        }
    }
    // Kutlama efektinin kumandası
    val celebration = rememberCelebrationState()
    // Halkanın merkezi (kutlamanın çıkış noktası; sadece efektte okunur, ekranı yeniden çizdirmez)
    val ringCenter = remember { mutableStateOf(Offset.Zero) }
    // Ekranın sol üst köşesi (halkanın merkezini kutlama katmanına göre çevirmek için)
    val rootOffset = remember { mutableStateOf(Offset.Zero) }
    // En son kutlanan odağın başlangıç anı (aynı odak iki kez kutlanmasın)
    var celebratedStart by rememberSaveable { mutableLongStateOf(0L) }
    // Yeni bir "Çalıştın mı?" raporu belirince (odak doğal olarak bitti) kutla
    LaunchedEffect(timer.pendingReport?.startedAtEpochMillis) {
        // Bekleyen rapor
        val report = timer.pendingReport ?: return@LaunchedEffect
        // Zaten kutlandıysa tekrar kutlama
        if (report.startedAtEpochMillis == celebratedStart) return@LaunchedEffect
        // Kutlandı olarak işaretle
        celebratedStart = report.startedAtEpochMillis
        // Halkanın ortasından kutla
        celebration.play(origin = ringCenter.value - rootOffset.value)
    }
    // Bitir onayı gösteriliyor mu
    var showFinishDialog by remember { mutableStateOf(false) }
    // Görev seçimi açık mı
    var showTaskSheet by remember { mutableStateOf(false) }
    // Özel süre paneli açık mı
    var showCustomSheet by remember { mutableStateOf(false) }
    // Kutlama katmanı içeriğin üstünde
    Box(
        // Tüm alan, konumu kutlama için kaydedilir
        modifier = modifier
            // Tüm alanı kapla
            .fillMaxSize()
            // Sol üst köşenin ekrandaki yeri
            .onGloballyPositioned { coordinates -> rootOffset.value = coordinates.boundsInRoot().topLeft }
    ) {
        // Kaydırılabilir içerik (küçük ekranlarda sığmazsa)
        Column(
            // Ayarlar
            modifier = Modifier
                // Tüm alan
                .fillMaxSize()
                // Kaydırma
                .verticalScroll(rememberScrollState())
                // Tüm ekranların ortak yatay boşluğu
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.medium),
            // Ögeler arası boşluk
            verticalArrangement = Arrangement.spacedBy(spacing.medium),
            // Ortala
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Kullanıcının odası: sayaç çalışırken avatar çalışır veya dinlenir
            IsometricRoom(
                // Element
                element = profile.element,
                // Avatar
                avatar = profile.avatar,
                // Masa
                desk = profile.desk,
                // Oda
                room = profile.room,
                // Vitrin (mantar panodaki çıkartmalar)
                showcase = profile.titles.showcase,
                // Sayaca göre avatarın hali
                mood = timer.avatarMood,
                // Uzun basınca düzenleyici
                onEdit = actions.onEditRoom,
                // Boyut
                modifier = Modifier
                    // Tam genişlik
                    .fillMaxWidth()
                    // Oda yüksekliği
                    .height(ROOM_HEIGHT)
            )
            // Bildirimler kapalı notu
            if (showNotificationsOff) {
                // Not kartı
                NoticeCard(
                    // Metin
                    text = stringResource(R.string.focus_notifications_off),
                    // "Ayarları aç"
                    onAction = actions.onOpenNotificationSettings,
                    // Kapatma yok (bildirim açılınca kendiliğinden kaybolur)
                    onClose = null
                )
            }
            // Seans açılamadıysa (internet yok) bu odak puan almayacak
            if (timer.pointsBlocked && timer.phase == FocusPhase.FOCUS && timer.status != FocusStatus.READY) {
                // Bilgi kartı (buton yok)
                NoticeCard(
                    // Metin
                    text = stringResource(R.string.focus_points_offline_start),
                    // Ayar yok
                    onAction = null,
                    // Kapatma yok (odak bitince kendiliğinden kaybolur)
                    onClose = null
                )
            }
            // Tam vaktinde alarm açıklaması
            if (showExactAlarmNotice) {
                // Not kartı
                NoticeCard(
                    // Metin
                    text = stringResource(R.string.focus_exact_alarm_notice),
                    // "Ayarları aç"
                    onAction = actions.onOpenExactAlarmSettings,
                    // "Kapat"
                    onClose = actions.onDismissExactAlarmNotice
                )
            }
            // Sayaç kartı
            TimerCard(
                // Sayaç
                timer = timer,
                // Kalan süre
                remainingMillis = remaining,
                // Kalan oran (çizim anında güncel)
                remainingFraction = {
                    // Toplam süre sıfırsa dolu
                    if (duration <= 0L) 1f else FocusTimerRules.remainingMillis(timer, state.settings, now()).toFloat() / duration
                },
                // Halkanın merkezi
                onRingPositioned = { center -> ringCenter.value = center },
                // Halkanın üstünde beliren puan rozeti
                pointsBadge = {
                    // Rozet
                    PointsBadge(feedback = state.pointsFeedback, onShown = actions.onPointsFeedbackShown)
                }
            ) {
                // Kayıt okunmadan butonlar gösterilmez (yanlış durum bir an görünmesin)
                if (state.loaded) {
                    // Duruma göre butonlar (kartın içinde, sahnenin üstünde yazı kalmaz)
                    Controls(
                        // Durum
                        state = state,
                        // Butonlar
                        actions = actions,
                        // Bitir onayını aç
                        onFinishClick = { showFinishDialog = true },
                        // Görev seçimini aç
                        onTaskClick = { showTaskSheet = true },
                        // Özel süre panelini aç
                        onCustomClick = { showCustomSheet = true }
                    )
                }
            }
        }
        // Odak bitince kutlama efekti
        CelebrationLayer(state = celebration, element = profile.element, modifier = Modifier.fillMaxSize())
    }
    // Bitir onayı
    if (showFinishDialog) {
        // Onay penceresi
        FinishDialog(
            // Mola mı odak mı (metin değişir)
            isBreak = timer.phase.isBreak,
            // "Bitir"
            onConfirm = {
                // Kapat
                showFinishDialog = false
                // Bitir
                actions.onFinish()
            },
            // "Vazgeç"
            onDismiss = { showFinishDialog = false }
        )
    }
    // Görev seçimi
    if (showTaskSheet) {
        // Alttan açılan panel
        TaskPickerSheet(
            // Görevler
            tasks = state.tasks,
            // Seçili görev
            selected = timer.task,
            // Seçim
            onSelect = { task ->
                // Kapat
                showTaskSheet = false
                // Kaydet
                actions.onTaskSelected(task)
            },
            // Kapat
            onDismiss = { showTaskSheet = false }
        )
    }
    // Özel süre
    if (showCustomSheet) {
        // Alttan açılan panel
        CustomDurationSheet(
            // Mevcut ayar
            settings = state.settings,
            // Kaydet
            onSave = { settings ->
                // Kapat
                showCustomSheet = false
                // Kaydet
                actions.onSettingsChanged(settings)
            },
            // Kapat
            onDismiss = { showCustomSheet = false }
        )
    }
}

// Sayaç kartı: dönemin adı, döngüdeki sıra, halka, kalan süre, seçili görev ve en altta butonlar.
// Butonlar da opak kartın içinde durur, böylece sahnenin üstünde koruyucu zeminsiz yazı kalmaz.
@Composable
private fun TimerCard(
    // Sayaç
    timer: FocusTimer,
    // Kalan süre
    remainingMillis: Long,
    // Kalan oran
    remainingFraction: () -> Float,
    // Halkanın merkezi bildirilir (kutlama için)
    onRingPositioned: (Offset) -> Unit,
    // Halkanın üst kısmında beliren puan rozeti
    pointsBadge: @Composable () -> Unit,
    // Kartın altındaki butonlar
    controls: @Composable () -> Unit
) {
    // Ortak boşluklar
    val spacing = YakamozTheme.spacing
    // Dönemin adı ("Odak", "Mola")
    val phaseName = stringResource(timer.phase.titleRes())
    // Kalan süre metni
    val clock = formatClock(remainingMillis)
    // Ekran okuyucu metni: "Odak, 18:42 kaldı"
    val ringDescription = stringResource(R.string.focus_ring_description, phaseName, clock)
    // Opak kart (sahne üstünde yazı koruyucu zemine gerek yok)
    Surface(
        // Tam genişlik
        modifier = Modifier.fillMaxWidth(),
        // Kartın köşeleri
        shape = MaterialTheme.shapes.large,
        // Kartın zemini
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        // Dikey düzen
        Column(
            // İç boşluk
            modifier = Modifier.padding(spacing.large),
            // Ortala
            horizontalAlignment = Alignment.CenterHorizontally,
            // Ögeler arası boşluk
            verticalArrangement = Arrangement.spacedBy(spacing.small)
        ) {
            // Dönemin adı (odakta ana renk, molada üçüncül renk)
            Text(
                // "Odak"
                text = phaseName,
                // Başlık stili
                style = MaterialTheme.typography.titleMedium,
                // Döneme göre renk
                color = if (timer.phase.isBreak) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
            )
            // Döngüdeki sıra
            CycleDots(completed = timer.completedInCycle)
            // Halka ve üstünde beliren puan rozeti
            Box(contentAlignment = Alignment.TopCenter) {
                // Halka ve ortasındaki yazılar
                Box(
                    // Halkanın boyutu
                    modifier = Modifier
                        // Kare
                        .size(RING_SIZE)
                        // Merkezini bildir
                        .onGloballyPositioned { coordinates -> onRingPositioned(coordinates.boundsInRoot().center) }
                        // Ekran okuyucu: içindeki yazılar yerine tek cümle "Odak, 18:42 kaldı"
                        .clearAndSetSemantics { contentDescription = ringDescription },
                    // Ortala
                    contentAlignment = Alignment.Center
                ) {
                    // Halka
                    FocusRing(
                        // Dönem
                        phase = timer.phase,
                        // Kalan oran
                        remainingFraction = remainingFraction,
                        // Çalışıyor mu
                        running = timer.status == FocusStatus.RUNNING,
                        // Kalan saniye
                        secondsLeft = remainingMillis / MILLIS_PER_SECOND,
                        // Tüm alan
                        modifier = Modifier.fillMaxSize()
                    )
                    // Ortadaki yazılar
                    Column(
                        // Halkanın içinde kalsın
                        modifier = Modifier.padding(horizontal = spacing.extraLarge),
                        // Ortala
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Kalan süre
                        Text(
                            // "18:42"
                            text = clock,
                            // Büyük rakamlar
                            style = MaterialTheme.typography.displayLarge,
                            // Kart üstü yazı rengi
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        // Odakta seçili görev
                        val task = timer.task
                        // Görev varsa ve odaktaysa
                        if (task != null && timer.phase == FocusPhase.FOCUS) {
                            // "Şu an: ..."
                            Text(
                                // Metin
                                text = stringResource(R.string.focus_current_task, task.title),
                                // Gövde stili
                                style = MaterialTheme.typography.bodyMedium,
                                // İkincil yazı rengi
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                // Ortalı
                                textAlign = TextAlign.Center,
                                // En fazla iki satır
                                maxLines = 2,
                                // Taşarsa üç nokta
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                // Puan rozeti halkanın üst kısmında
                pointsBadge()
            }
            // Halka ile butonlar arası boşluk
            Spacer(modifier = Modifier.height(spacing.small))
            // Butonlar
            controls()
        }
    }
}

// Döngüdeki 4 odaktan kaçının tamamlandığını gösteren noktalar
@Composable
private fun CycleDots(
    // Tamamlanan odak sayısı
    completed: Int
) {
    // Ortak boşluklar
    val spacing = YakamozTheme.spacing
    // Ekran okuyucu metni
    val description = pluralStringResource(R.plurals.focus_cycle_progress, FocusLimits.SESSIONS_PER_CYCLE, completed, FocusLimits.SESSIONS_PER_CYCLE)
    // Yan yana noktalar
    Row(
        // Ekran okuyucu tek cümle okusun
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
        // Noktalar arası boşluk
        horizontalArrangement = Arrangement.spacedBy(spacing.small)
    ) {
        // Her odak için bir nokta
        repeat(FocusLimits.SESSIONS_PER_CYCLE) { index ->
            // Nokta
            Surface(
                // Boyut
                modifier = Modifier.size(DOT_SIZE),
                // Yuvarlak
                shape = CircleShape,
                // Tamamlandıysa ana renk, değilse boş iz rengi
                color = if (index < completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest
            ) {}
        }
    }
}

// Duruma göre butonlar
@Composable
private fun Controls(
    // Durum
    state: FocusUiState,
    // Butonlar
    actions: FocusActions,
    // Bitir onayını aç
    onFinishClick: () -> Unit,
    // Görev seçimini aç
    onTaskClick: () -> Unit,
    // Özel süre panelini aç
    onCustomClick: () -> Unit
) {
    // Ortak boşluklar
    val spacing = YakamozTheme.spacing
    // Sayaç
    val timer = state.timer
    // Dikey düzen
    Column(
        // Tam genişlik
        modifier = Modifier.fillMaxWidth(),
        // Ögeler arası boşluk
        verticalArrangement = Arrangement.spacedBy(spacing.small),
        // Ortala
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Cevap bekleyen "Çalıştın mı?" sorusu önce gelir
        if (timer.pendingReport != null) {
            // Soru kartı
            ReportCard(onAnswer = actions.onReport)
            // Cevaplanmadan diğer butonlar gösterilmez
            return@Column
        }
        // Duruma göre
        when (timer.status) {
            // Başlamaya hazır
            FocusStatus.READY -> ReadyControls(state, actions, onTaskClick, onCustomClick)
            // Çalışıyor: Duraklat ve Bitir
            FocusStatus.RUNNING -> Row(horizontalArrangement = Arrangement.spacedBy(spacing.small)) {
                // Duraklat
                FilledTonalButton(onClick = actions.onPause) {
                    // Simge ve yazı
                    IconLabel(icon = R.drawable.ic_pause, label = R.string.focus_action_pause)
                }
                // Bitir
                OutlinedButton(onClick = onFinishClick) {
                    // Simge ve yazı
                    IconLabel(icon = R.drawable.ic_stop, label = R.string.focus_action_finish)
                }
            }
            // Duraklatıldı: Devam et ve Bitir
            FocusStatus.PAUSED -> Row(horizontalArrangement = Arrangement.spacedBy(spacing.small)) {
                // Devam et
                Button(onClick = actions.onResume) {
                    // Simge ve yazı
                    IconLabel(icon = R.drawable.ic_play, label = R.string.focus_action_resume)
                }
                // Bitir
                OutlinedButton(onClick = onFinishClick) {
                    // Simge ve yazı
                    IconLabel(icon = R.drawable.ic_stop, label = R.string.focus_action_finish)
                }
            }
        }
    }
}

// Hazır durumdaki butonlar: odakta süre ve görev seçimi ile Başlat; molada molayı başlat veya atla
@Composable
private fun ReadyControls(
    // Durum
    state: FocusUiState,
    // Butonlar
    actions: FocusActions,
    // Görev seçimini aç
    onTaskClick: () -> Unit,
    // Özel süre panelini aç
    onCustomClick: () -> Unit
) {
    // Sayaç
    val timer = state.timer
    // Döneme göre
    when (timer.phase) {
        // Odak
        FocusPhase.FOCUS -> {
            // Süre seçimi
            PresetRow(settings = state.settings, onSettingsChanged = actions.onSettingsChanged, onCustomClick = onCustomClick)
            // Görev seçimi
            TaskRow(task = timer.task, onClick = onTaskClick)
            // Başlat
            Button(onClick = actions.onStart, modifier = Modifier.fillMaxWidth()) {
                // Simge ve yazı
                IconLabel(icon = R.drawable.ic_play, label = R.string.focus_action_start)
            }
        }
        // Kısa mola
        FocusPhase.SHORT_BREAK -> {
            // Süre seçimi (mola süresini de değiştirir)
            PresetRow(settings = state.settings, onSettingsChanged = actions.onSettingsChanged, onCustomClick = onCustomClick)
            // "Molayı başlat (5 dk)"
            Button(onClick = actions.onStart, modifier = Modifier.fillMaxWidth()) {
                // Yazı
                Text(text = stringResource(R.string.focus_break_start, state.settings.breakMinutes))
            }
            // "Molayı atla"
            TextButton(onClick = actions.onSkipBreak) {
                // Yazı
                Text(text = stringResource(R.string.focus_break_skip))
            }
        }
        // Uzun mola önerisi
        FocusPhase.LONG_BREAK -> {
            // "4 odak tamamladın..."
            Text(
                // Metin
                text = pluralStringResource(R.plurals.focus_long_break_hint, timer.completedInCycle, timer.completedInCycle),
                // Gövde stili
                style = MaterialTheme.typography.bodyLarge,
                // Ortalı
                textAlign = TextAlign.Center,
                // Kart üstü yazı rengi
                color = MaterialTheme.colorScheme.onSurface
            )
            // "Uzun molayı başlat (15 dk)"
            Button(onClick = actions.onStart, modifier = Modifier.fillMaxWidth()) {
                // Yazı
                Text(text = stringResource(R.string.focus_long_break_start, FocusLimits.LONG_BREAK_MINUTES))
            }
            // Diğer seçenekler
            Row {
                // "Kısa mola al"
                TextButton(onClick = actions.onChooseShortBreak) {
                    // Yazı
                    Text(text = stringResource(R.string.focus_short_break_instead))
                }
                // "Molayı atla"
                TextButton(onClick = actions.onSkipBreak) {
                    // Yazı
                    Text(text = stringResource(R.string.focus_break_skip))
                }
            }
        }
    }
}

// Süre seçimi: 25/5, 50/10 ve Özel
@Composable
private fun PresetRow(
    // Mevcut ayar
    settings: FocusSettings,
    // Hazır seçenek seçildi
    onSettingsChanged: (FocusSettings) -> Unit,
    // Özel'e basıldı
    onCustomClick: () -> Unit
) {
    // Ortak boşluklar
    val spacing = YakamozTheme.spacing
    // Yan yana çipler
    Row(
        // Çipler arası boşluk
        horizontalArrangement = Arrangement.spacedBy(spacing.small),
        // Dikeyde ortala
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Her seçenek için
        FocusPreset.entries.forEach { preset ->
            // Seçim çipi
            FilterChip(
                // Seçili mi
                selected = settings.preset == preset,
                // Basınca: Özel panel açar, diğerleri hemen seçilir
                onClick = { if (preset == FocusPreset.CUSTOM) onCustomClick() else onSettingsChanged(settings.copy(preset = preset)) },
                // Yazı
                label = { Text(text = stringResource(preset.labelRes())) }
            )
        }
    }
}

// Görev seçim satırı
@Composable
private fun TaskRow(
    // Seçili görev (yoksa null)
    task: FocusTask?,
    // Basınca
    onClick: () -> Unit
) {
    // Ortak boşluklar
    val spacing = YakamozTheme.spacing
    // Basılabilir opak satır
    Surface(
        // Basınca
        onClick = onClick,
        // Tam genişlik
        modifier = Modifier.fillMaxWidth(),
        // Köşeler
        shape = MaterialTheme.shapes.medium,
        // Zemin
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        // Yazı ve ok
        Row(
            // İç boşluk
            modifier = Modifier.padding(horizontal = spacing.medium, vertical = spacing.medium),
            // Dikeyde ortala
            verticalAlignment = Alignment.CenterVertically
        ) {
            // "Görev: ..." veya "Görev seç (isteğe bağlı)"
            Text(
                // Metin
                text = if (task != null) stringResource(R.string.focus_task_selected, task.title) else stringResource(R.string.focus_task_pick),
                // Gövde stili
                style = MaterialTheme.typography.bodyLarge,
                // Kart üstü yazı rengi
                color = if (task != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                // Tek satır
                maxLines = 1,
                // Taşarsa üç nokta
                overflow = TextOverflow.Ellipsis,
                // Kalan genişlik
                modifier = Modifier.weight(1f)
            )
            // Sağ ok
            Icon(painter = painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// "Çalıştın mı?" kartı. Cevap şimdilik telefonda saklanır, puan adımında kullanılacak.
@Composable
private fun ReportCard(
    // Cevap (true: çalıştım)
    onAnswer: (Boolean) -> Unit
) {
    // Ortak boşluklar
    val spacing = YakamozTheme.spacing
    // Opak kart
    Surface(
        // Tam genişlik
        modifier = Modifier.fillMaxWidth(),
        // Köşeler (kartın içinde daha küçük)
        shape = MaterialTheme.shapes.medium,
        // Vurgulu zemin
        color = MaterialTheme.colorScheme.secondaryContainer,
        // Zeminin yazı rengi
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
    ) {
        // Dikey düzen
        Column(
            // İç boşluk
            modifier = Modifier.padding(spacing.large),
            // Ögeler arası boşluk
            verticalArrangement = Arrangement.spacedBy(spacing.small),
            // Ortala
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // "Odak süresi bitti"
            Text(text = stringResource(R.string.focus_report_title), style = MaterialTheme.typography.titleMedium)
            // "Çalıştın mı?"
            Text(text = stringResource(R.string.focus_report_question), style = MaterialTheme.typography.headlineSmall)
            // Cevaplar
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.small)) {
                // "Pek sayılmaz"
                OutlinedButton(onClick = { onAnswer(false) }) {
                    // Yazı
                    Text(text = stringResource(R.string.focus_report_no))
                }
                // "Evet, çalıştım"
                Button(onClick = { onAnswer(true) }) {
                    // Yazı
                    Text(text = stringResource(R.string.focus_report_yes))
                }
            }
        }
    }
}

// Bilgi notu kartı (bildirimler kapalı, tam vaktinde alarm)
@Composable
private fun NoticeCard(
    // Metin
    text: String,
    // "Ayarları aç" (null ise gösterilmez)
    onAction: (() -> Unit)?,
    // "Kapat" (null ise gösterilmez)
    onClose: (() -> Unit)?
) {
    // Ortak boşluklar
    val spacing = YakamozTheme.spacing
    // Opak kart
    Surface(
        // Tam genişlik
        modifier = Modifier.fillMaxWidth(),
        // Köşeler
        shape = MaterialTheme.shapes.large,
        // Zemin
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        // Metin ve butonlar
        Column(modifier = Modifier.padding(start = spacing.medium, end = spacing.small, top = spacing.medium)) {
            // Açıklama
            Text(
                // Metin
                text = text,
                // Gövde stili
                style = MaterialTheme.typography.bodyMedium,
                // İkincil yazı rengi
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                // Sağda biraz boşluk
                modifier = Modifier.padding(end = spacing.small)
            )
            // Butonlar sağda
            Row(modifier = Modifier.align(Alignment.End)) {
                // "Kapat"
                if (onClose != null) {
                    // Buton
                    TextButton(onClick = onClose) {
                        // Yazı
                        Text(text = stringResource(R.string.focus_notice_close))
                    }
                }
                // "Ayarları aç"
                if (onAction != null) {
                    // Buton
                    TextButton(onClick = onAction) {
                        // Yazı
                        Text(text = stringResource(R.string.focus_open_settings))
                    }
                }
            }
        }
    }
}

// Butonun içindeki simge ve yazı
@Composable
private fun IconLabel(
    // Simge
    icon: Int,
    // Yazı
    label: Int
) {
    // Simge (yazı zaten okunduğu için ekran okuyucuya ayrıca söylenmez)
    Icon(painter = painterResource(icon), contentDescription = null, modifier = Modifier.size(BUTTON_ICON_SIZE))
    // Simge ile yazı arası boşluk
    Spacer(modifier = Modifier.size(YakamozTheme.spacing.small))
    // Yazı
    Text(text = stringResource(label))
}

// Hazır seçeneğin çip yazısı
private fun FocusPreset.labelRes(): Int = when (this) {
    // "25/5"
    FocusPreset.CLASSIC -> R.string.focus_preset_classic
    // "50/10"
    FocusPreset.LONG -> R.string.focus_preset_long
    // "Özel"
    FocusPreset.CUSTOM -> R.string.focus_preset_custom
}

// Bildirim gösterilebilir mi (Android 13+ izni ve uygulamanın bildirim ayarı)
private fun Context.notificationsEnabled(): Boolean {
    // Android 13 ve üstünde çalışma anı izni
    val permitted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        // İzin verildi mi
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    // İzin ve ayar birlikte
    return permitted && NotificationManagerCompat.from(this).areNotificationsEnabled()
}

// Tam vaktinde alarm kurulabilir mi (Android 12 öncesinde izin gerekmez)
private fun Context.exactAlarmAllowed(): Boolean =
    // Android 12 ve üstünde izne bak
    Build.VERSION.SDK_INT < Build.VERSION_CODES.S || getSystemService<AlarmManager>()?.canScheduleExactAlarms() == true

// Uygulamanın bildirim ayarları sayfasını açar
private fun Context.openNotificationSettings() {
    // Bildirim ayarları
    startActivity(
        // Bu uygulamanın sayfası
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
    )
}

// "Alarmlar ve hatırlatıcılar" izin sayfasını açar (Android 12+)
private fun Context.openExactAlarmSettings() {
    // Android 12 öncesinde böyle bir sayfa yok
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    // Bu uygulamanın izin sayfası
    startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:$packageName".toUri()))
}

// Odanın yüksekliği
private val ROOM_HEIGHT = 200.dp

// Halkanın boyutu
private val RING_SIZE = 248.dp

// Döngü noktasının boyutu
private val DOT_SIZE = 8.dp

// Buton simgesinin boyutu
private val BUTTON_ICON_SIZE = 18.dp

// Bir saniyenin milisaniye karşılığı
private const val MILLIS_PER_SECOND = 1_000L
