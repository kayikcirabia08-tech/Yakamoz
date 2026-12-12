package com.rabis.yakamoz.feature.social

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.avatar.ElementSpirit
import com.rabis.yakamoz.core.avatar.SPIRIT_HEIGHT_RATIO
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.ui.celebration.CelebrationLayer
import com.rabis.yakamoz.core.ui.celebration.rememberCelebrationState
import com.rabis.yakamoz.core.ui.pressScale
import com.rabis.yakamoz.core.util.rememberAnimationsEnabled
import com.rabis.yakamoz.domain.model.Avatar
import com.rabis.yakamoz.domain.model.Element
import com.rabis.yakamoz.domain.model.NudgeMessage
import com.rabis.yakamoz.domain.model.NudgeResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Dürtme mesajı seçme paneli: alttan açılır, üstte dürtülecek arkadaşın avatarı, altta temanın renklerinde
// konuşma balonları ve her balonun yanında mesaja uygun küçük bir çizim. Balona dokununca balon avatara doğru uçar,
// dürtme gönderilir; gerçekten gönderildiyse avatar zıplar, elementin efekti ve "Gönderildi!" yazısı çıkar.
// "Animasyonları kaldır" açıkken uçma ve zıplama olmaz, sadece yazı kısa bir süre görünür.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NudgeSheet(
    // Dürtülecek kişinin nick'i
    nick: String,
    // Arkadaşın elementi
    element: Element,
    // Arkadaşın avatarı
    avatar: Avatar,
    // Mesaj seçilince gönderir; sonuç gelince verilen fonksiyonu çağırır
    onSend: (NudgeMessage, (NudgeResult) -> Unit) -> Unit,
    // Panel kapanınca
    onDismiss: () -> Unit
) {
    // Panelin durumu: yarım açılmadan tam açılır
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // Kapatma animasyonu için kapsam
    val scope = rememberCoroutineScope()
    // Telefonda animasyonlar açık mı
    val animated = rememberAnimationsEnabled()
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Uçan (seçilmiş) mesaj, yoksa null
    var flying by remember { mutableStateOf<NudgeMessage?>(null) }
    // Gönderildi mi (efekt ve zıplama)
    var sent by remember { mutableStateOf(false) }
    // Uçuşun ilerlemesi (0 yerinde, 1 avatarda)
    val flight = remember { Animatable(0f) }
    // "Gönderildi!" yazısının büyüklüğü (0 görünmez, 1 tam)
    val sentScale = remember { Animatable(0f) }
    // Avatarın merkezi (ekran koordinatı)
    var avatarCenter by remember { mutableStateOf(Offset.Zero) }
    // Panel içeriğinin sol üst köşesi (efekt katmanı buna göre)
    var contentTopLeft by remember { mutableStateOf(Offset.Zero) }
    // Balonların merkezleri (ekran koordinatı)
    val bubbleCenters = remember { mutableStateMapOf<NudgeMessage, Offset>() }
    // Elementin kutlama efekti
    val celebration = rememberCelebrationState()
    // Panel kapanmaya başladı mı (kapandı bildirimi bir kez yapılsın)
    var closing by remember { mutableStateOf(false) }
    // Paneli kaydırarak kapatıp sonra kapandı bildir
    fun close() {
        // Zaten kapanıyorsa bir şey yapma
        if (closing) return
        // İşaretle
        closing = true
        // Kaydırarak kapat, bitince bildir
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
    }
    // Gönderildiyse kutla ve kısa bir süre sonra kapat
    LaunchedEffect(sent) {
        // Henüz değilse bir şey yapma
        if (!sent) return@LaunchedEffect
        // Efekt avatarın merkezinden çıksın
        celebration.play(origin = avatarCenter - contentTopLeft)
        // Yazı yaylanarak büyüsün (animasyon kapalıysa hemen)
        if (animated) sentScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) else sentScale.snapTo(1f)
        // Görünsün diye bekle
        delay(SENT_HOLD_MILLIS)
        // Kapat
        close()
    }
    // Alttan açılan panel (opak zemin)
    ModalBottomSheet(onDismissRequest = { if (!closing) { closing = true; onDismiss() } }, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        // İçerik ve üstündeki efekt
        Box(modifier = Modifier.fillMaxWidth().onGloballyPositioned { contentTopLeft = it.boundsInRoot().topLeft }) {
            // Alt alta
            Column(
                // Kenar ve alt boşluk
                modifier = Modifier.fillMaxWidth().padding(start = spacing.screenHorizontal, end = spacing.screenHorizontal, bottom = spacing.large),
                // Ortala
                horizontalAlignment = Alignment.CenterHorizontally,
                // Aralık
                verticalArrangement = Arrangement.spacedBy(spacing.small)
            ) {
                // Avatar ve üstünde "Gönderildi!"
                Box(contentAlignment = Alignment.TopCenter) {
                    // Arkadaşın avatarı; gönderilince zıplar
                    ElementSpirit(
                        // Element
                        element = element,
                        // Avatar
                        avatar = avatar,
                        // Gönderilince selam verir
                        greet = sent,
                        // Boyut ve merkezinin yeri
                        modifier = Modifier
                            // Boyut
                            .size(width = AVATAR_WIDTH, height = AVATAR_WIDTH * SPIRIT_HEIGHT_RATIO)
                            // Merkezini kaydet (balonlar buraya uçar)
                            .onGloballyPositioned { avatarCenter = it.boundsInRoot().center }
                    )
                    // "Gönderildi!" (gönderilince belirir, ekran okuyucu okur)
                    if (sent) Surface(
                        // Ana renk kapsül (kendi zemini üzerinde kontrast kontrol edilmiş çift)
                        color = MaterialTheme.colorScheme.primary,
                        // Yazı rengi
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        // Yuvarlak
                        shape = MaterialTheme.shapes.large,
                        // Yaylanarak büyüme, duyuru
                        modifier = Modifier
                            // Büyüklük
                            .graphicsLayer { scaleX = sentScale.value; scaleY = sentScale.value }
                            // Duyurulsun
                            .semantics { liveRegion = LiveRegionMode.Polite }
                    ) {
                        // Yazı
                        Text(
                            text = stringResource(R.string.nudge_sheet_sent),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = spacing.medium, vertical = spacing.extraSmall)
                        )
                    }
                }
                // "Ece için bir mesaj seç"
                Text(text = stringResource(R.string.nudge_dialog_title, nick), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                // Her mesaj bir balon
                NudgeMessage.entries.forEachIndexed { index, message ->
                    // Bu balon mu uçuyor
                    val isFlying = flying == message
                    // Balonun avatara olan uzaklığı
                    val toAvatar = (bubbleCenters[message] ?: avatarCenter).let { avatarCenter - it }
                    // Konuşma balonu
                    NudgeBubble(
                        // Mesaj
                        message = message,
                        // Renk sırası
                        index = index,
                        // Seçim sürerken başka balona basılamaz
                        enabled = flying == null,
                        // Dokununca
                        onClick = {
                            // Uçacak balon
                            flying = message
                            // Gönder; sonuç gelince
                            onSend(message) { result ->
                                // Başarılıysa kutla, değilse kapat (mesaj alt kısımda söylenir)
                                if (result == NudgeResult.SENT) sent = true else close()
                            }
                            // Uçuş (animasyon kapalıysa yok)
                            if (animated) scope.launch { flight.animateTo(1f, tween(FLIGHT_MILLIS, easing = FastOutSlowInEasing)) }
                        },
                        // Konum ve uçuş
                        modifier = Modifier
                            // Uçan balon diğerlerinin üstünde
                            .zIndex(if (isFlying) 1f else 0f)
                            // Merkezini kaydet
                            .onGloballyPositioned { bubbleCenters[message] = it.boundsInRoot().center }
                            // Uçuş: avatara doğru kayar, küçülür ve solar (zaman sadece çizimde okunur)
                            .graphicsLayer {
                                // Uçmuyorsa dokunma
                                if (!isFlying) return@graphicsLayer
                                // İlerleme
                                val p = flight.value
                                // Kayma
                                translationX = toAvatar.x * p
                                translationY = toAvatar.y * p
                                // Küçülme
                                scaleX = 1f - FLIGHT_SHRINK * p
                                scaleY = 1f - FLIGHT_SHRINK * p
                                // Solma
                                alpha = 1f - p
                            }
                    )
                }
            }
            // Gönderilince elementin efekti (dokunuşları engellemez)
            CelebrationLayer(state = celebration, element = element, modifier = Modifier.matchParentSize())
        }
    }
}

// Tek bir konuşma balonu: solda mesaja uygun küçük çizim, yanında mesaj. Temanın kutu renkleri sırayla kullanılır.
@Composable
private fun NudgeBubble(
    // Mesaj
    message: NudgeMessage,
    // Sıra (renk seçimi)
    index: Int,
    // Basılabilir mi
    enabled: Boolean,
    // Dokununca
    onClick: () -> Unit,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Renk çifti (kendi zemini üzerinde kontrast kontrol edilmiş "on" renkleri)
    val (container, content) = bubbleColors(index)
    // Basılma durumu (küçülme efekti)
    val interactionSource = remember { MutableInteractionSource() }
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Basılabilen balon
    Surface(
        // Gönder
        onClick = onClick,
        // Seçim sürerken pasif
        enabled = enabled,
        // Zemin
        color = container,
        // Yazı ve çizim rengi
        contentColor = content,
        // Konuşma balonu: üç köşe yuvarlak, sol alt köşe sivri (avatara bakan kuyruk hissi)
        shape = MaterialTheme.shapes.large.copy(bottomStart = MaterialTheme.shapes.extraSmall.bottomStart),
        // Basılma kaynağı
        interactionSource = interactionSource,
        // Tam genişlik, basılınca küçülme
        modifier = modifier.fillMaxWidth().pressScale(interactionSource)
    ) {
        // Çizim ve yazı yan yana
        Row(modifier = Modifier.padding(horizontal = spacing.medium, vertical = spacing.small), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.medium)) {
            // Mesajın küçük çizimi
            NudgeDoodle(message = message, color = content, modifier = Modifier.size(DOODLE_SIZE))
            // Mesaj
            Text(text = stringResource(message.textRes()), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        }
    }
}

// Balonun renk çifti (zemin, yazı): sırayla ana, ikincil, üçüncül renk kutuları ve yüksek kart tonu
@Composable
private fun bubbleColors(index: Int): Pair<Color, Color> {
    // Temanın renkleri
    val colors = MaterialTheme.colorScheme
    // Sıraya göre
    return when (index % BUBBLE_COLOR_COUNT) {
        // Ana renk kutusu
        0 -> colors.primaryContainer to colors.onPrimaryContainer
        // İkincil renk kutusu
        1 -> colors.secondaryContainer to colors.onSecondaryContainer
        // Üçüncül renk kutusu
        2 -> colors.tertiaryContainer to colors.onTertiaryContainer
        // Yüksek kart tonu
        else -> colors.surfaceContainerHighest to colors.onSurface
    }
}

// Mesaja uygun küçük çizim (Canvas, resim dosyası yok): birlikte çalışalım için açık kitap, başarabilirsin için
// yıldız, masana dön için saat, gurur duyuyorum için kalp. Balonun yazı renginde çizilir.
@Composable
private fun NudgeDoodle(
    // Mesaj
    message: NudgeMessage,
    // Çizim rengi
    color: Color,
    // Boyut
    modifier: Modifier = Modifier
) {
    // Çizim alanı (süsleme, ekran okuyucu okumaz)
    Canvas(modifier = modifier) {
        // Mesaja göre
        when (message) {
            // Açık kitap
            NudgeMessage.STUDY_TOGETHER -> drawOpenBook(color)
            // Yıldız
            NudgeMessage.YOU_GOT_THIS -> drawStar(color)
            // Saat
            NudgeMessage.BACK_TO_DESK -> drawClock(color)
            // Kalp
            NudgeMessage.PROUD_OF_YOU -> drawHeart(color)
        }
    }
}

// Açık kitap: ortada sırt, iki yanda kavisli sayfalar ve satırlar
private fun DrawScope.drawOpenBook(color: Color) {
    // Kısa ölçüler
    val w = size.width
    val h = size.height
    // Çizgi kalınlığı
    val stroke = Stroke(width = w * LINE_RATIO)
    // Sol sayfa
    val left = Path().apply {
        moveTo(w * 0.5f, h * 0.3f)
        quadraticTo(w * 0.3f, h * 0.18f, w * 0.06f, h * 0.26f)
        lineTo(w * 0.06f, h * 0.8f)
        quadraticTo(w * 0.3f, h * 0.72f, w * 0.5f, h * 0.84f)
        close()
    }
    // Sağ sayfa
    val right = Path().apply {
        moveTo(w * 0.5f, h * 0.3f)
        quadraticTo(w * 0.7f, h * 0.18f, w * 0.94f, h * 0.26f)
        lineTo(w * 0.94f, h * 0.8f)
        quadraticTo(w * 0.7f, h * 0.72f, w * 0.5f, h * 0.84f)
        close()
    }
    // Sayfaların hafif dolgusu
    drawPath(left, color.copy(alpha = FILL_ALPHA))
    drawPath(right, color.copy(alpha = FILL_ALPHA))
    // Kenarları
    drawPath(left, color, style = stroke)
    drawPath(right, color, style = stroke)
    // Satırlar
    for (i in 0 until 2) {
        // Satırın yüksekliği
        val y = h * (0.45f + i * 0.14f)
        // Sol sayfa satırı
        drawLine(color, Offset(w * 0.16f, y), Offset(w * 0.4f, y), strokeWidth = stroke.width * 0.7f)
        // Sağ sayfa satırı
        drawLine(color, Offset(w * 0.6f, y), Offset(w * 0.84f, y), strokeWidth = stroke.width * 0.7f)
    }
}

// Beş köşeli yuvarlak hatlı yıldız
private fun DrawScope.drawStar(color: Color) {
    // Merkez
    val c = center
    // Dış ve iç yarıçap
    val outer = size.minDimension * 0.46f
    val inner = outer * STAR_INNER_RATIO
    // Yıldız yolu
    val star = Path().apply {
        // On köşe (dış ve iç sırayla)
        for (i in 0 until 10) {
            // Yarıçap
            val r = if (i % 2 == 0) outer else inner
            // Açı (tepe yukarıda)
            val angle = -PI / 2 + i * PI / 5
            // Nokta
            val x = c.x + r * cos(angle).toFloat()
            val y = c.y + r * sin(angle).toFloat()
            // İlk noktaya git, sonrakilere çizgi
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        // Kapat
        close()
    }
    // Dolgu
    drawPath(star, color)
}

// Saat: yuvarlak kadran, iki akrep-yelkovan ve tepede küçük düğme
private fun DrawScope.drawClock(color: Color) {
    // Yarıçap
    val r = size.minDimension * 0.4f
    // Merkez biraz aşağıda (düğmeye yer)
    val c = Offset(center.x, center.y + size.height * 0.05f)
    // Çizgi kalınlığı
    val width = size.width * LINE_RATIO
    // Kadranın hafif dolgusu
    drawCircle(color.copy(alpha = FILL_ALPHA), radius = r, center = c)
    // Kadran
    drawCircle(color, radius = r, center = c, style = Stroke(width = width))
    // Tepedeki düğme
    drawLine(color, Offset(c.x, c.y - r), Offset(c.x, c.y - r - size.height * 0.08f), strokeWidth = width * 1.4f)
    // Akrep (yukarı)
    drawLine(color, c, Offset(c.x, c.y - r * 0.6f), strokeWidth = width)
    // Yelkovan (sağa)
    drawLine(color, c, Offset(c.x + r * 0.45f, c.y + r * 0.1f), strokeWidth = width)
}

// Kalp: iki kavisle çizilmiş dolu kalp
private fun DrawScope.drawHeart(color: Color) {
    // Kısa ölçüler
    val w = size.width
    val h = size.height
    // Kalp yolu
    val heart = Path().apply {
        moveTo(w * 0.5f, h * 0.86f)
        cubicTo(w * 0.1f, h * 0.6f, w * 0.0f, h * 0.3f, w * 0.26f, h * 0.2f)
        cubicTo(w * 0.4f, h * 0.15f, w * 0.48f, h * 0.24f, w * 0.5f, h * 0.32f)
        cubicTo(w * 0.52f, h * 0.24f, w * 0.6f, h * 0.15f, w * 0.74f, h * 0.2f)
        cubicTo(w * 1.0f, h * 0.3f, w * 0.9f, h * 0.6f, w * 0.5f, h * 0.86f)
        close()
    }
    // Dolgu
    drawPath(heart, color)
}

// Paneldeki avatarın genişliği
private val AVATAR_WIDTH = 72.dp

// Balondaki çizimin boyu
private val DOODLE_SIZE = 32.dp

// Balon renklerinin sayısı
private const val BUBBLE_COLOR_COUNT = 4

// Uçuşun süresi (milisaniye)
private const val FLIGHT_MILLIS = 450

// Uçarken balonun küçülme oranı
private const val FLIGHT_SHRINK = 0.8f

// "Gönderildi!" yazısının kapanmadan önce ekranda kalma süresi (milisaniye)
private const val SENT_HOLD_MILLIS = 1_200L

// Çizgi kalınlığının çizim genişliğine oranı
private const val LINE_RATIO = 0.08f

// Çizimlerin hafif dolgusunun saydamlığı
private const val FILL_ALPHA = 0.25f

// Yıldızın iç yarıçapının dış yarıçapa oranı
private const val STAR_INNER_RATIO = 0.45f
