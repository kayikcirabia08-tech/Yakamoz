package com.rabis.yakamoz.feature.container

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rabis.yakamoz.domain.model.Avatar
import com.rabis.yakamoz.domain.model.AvatarMood
import com.rabis.yakamoz.domain.model.Customization
import com.rabis.yakamoz.domain.model.CustomizationSection
import com.rabis.yakamoz.domain.model.DeskSetup
import com.rabis.yakamoz.domain.model.RoomSetup
import com.rabis.yakamoz.domain.model.Element
import com.rabis.yakamoz.domain.model.PersonalSpaceSummary
import com.rabis.yakamoz.domain.model.TodayProgress
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.tooling.preview.Preview
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.domain.model.AppTheme
import com.rabis.yakamoz.feature.home.TabEmptyState
import com.rabis.yakamoz.feature.home.UpcomingFeature
import com.rabis.yakamoz.feature.home.loopWave
import com.rabis.yakamoz.feature.home.rememberLoopProgress
import com.rabis.yakamoz.domain.model.Streak
import com.rabis.yakamoz.domain.model.PointLimits

// Konteynerlar sekmesi. Üstte selamlama ve kişisel alan kartı, altında ortak odalar (davetler, oda kartları, "Oda kur"),
// en altta ileride gelecek özellikleri anlatan bölüm.
@Composable
fun ContainersScreen(
    // Kullanıcının takma adı (selamlamada kullanılır)
    nick: String,
    // Kullanıcının elementi (avatarın şekli)
    element: Element,
    // Kullanıcının avatar, masa ve oda seçimleri
    customization: Customization,
    // Çalışma serisi
    streak: Streak,
    // Odaya uzun basınca "Odamı düzenle" ekranını açar (basılan yere göre bölümle)
    onEditRoom: (CustomizationSection) -> Unit,
    // Avatarın hali (odak sayacı çalışıyorsa çalışma veya dinlenme)
    avatarMood: AvatarMood,
    // Kişisel alan kartına basılınca çağrılır
    onOpenPersonalContainer: () -> Unit,
    // Bir ortak odaya basılınca çağrılır
    onOpenSharedRoom: (String) -> Unit,
    // "Oda kur" basılınca çağrılır
    onCreateRoom: () -> Unit,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier,
    // Kişisel konteyneri hazırlayan ViewModel (Hilt verir)
    viewModel: ContainersViewModel = hiltViewModel()
) {
    // Bugünkü ilerleme ve sıradaki görev, sadece telefondaki önbellekten hesaplanır
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    // Ortak odalar bölümü (sekme görünürken canlı dinlenir)
    val shared by viewModel.shared.collectAsStateWithLifecycle()
    // Alt bilgi mesajlarının durumu
    val snackbarHostState = remember { SnackbarHostState() }
    // Metinleri çözmek için bağlam
    val context = LocalContext.current
    // Davet işlemlerinin sonuçlarını alt mesajla göster
    LaunchedEffect(viewModel, snackbarHostState) {
        // Her olay için
        viewModel.events.collect { event ->
            // Sonucun mesajı (başarılıysa yok)
            val message = (event as? RoomEvent.Result)?.result?.messageRes() ?: return@collect
            // Göster
            snackbarHostState.showSnackbar(context.getString(message))
        }
    }
    // Sekme her öne geldiğinde: kişisel konteynerin hazır olduğundan emin ol ve günü yenile
    LifecycleResumeEffect(viewModel) {
        // Sekme gösterildi
        viewModel.onScreenShown()
        // Duraklarken yapılacak bir şey yok
        onPauseOrDispose { }
    }
    // İçerik ve alt mesajlar üst üste
    Box(modifier = modifier.fillMaxSize()) {
    // Görünümü çiz
    ContainersContent(
        // Selamlamadaki ad
        nick = nick,
        // Element
        element = element,
        // Seçimler
        customization = customization,
        // Seri
        streak = streak,
        // Uzun basma
        onEditRoom = onEditRoom,
        // Avatarın hali
        avatarMood = avatarMood,
        // Kartın özeti
        summary = summary,
        // Kart dokunuşu
        onOpenPersonalContainer = onOpenPersonalContainer,
        // Ortak odalar
        sharedRooms = {
            // Bölüm
            SharedRoomsSection(
                // Durum
                state = shared,
                // Oda kur
                onCreateRoom = onCreateRoom,
                // Odayı aç
                onOpenRoom = onOpenSharedRoom,
                // Kabul
                onAcceptInvite = viewModel::onAcceptInvite,
                // Reddet
                onDeclineInvite = viewModel::onDeclineInvite
            )
        }
    )
    // Alt mesajlar
    SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

// Konteynerlar sekmesinin görünümü (önizlemede ViewModel olmadan çizilebilsin diye ayrı)
@Composable
private fun ContainersContent(
    // Kullanıcının takma adı
    nick: String,
    // Kullanıcının elementi
    element: Element,
    // Kullanıcının avatar, masa ve oda seçimleri
    customization: Customization,
    // Çalışma serisi
    streak: Streak,
    // Odaya uzun basınca "Odamı düzenle" ekranını açar
    onEditRoom: (CustomizationSection) -> Unit,
    // Avatarın hali (odak sayacı çalışıyorsa çalışma veya dinlenme)
    avatarMood: AvatarMood,
    // Kartın özeti (henüz hesaplanmadıysa null)
    summary: PersonalSpaceSummary?,
    // Kişisel alan kartına basılınca çağrılır
    onOpenPersonalContainer: () -> Unit,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier,
    // Ortak odalar bölümü (önizlemede boş)
    sharedRooms: @Composable () -> Unit = {}
) {
    // Ortak boş durum ekranı
    TabEmptyState(
        // "Konteynerların burada yaşayacak"
        titleRes = R.string.containers_empty_title,
        // Açıklama
        bodyRes = R.string.containers_empty_body,
        // Gelecek özellikler
        upcoming = ContainersUpcoming,
        // Üst üste duran, süzülen kartlar
        illustration = { illustrationModifier -> StackedCardsIllustration(modifier = illustrationModifier) },
        // Görünüm ayarları
        modifier = modifier,
        // En üstte selamlama ve kişisel alan kartı
        header = {
            // Selamlama ve kart alt alta
            Column(verticalArrangement = Arrangement.spacedBy(YakamozTheme.spacing.medium)) {
                // Günün saatine göre selamlama ve günün cümlesi
                GreetingHeader(nick = nick)
                // Büyük, süzülen Kişisel Alanım kartı: oda, avatar ve sıradaki görev
                PersonalSpaceCard(
                    // Element
                    element = element,
                    // Seçimler
                    customization = customization,
                    // Seri
                    streak = streak,
                    // Kartın özeti
                    summary = summary,
                    // Karta dokununca konteyneri aç
                    onClick = onOpenPersonalContainer,
                    // Odaya uzun basınca düzenleyiciyi aç
                    onEditRoom = onEditRoom,
                    // Avatarın hali
                    avatarMood = avatarMood
                )
                // Ortak odalar
                sharedRooms()
            }
        }
    )
}

// Konteynerlar sekmesinde "yakında" gösterilen özellikler
private val ContainersUpcoming = listOf(
    // Fotoğraflı notlar
    UpcomingFeature(R.string.containers_upcoming_photo_notes_title, R.string.containers_upcoming_photo_notes_body),
    // Herkese açık konteynerlar
    UpcomingFeature(R.string.containers_upcoming_public_title, R.string.containers_upcoming_public_body)
)

// Üst üste duran üç kart çizimi. Her kart kendi temposunda hafifçe yukarı aşağı süzülür.
// En öndeki kartta küçük bir görev listesi vardır, ilk görev vurgu renginde işaretlidir.
@Composable
private fun StackedCardsIllustration(
    // Görünüm ayarları (boyut dışarıdan verilir)
    modifier: Modifier = Modifier
) {
    // Süzülme döngüsünün ilerlemesi
    val progress = rememberLoopProgress(durationMillis = FLOAT_LOOP_MILLIS)
    // En arkadaki kartın rengi
    val backColor = MaterialTheme.colorScheme.surfaceContainerHighest
    // Ortadaki kartın rengi
    val middleColor = MaterialTheme.colorScheme.primaryContainer
    // En öndeki kartın rengi
    val frontColor = MaterialTheme.colorScheme.primary
    // Öndeki karttaki çizgilerin rengi
    val lineColor = MaterialTheme.colorScheme.onPrimary
    // İşaretli görevin rengi
    val accentColor = YakamozTheme.extendedColors.accent
    // Çizim alanı
    Canvas(modifier = modifier) {
        // Döngünün o anki değeri (sadece çizim sırasında okunur)
        val t = progress.value
        // Kartın genişliği: alanın genişliğine ve yüksekliğine sığacak kadar
        val cardWidth = minOf(size.width * 0.6f, size.height * 1.0f)
        // Kartın yüksekliği
        val cardHeight = cardWidth * 0.58f
        // Süzülme genliği (piksel)
        val amplitude = size.height * 0.025f
        // Alanın yatay ortası
        val centerX = size.width / 2f
        // Alanın dikey ortası
        val centerY = size.height / 2f

        // Verilen boyda, verilen dikey merkezde yuvarlak köşeli kart çizen yardımcı
        fun drawCard(scale: Float, cardCenterY: Float, color: Color): Pair<Offset, Size> {
            // Ölçeklenmiş kart boyutu
            val cardSize = Size(cardWidth * scale, cardHeight * scale)
            // Kartın sol üst köşesi
            val topLeft = Offset(centerX - cardSize.width / 2f, cardCenterY - cardSize.height / 2f)
            // Kartı çiz
            drawRoundRect(
                // Kart rengi
                color = color,
                // Konum
                topLeft = topLeft,
                // Boyut
                size = cardSize,
                // Köşe yuvarlaklığı karta oranlı
                cornerRadius = CornerRadius(cardSize.width * 0.08f)
            )
            // Konumu ve boyutu geri ver (öndeki kartın içi çizilirken lazım)
            return topLeft to cardSize
        }

        // En arkadaki kart: küçük, en üstte
        drawCard(scale = 0.78f, cardCenterY = centerY - cardHeight * 0.4f + amplitude * loopWave(t, 0f), color = backColor)
        // Ortadaki kart
        drawCard(scale = 0.89f, cardCenterY = centerY - cardHeight * 0.17f + amplitude * loopWave(t, 0.2f), color = middleColor)
        // En öndeki kart, konumu ve boyutu içini çizmek için saklanır
        val (frontTopLeft, frontSize) = drawCard(
            // Tam boy
            scale = 1f,
            // En altta
            cardCenterY = centerY + cardHeight * 0.14f + amplitude * loopWave(t, 0.4f),
            // Ana renk
            color = frontColor
        )
        // Görev çizgilerinin kalınlığı
        val lineThickness = frontSize.height * 0.09f
        // Her görev satırının genişlik oranı
        val lineWidths = listOf(0.5f, 0.38f, 0.56f)
        // Üç görev satırını çiz
        lineWidths.forEachIndexed { index, widthRatio ->
            // Satırın dikey konumu
            val rowY = frontTopLeft.y + frontSize.height * (0.28f + index * 0.22f)
            // İşaret dairesinin merkezi
            val dotCenter = Offset(frontTopLeft.x + frontSize.width * 0.13f, rowY)
            // İşaret dairesinin yarıçapı
            val dotRadius = lineThickness * 0.85f
            // İlk görev tamamlanmış: dolu vurgu dairesi, diğerleri boş çember
            if (index == 0) {
                // Dolu vurgu dairesi
                drawCircle(color = accentColor, radius = dotRadius, center = dotCenter)
            } else {
                // Boş çember
                drawCircle(
                    // Çizgi renginin soluk hali
                    color = lineColor.copy(alpha = 0.6f),
                    // Yarıçap
                    radius = dotRadius,
                    // Merkez
                    center = dotCenter,
                    // Sadece çerçeve
                    style = Stroke(width = lineThickness * 0.35f)
                )
            }
            // Görev yazısını temsil eden yuvarlak uçlu çizgi
            drawRoundRect(
                // Tamamlanan görev soluk, diğerleri net
                color = if (index == 0) lineColor.copy(alpha = 0.55f) else lineColor,
                // Çizginin sol üst köşesi
                topLeft = Offset(frontTopLeft.x + frontSize.width * 0.24f, rowY - lineThickness / 2f),
                // Çizginin boyutu
                size = Size(frontSize.width * widthRatio, lineThickness),
                // Tam yuvarlak uçlar
                cornerRadius = CornerRadius(lineThickness / 2f)
            )
        }
    }
}

// Süzülme döngüsünün süresi (milisaniye)
private const val FLOAT_LOOP_MILLIS = 4_200

// Android Studio önizlemesi
@Preview(showBackground = true)
@Composable
private fun ContainersScreenPreview() {
    // Ateş temasıyla göster
    YakamozTheme(appTheme = AppTheme.FIRE) {
        // Ekranı örnek takma adla, ViewModel olmadan çiz
        ContainersContent(
            // Örnek ad
            nick = "Yakamoz",
            // Örnek element
            element = Element.FIRE,
            // Başlangıç seçimleri (0 puan)
            customization = Customization(
                // Varsayılan avatar
                avatar = Avatar.Default,
                // Boş masa
                desk = DeskSetup.resolve(points = 0L),
                // Boş oda
                room = RoomSetup.resolve(points = 0L)
            ),
            // Örnek seri: dün sayılmış 3 gün
            streak = Streak(days = 3, lastDay = PointLimits.dayIndex(System.currentTimeMillis()) - 1),
            // Uzun basma
            onEditRoom = {},
            // Avatar boşta
            avatarMood = AvatarMood.IDLE,
            // Örnek özet
            summary = PersonalSpaceSummary(progress = TodayProgress(done = 2, total = 5), nextTask = null),
            // Kart dokunuşu
            onOpenPersonalContainer = {}
        )
    }
}
