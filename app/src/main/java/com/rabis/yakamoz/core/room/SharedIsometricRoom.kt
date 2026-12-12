package com.rabis.yakamoz.core.room

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.avatar.ElementSpirit
import com.rabis.yakamoz.core.avatar.SPIRIT_HEIGHT_RATIO
import com.rabis.yakamoz.core.util.rememberAnimationsEnabled
import com.rabis.yakamoz.domain.model.Avatar
import com.rabis.yakamoz.domain.model.AvatarMood
import com.rabis.yakamoz.domain.model.DeskBooks
import com.rabis.yakamoz.domain.model.DeskClock
import com.rabis.yakamoz.domain.model.DeskDeco
import com.rabis.yakamoz.domain.model.DeskLamp
import com.rabis.yakamoz.domain.model.DeskMug
import com.rabis.yakamoz.domain.model.DeskPlant
import com.rabis.yakamoz.domain.model.DeskSetup
import com.rabis.yakamoz.domain.model.Element
import com.rabis.yakamoz.domain.model.RoomWall
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// Ortak odadaki bir koltuğun sahibi: üyenin kendi masa eşyaları ve avatarı
data class SharedSeat(
    // Üyenin kimliği
    val uid: String,
    // Üyenin elementi (avatarın şekli)
    val element: Element,
    // Üyenin avatarı
    val avatar: Avatar,
    // Üyenin masa eşyaları (kişiyle birlikte her odaya gider)
    val desk: DeskSetup,
    // Şu an odak yapıyor mu
    val working: Boolean,
    // Ekran okuyucuda okunan adı (takma ad)
    val label: String
)

// Ortak odanın izometrik çizimi. Odanın duvarları konteynere aittir (duvar rengi odanın), oda eşyaları çizilmez.
// Masa istasyonları ortadaki ortak ışığın etrafında halka gibi dizilir (2 kişide ışığın iki yanında, 3'te üçgen,
// 4'te kare, daha fazlasında halka); koltuk az olunca masalar daha büyük çizilir, böylece oda her zaman dolu görünür.
// Her üyenin masasında kendi eşyaları ve avatarı durur; çalışan üyenin avatarı çalışma, çalışmayanınki dinlenme halindedir.
// Boş koltuklarda boş bir masa görünür. Ortak ışık o an çalışan kişi sayısıyla büyür. Sol duvarda ortak pano asılıdır.
// Büyük halde (onSeatClick verildiyse) oda bir kamerayla gezilir: iki parmakla 1x-3x yakınlaştırma, yakınken tek parmakla
// kaydırma, çift dokunuşla sıfırlama. Bir masaya veya avatara dokununca kamera yumuşakça o masaya yaklaşır; kart kapanınca
// (focusedSeat null olunca) geri döner. "Animasyonları kaldır" açıkken kamera geçişleri anında olur.
// Pil kuralları kişisel odayla aynıdır: şekiller drawWithCache içinde bir kez kurulur, avatarlar ortak sahne saatini kullanır.
@Composable
fun SharedIsometricRoom(
    // Odanın duvar rengi
    wall: RoomWall,
    // Koltuk sayısı (2-8)
    capacity: Int,
    // Koltuklardaki üyeler (sırayla koltuklara oturur, fazlası çizilmez)
    seats: List<SharedSeat>,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier,
    // Bir avatara veya masaya dokununca çağrılır (üyenin kimliğiyle); null ise avatarlar sadece zıplar ve kamera yoktur
    onSeatClick: ((String) -> Unit)? = null,
    // Kameranın odaklandığı üye (profil kartı açıkken); null olunca kamera önceki haline döner
    focusedSeat: String? = null,
    // Sol duvardaki panoya dokunma (null ise pano sadece süs)
    onBoardClick: (() -> Unit)? = null,
    // Küçük önizlemede odanın tamamına dokunma (verilirse avatarlar dokunuşu almaz, oda tek bir buton gibi davranır)
    onClick: (() -> Unit)? = null,
    // Önizlemenin basılma durumu (kartın basılma animasyonu için)
    interactionSource: MutableInteractionSource? = null
) {
    // Temanın oda renkleri
    val basePalette = rememberRoomPalette()
    // Odanın duvar rengi uygulanmış renkler
    val palette = remember(basePalette, wall) { basePalette.withWall(wall) }
    // Günün saatine göre oda ışığı
    val light = rememberRoomLight()
    // Animasyonlar açık mı (ortak ışığın büyümesi ve kamera için)
    val animated = rememberAnimationsEnabled()
    // Çalışan kişi sayısı
    val workingCount = seats.take(capacity).count { it.working }
    // Ortak ışığın büyüklüğü yumuşakça değişsin
    val glowScale by animateFloatAsState(
        // Hedef: çalışan sayısına göre
        targetValue = 1f + workingCount * GLOW_GROWTH_PER_PERSON,
        // Animasyonlar kapalıysa hemen
        animationSpec = tween(durationMillis = if (animated) GLOW_ANIMATION_MILLIS else 0),
        // Etiket
        label = "sharedGlow"
    )
    // Avatara dokunma işinin ekran okuyucu adı
    val openLabel = stringResource(R.string.shared_room_open_member)
    // Panonun ekran okuyucu adı
    val boardLabel = stringResource(R.string.board_open)
    // Kamera sadece büyük, gezilebilir halde
    val interactive = onSeatClick != null && onClick == null
    // Kamera (yakınlık ve kaydırma)
    val camera = remember { RoomCamera() }
    // Kamera animasyonları için
    val scope = rememberCoroutineScope()
    // Kutu: çizimler ve avatarlar üst üste
    BoxWithConstraints(
        // Dış kutu: kameranın taşan kısmı kesilir, boyut kameraya bildirilir, hareketler burada yakalanır
        modifier = modifier
            // Taşan kısmı kes
            .clipToBounds()
            // Boyutu kameraya bildir
            .onSizeChanged { camera.size = Size(it.width.toFloat(), it.height.toFloat()) }
            // Gezilebilir haldeyse hareketleri yakala
            .then(
                // Gezilebilir mi
                if (interactive) Modifier.roomCameraGestures(
                    // Kamera
                    camera = camera,
                    // Kullanıcı oynatınca süren animasyon durur
                    onUserMove = { camera.job?.cancel() },
                    // Çift dokunuş: başlangıca dön
                    onDoubleTap = {
                        // Önceki animasyonu durdur
                        camera.job?.cancel()
                        // Odaklanma hafızasını sil
                        camera.saved = null
                        // Başlangıca dön
                        camera.job = scope.launch { camera.moveTo(MIN_ZOOM, Offset.Zero, animated) }
                    }
                ) else Modifier
            )
    ) {
        // Piksel ve dp çevirisi
        val density = LocalDensity.current
        // Genişlik (piksel)
        val widthPx = constraints.maxWidth.toFloat()
        // Yükseklik (piksel)
        val heightPx = constraints.maxHeight.toFloat()
        // Odayı kutuya sığdıran dönüşüm
        val projection = remember(widthPx, heightPx) { IsoProjection.fit(widthPx, heightPx) }
        // Gece karartmasının şekli
        val silhouette = remember(projection) { buildRoomSilhouette(projection) }
        // Koltukların yerleri ve masa büyüklüğü (koltuk sayısına göre)
        val layout = remember(capacity) { seatLayout(capacity) }
        // Koltukların yerleri
        val slots = layout.slots
        // Her koltuğun küçültülmüş dönüşümü
        val stations = remember(projection, layout) { slots.map { slot -> projection.scaledAt(slot.x, slot.y, layout.scale) } }
        // Gece ve akşam karartması
        val dimAlpha = when (light) {
            // Gündüz yok
            RoomLight.DAY -> 0f
            // Akşam hafif
            RoomLight.EVENING -> EVENING_DIM_ALPHA
            // Gece daha koyu
            RoomLight.NIGHT -> NIGHT_DIM_ALPHA
        }
        // Odaklanılacak koltuğun sırası (yoksa -1)
        val focusIndex = focusedSeat?.let { uid -> seats.take(stations.size).indexOfFirst { it.uid == uid } } ?: -1
        // Kamera bir üyeye odaklanır veya geri döner
        LaunchedEffect(focusIndex, stations, interactive) {
            // Gezilebilir değilse kamera yok
            if (!interactive) return@LaunchedEffect
            // Önceki animasyonu durdur
            camera.job?.cancel()
            // Odaklan veya geri dön
            camera.job = scope.launch {
                // Odaklanılacak bir koltuk varsa
                if (focusIndex >= 0) {
                    // Odaklanmadan önceki kamerayı hatırla (kart kapanınca dönülsün)
                    if (camera.saved == null) camera.saved = camera.zoom to camera.pan
                    // Koltuğun dönüşümü
                    val station = stations[focusIndex]
                    // Avatarın ortası (oturma noktasının biraz üstü)
                    val point = deskSeat(station, DeskAnchor.Personal) - Offset(0f, station.unit * AVATAR_WIDTH_UNITS * SPIRIT_HEIGHT_RATIO / 2f)
                    // Masaya yaklaş
                    camera.moveTo(FOCUS_ZOOM, camera.panFor(point, FOCUS_ZOOM), animated)
                } else {
                    // Hatırlanan kamera
                    val saved = camera.saved ?: return@launch
                    // Hafızayı sil
                    camera.saved = null
                    // Geri dön
                    camera.moveTo(saved.first, saved.second, animated)
                }
            }
        }
        // İç kutu: kameranın yakınlığı ve kaydırması burada uygulanır (dokunuşlar da aynı dönüşümle eşleşir)
        Box(
            // Tüm alan, kamera dönüşümü
            modifier = Modifier
                // Tüm alan
                .fillMaxSize()
                // Yakınlık ve kaydırma (değişince sadece bu katman yeniden çizilir)
                .graphicsLayer {
                    // Yakınlık
                    scaleX = camera.zoom
                    // Yakınlık
                    scaleY = camera.zoom
                    // Kaydırma
                    translationX = camera.pan.x
                    // Kaydırma
                    translationY = camera.pan.y
                }
        ) {
            // Zemin, duvarlar, pano ve güneş lekesi
            Spacer(
                // Çizim katmanı
                modifier = Modifier
                    // Tüm alan
                    .fillMaxSize()
                    // Şekiller boyut veya renk değişince bir kez kurulur
                    .drawWithCache {
                        // Zemin ve duvarlar
                        val shell = buildRoomShell(projection, palette)
                        // Sol duvardaki ortak pano
                        val board = buildWallBoard(projection, palette)
                        // Tahta çizgisinin kalınlığı
                        val plankStroke = Stroke(width = projection.unit * SHARED_PLANK_STROKE_UNITS)
                        // Gece güneş lekesi yok
                        val sunPatch = if (light == RoomLight.NIGHT) null else buildSunPatch(projection)
                        // Gündüz gün ışığı, akşam turuncu ışık
                        val sunColor = if (light == RoomLight.DAY) palette.daylight else palette.lampLight
                        // Işığın saydamlığı
                        val sunAlpha = if (light == RoomLight.DAY) DAYLIGHT_ALPHA else EVENING_LIGHT_ALPHA
                        // Pencereden zemine düşen ışığın geçişi
                        val sunBrush = Brush.linearGradient(
                            // Renkler
                            colors = listOf(sunColor.copy(alpha = sunAlpha), sunColor.copy(alpha = 0f)),
                            // Başlangıç
                            start = projection.point(5.5f, 2.5f, 0f),
                            // Bitiş
                            end = projection.point(6.7f, 7.2f, 0f)
                        )
                        // Çiz
                        onDrawBehind {
                            // Zemin
                            shell.floor.forEach { drawPath(it.path, it.color) }
                            // Tahta çizgileri
                            drawPath(shell.planks, palette.floorLine, style = plankStroke)
                            // Duvarlar
                            shell.walls.forEach { drawPath(it.path, it.color) }
                            // Pano
                            board.forEach { drawPath(it.path, it.color) }
                            // Güneş lekesi
                            sunPatch?.let { drawPath(it, sunBrush) }
                        }
                    }
            )
            // Pencereden görünen yaşayan sahne
            RoomWindowScene(projection = projection)
            // Pencere çerçevesi ve odanın karartması (masalar kendi karartmalarını ayrıca çizer)
            Spacer(
                // Çizim katmanı
                modifier = Modifier
                    // Tüm alan
                    .fillMaxSize()
                    // Şekiller bir kez kurulur
                    .drawWithCache {
                        // Pencere çerçevesi
                        val frame = buildWindowFrame(projection, palette)
                        // Çiz
                        onDrawBehind {
                            // Çerçeve
                            frame.forEach { drawPath(it.path, it.color) }
                            // Akşam ve gece karartması
                            if (dimAlpha > 0f) drawPath(silhouette, palette.shadow, alpha = dimAlpha)
                        }
                    }
            )
            // Panoya dokunma alanı (büyük halde)
            if (onBoardClick != null && onClick == null) {
                // Panonun ekrandaki dikdörtgeni
                val bounds = remember(projection) { wallBoardBounds(projection) }
                // Görünmez buton
                Spacer(
                    // Yer, boyut ve dokunma
                    modifier = Modifier
                        // Panonun sol üst köşesi
                        .offset { IntOffset(bounds.left.roundToInt(), bounds.top.roundToInt()) }
                        // Panonun boyutu
                        .size(with(density) { bounds.width.toDp() }, with(density) { bounds.height.toDp() })
                        // Dokununca pano açılır (ekran okuyucu bunu "Ortak panoyu aç" butonu olarak okur)
                        .clickable(onClickLabel = boardLabel, role = Role.Button, onClick = onBoardClick)
                        // Ekran okuyucu adı
                        .semantics { contentDescription = boardLabel }
                )
            }
            // Arkadan öne çizilecek parçalar: koltuklar ve ortadaki ışık
            val layers = remember(slots) { (slots.indices.map { DepthItem.Seat(it) } + DepthItem.Glow).sortedBy { it.depth(slots) } }
            // Her parçayı sırayla çiz (önde duran masa arkadaki avatarın önüne geçsin)
            layers.forEach { layer ->
                // Parçanın türüne göre
                when (layer) {
                    // Ortak ışık
                    DepthItem.Glow -> SharedGlow(projection = projection, palette = palette, scale = glowScale, workingCount = workingCount)
                    // Koltuk
                    is DepthItem.Seat -> SeatStation(
                        // Koltuğun dönüşümü
                        station = stations[layer.index],
                        // Koltuktaki üye (yoksa boş masa)
                        seat = seats.getOrNull(layer.index),
                        // Renkler
                        palette = palette,
                        // Işık
                        light = light,
                        // Karartma
                        dimAlpha = dimAlpha,
                        // Dokunma (küçük önizlemede yok)
                        onSeatClick = if (onClick == null) onSeatClick else null,
                        // Ekran okuyucu eki
                        openLabel = openLabel
                    )
                }
            }
            // Yanan lambaların ışığı (en üstte, oda şekliyle kırpılır)
            stations.forEachIndexed { index, station ->
                // Koltuktaki üye
                val seat = seats.getOrNull(index) ?: return@forEachIndexed
                // Lamba yanıyor mu
                val lampOn = (light.lampOn || seat.working) && !seat.desk.lamp.isEmpty
                // Yanmıyorsa geç
                if (!lampOn) return@forEachIndexed
                // Lambanın ışık noktası
                val lampPoint = deskLampLight(station, seat.desk, DeskAnchor.Personal) ?: return@forEachIndexed
                // Işık
                LampGlow(center = lampPoint, unit = station.unit, light = light, clip = silhouette, palette = palette)
            }
        }
        // Küçük önizlemede odanın tamamı tek bir dokunma alanıdır
        if (onClick != null) {
            // Görünmez dokunma katmanı
            Spacer(
                // Tüm alan
                modifier = Modifier
                    // Tüm alan
                    .fillMaxSize()
                    // Dokununca kartın işi
                    .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            )
        }
    }
}

// Tek bir koltuk: masa, sandalye, masaya dokunma alanı ve (varsa) üyenin avatarı
@Composable
private fun SeatStation(
    // Koltuğun küçültülmüş dönüşümü
    station: IsoProjection,
    // Koltuktaki üye (null ise boş masa)
    seat: SharedSeat?,
    // Oda renkleri
    palette: RoomPalette,
    // Günün ışığı
    light: RoomLight,
    // Akşam ve gece karartması
    dimAlpha: Float,
    // Dokunma (null ise dokunulmaz)
    onSeatClick: ((String) -> Unit)?,
    // "profil kartını aç" eki
    openLabel: String
) {
    // Piksel ve dp çevirisi
    val density = LocalDensity.current
    // Masa eşyaları (boş koltukta boş masa)
    val desk = seat?.desk ?: EmptyDesk
    // Lamba yanıyor mu (akşam, gece veya çalışırken)
    val lampOn = (light.lampOn || seat?.working == true) && !desk.lamp.isEmpty
    // Masa ve sandalye
    Spacer(
        // Çizim katmanı
        modifier = Modifier
            // Tüm alan
            .fillMaxSize()
            // Şekiller bir kez kurulur
            .drawWithCache {
                // Masa istasyonu
                val layerFaces = buildDeskStation(station, palette, desk, DeskAnchor.Personal, lampOn)
                // Çiz
                onDrawBehind {
                    // Her yüzey: önce rengi, sonra (akşam ve gece) üstüne karartması
                    layerFaces.faces.forEach { face ->
                        // Yüzey
                        drawPath(face.path, face.color)
                        // Karartma
                        if (dimAlpha > 0f) drawPath(face.path, palette.shadow, alpha = dimAlpha)
                    }
                    // Kendi ışığı olan parçalar karartılmaz
                    layerFaces.lit.forEach { drawPath(it.path, it.color) }
                }
            }
    )
    // Koltukta kimse yoksa bitti
    if (seat == null) return
    // Masaya dokunma alanı (avatarın altında kalır)
    if (onSeatClick != null) {
        // Masanın ekrandaki dikdörtgeni
        val bounds = remember(station) { deskBounds(station, DeskAnchor.Personal) }
        // Basılma kaynağı (dalga efekti yok)
        val interaction = remember { MutableInteractionSource() }
        // Görünmez dokunma alanı (ekran okuyucu avatarı okur, masa ayrıca okunmaz)
        Spacer(
            // Yer, boyut ve dokunma
            modifier = Modifier
                // Masanın sol üst köşesi
                .offset { IntOffset(bounds.left.roundToInt(), bounds.top.roundToInt()) }
                // Masanın boyutu
                .size(with(density) { bounds.width.toDp() }, with(density) { bounds.height.toDp() })
                // Dokununca üyenin kartı
                .clickable(interactionSource = interaction, indication = null) { onSeatClick(seat.uid) }
                // Ekran okuyucuda tekrar okunmasın
                .clearAndSetSemantics { }
        )
    }
    // Oturma noktası
    val seatPoint = deskSeat(station, DeskAnchor.Personal)
    // Avatarın genişliği
    val avatarWidthPx = station.unit * AVATAR_WIDTH_UNITS
    // Avatarın yüksekliği
    val avatarHeightPx = avatarWidthPx * SPIRIT_HEIGHT_RATIO
    // Avatar
    ElementSpirit(
        // Element
        element = seat.element,
        // Avatar
        avatar = seat.avatar,
        // Çalışıyorsa çalışma, değilse dinlenme hali
        mood = if (seat.working) AvatarMood.FOCUSING else AvatarMood.RESTING,
        // Dokununca profil kartı
        onClick = onSeatClick?.let { open -> { open(seat.uid) } },
        // Ekran okuyucu: "Ece: profil kartını aç"
        onClickLabel = if (onSeatClick != null) "${seat.label}: $openLabel" else null,
        // Yer ve boyut
        modifier = Modifier
            // Ayakları sandalyenin üstünde
            .offset { IntOffset((seatPoint.x - avatarWidthPx / 2f).roundToInt(), (seatPoint.y - avatarHeightPx).roundToInt()) }
            // Boyut
            .size(with(density) { avatarWidthPx.toDp() }, with(density) { avatarHeightPx.toDp() })
    )
}

// Odanın kamerası: yakınlık (1x-3x) ve kaydırma. Değerler Compose durumudur, değişince sadece çizim katmanı güncellenir.
@Stable
private class RoomCamera {
    // Yakınlık
    var zoom by mutableFloatStateOf(MIN_ZOOM)

    // Kaydırma (piksel)
    var pan by mutableStateOf(Offset.Zero)

    // Odanın ekrandaki boyutu
    var size: Size = Size.Zero

    // Süren kamera animasyonu (kullanıcı dokununca durdurulur)
    var job: Job? = null

    // Bir üyeye odaklanmadan önceki kamera (kart kapanınca dönülür)
    var saved: Pair<Float, Offset>? = null

    // Kaydırmayı sınırlar: oda ekranın dışına kaçmasın
    fun clampPan(value: Offset, atZoom: Float): Offset {
        // Yatay sınır
        val maxX = (atZoom - 1f) * size.width / 2f
        // Dikey sınır
        val maxY = (atZoom - 1f) * size.height / 2f
        // Sınırla
        return Offset(value.x.coerceIn(-maxX, maxX), value.y.coerceIn(-maxY, maxY))
    }

    // İki parmak hareketi: parmakların ortası yerinde kalacak şekilde yakınlaş ve kaydır
    fun transformBy(zoomChange: Float, panChange: Offset, centroid: Offset) {
        // Ekranın ortası
        val center = Offset(size.width / 2f, size.height / 2f)
        // Yeni yakınlık (sınırlar içinde)
        val newZoom = (zoom * zoomChange).coerceIn(MIN_ZOOM, MAX_ZOOM)
        // Gerçek değişim oranı
        val ratio = newZoom / zoom
        // Parmak ortasının merkeze uzaklığı
        val relative = centroid - center
        // Parmak ortası yerinde kalsın
        val newPan = relative - (relative - pan) * ratio + panChange
        // Yakınlık
        zoom = newZoom
        // Sınırlı kaydırma
        pan = clampPan(newPan, newZoom)
    }

    // Tek parmakla kaydırma
    fun panBy(delta: Offset) {
        // Sınırlı kaydırma
        pan = clampPan(pan + delta, zoom)
    }

    // Odadaki bir noktayı (yakınlaşmamış haldeki yerini) ekranın ortasına getiren kaydırma
    fun panFor(point: Offset, atZoom: Float): Offset {
        // Ekranın ortası
        val center = Offset(size.width / 2f, size.height / 2f)
        // Nokta ortaya gelsin
        return clampPan(-(point - center) * atZoom, atZoom)
    }

    // Kamerayı hedefe götürür (animasyonlar kapalıysa anında)
    suspend fun moveTo(targetZoom: Float, targetPan: Offset, animated: Boolean) {
        // Anında
        if (!animated) {
            // Yakınlık
            zoom = targetZoom
            // Kaydırma
            pan = targetPan
            // Bitti
            return
        }
        // Başlangıç yakınlığı
        val startZoom = zoom
        // Başlangıç kaydırması
        val startPan = pan
        // 0'dan 1'e yumuşak geçiş
        animate(0f, 1f, animationSpec = tween(CAMERA_MILLIS, easing = FastOutSlowInEasing)) { fraction, _ ->
            // Ara yakınlık
            zoom = startZoom + (targetZoom - startZoom) * fraction
            // Ara kaydırma
            pan = lerp(startPan, targetPan, fraction)
        }
    }
}

// Kameranın dokunma hareketleri: iki parmakla yakınlaştırma, yakınken tek parmakla kaydırma, çift dokunuşla sıfırlama.
// Tek dokunuşlar tüketilmez (avatarlar, masalar ve pano dokunuşu alır); yakın değilken tek parmak sürükleme sayfayı kaydırır.
private fun Modifier.roomCameraGestures(camera: RoomCamera, onUserMove: () -> Unit, onDoubleTap: () -> Unit): Modifier = pointerInput(camera) {
    // Son dokunuşun anı (çift dokunuş için)
    var lastTapAt = 0L
    // Son dokunuşun yeri
    var lastTapPosition = Offset.Zero
    // Her dokunma hareketi
    awaitEachGesture {
        // İlk parmak (avatar dokunuşu almış olsa da)
        val down = awaitFirstDown(requireUnconsumed = false)
        // Toplam hareket
        var moved = Offset.Zero
        // Kaydırma başladı mı
        var dragging = false
        // İki parmak kullanıldı mı
        var multiTouch = false
        // Parmaklar kalkana kadar
        do {
            // Sıradaki olay
            val event = awaitPointerEvent()
            // Basılı parmak sayısı
            val pressed = event.changes.count { it.pressed }
            // İki parmak: yakınlaştır ve kaydır
            if (pressed >= 2) {
                // İlk kez ise süren animasyonu durdur
                if (!multiTouch) onUserMove()
                // İki parmak
                multiTouch = true
                // Yakınlaştırma ve kaydırma
                camera.transformBy(event.calculateZoom(), event.calculatePan(), event.calculateCentroid(useCurrent = true))
                // Sayfa kaydırması almasın
                event.changes.forEach { it.consume() }
            } else if (pressed == 1 && !multiTouch) {
                // Tek parmak
                val change = event.changes.first { it.pressed }
                // Bu adımdaki hareket
                val delta = change.positionChange()
                // Toplam hareket
                moved += delta
                // Yakınken eşik aşılınca kaydırma başlar
                if (!dragging && camera.zoom > MIN_ZOOM && moved.getDistance() > viewConfiguration.touchSlop) {
                    // Kaydırma
                    dragging = true
                    // Süren animasyonu durdur
                    onUserMove()
                }
                // Kaydırıyorsa
                if (dragging) {
                    // Kamerayı kaydır
                    camera.panBy(delta)
                    // Sayfa kaydırması almasın
                    change.consume()
                }
            }
        } while (event.changes.any { it.pressed })
        // Hareketsiz tek dokunuş mu
        val isTap = !multiTouch && !dragging && moved.getDistance() <= viewConfiguration.touchSlop
        // Değilse çift dokunuş hafızasını sil
        if (!isTap) {
            // Sıfırla
            lastTapAt = 0L
            // Sonraki hareket
            return@awaitEachGesture
        }
        // Dokunuşun anı
        val now = down.uptimeMillis
        // Öncekiyle yakın zamanda ve yakın yerde mi
        val isDouble = now - lastTapAt <= viewConfiguration.doubleTapTimeoutMillis &&
            // Yakın yer
            (down.position - lastTapPosition).getDistance() <= viewConfiguration.touchSlop * DOUBLE_TAP_DISTANCE_FACTOR
        // Çift dokunuşsa
        if (isDouble) {
            // Sıfırla
            onDoubleTap()
            // Hafızayı sil
            lastTapAt = 0L
        } else {
            // İlk dokunuşu hatırla
            lastTapAt = now
            // Yeri
            lastTapPosition = down.position
        }
    }
}

// Sol duvardaki ortak pano: ahşap çerçeve, mantar yüzey ve üç küçük not kağıdı
private fun buildWallBoard(p: IsoProjection, c: RoomPalette): List<RoomFace> = buildList {
    // Çerçeve (duvardan çok az önde)
    add(RoomFace(leftWallRect(p, WALL_BOARD_X, WALL_BOARD_Y0, WALL_BOARD_Y1, WALL_BOARD_Z0, WALL_BOARD_Z1), c.wood))
    // Mantar yüzey
    add(
        // Çerçevenin içinde
        RoomFace(
            // Kenar payı kadar içeride
            leftWallRect(p, WALL_BOARD_X, WALL_BOARD_Y0 + WALL_BOARD_FRAME, WALL_BOARD_Y1 - WALL_BOARD_FRAME, WALL_BOARD_Z0 + WALL_BOARD_FRAME, WALL_BOARD_Z1 - WALL_BOARD_FRAME),
            // Mantar rengi: açık ahşap tonu
            c.woodTop
        )
    )
    // Not kağıtları (y, z başlangıçları)
    WALL_NOTES.forEach { (y, z) ->
        // Kağıt
        add(RoomFace(leftWallRect(p, WALL_BOARD_X, y, y + WALL_NOTE_SIZE, z, z + WALL_NOTE_SIZE), c.paper))
    }
}

// Panonun ekrandaki dikdörtgeni (dokunma alanı)
private fun wallBoardBounds(p: IsoProjection): Rect {
    // Dört köşe
    val corners = listOf(
        // Sol üst
        p.point(WALL_BOARD_X, WALL_BOARD_Y0, WALL_BOARD_Z1),
        // Sağ üst
        p.point(WALL_BOARD_X, WALL_BOARD_Y1, WALL_BOARD_Z1),
        // Sağ alt
        p.point(WALL_BOARD_X, WALL_BOARD_Y1, WALL_BOARD_Z0),
        // Sol alt
        p.point(WALL_BOARD_X, WALL_BOARD_Y0, WALL_BOARD_Z0)
    )
    // Köşeleri çevreleyen dikdörtgen
    return Rect(corners.minOf { it.x }, corners.minOf { it.y }, corners.maxOf { it.x }, corners.maxOf { it.y })
}

// Ortadaki ortak ışık: çalışan kimse yoksa küçük ve sönük, çalışan arttıkça büyür ve parlar
@Composable
private fun SharedGlow(
    // Odanın dönüşümü
    projection: IsoProjection,
    // Oda renkleri
    palette: RoomPalette,
    // Büyüklük çarpanı (çalışan sayısıyla büyür)
    scale: Float,
    // Çalışan kişi sayısı
    workingCount: Int
) {
    // Çizim katmanı
    Spacer(
        // Ayarlar
        modifier = Modifier
            // Tüm alan
            .fillMaxSize()
            // Şekiller boyut veya parlaklık değişince kurulur
            .drawWithCache {
                // Işık küresinin merkezi (odanın ortasında, yerden biraz yukarıda)
                val center: Offset = projection.point(ROOM_SIZE / 2f, ROOM_SIZE / 2f, GLOW_HEIGHT)
                // Zemindeki ışık halkasının merkezi
                val floorCenter: Offset = projection.point(ROOM_SIZE / 2f, ROOM_SIZE / 2f, 0f)
                // Kürenin yarıçapı
                val orbRadius = projection.unit * GLOW_ORB_RADIUS * scale
                // Hale yarıçapı
                val haloRadius = projection.unit * GLOW_HALO_RADIUS * scale
                // Parlaklık: kimse çalışmıyorsa sönük
                val alpha = if (workingCount == 0) GLOW_IDLE_ALPHA else GLOW_ACTIVE_ALPHA
                // Hale fırçası
                val halo = Brush.radialGradient(
                    // Renkler
                    colors = listOf(palette.lampLight.copy(alpha = alpha), palette.lampLight.copy(alpha = 0f)),
                    // Merkez
                    center = center,
                    // Yarıçap
                    radius = haloRadius
                )
                // Zemindeki yumuşak ışık
                val floorGlow = Brush.radialGradient(
                    // Renkler
                    colors = listOf(palette.lampLight.copy(alpha = alpha * FLOOR_GLOW_FACTOR), palette.lampLight.copy(alpha = 0f)),
                    // Merkez
                    center = floorCenter,
                    // Yarıçap
                    radius = haloRadius
                )
                // Zemindeki ışığın şekli (izometrik elips)
                val floorShape = horizontalCircle(projection, ROOM_SIZE / 2f, ROOM_SIZE / 2f, 0f, GLOW_HALO_RADIUS * scale)
                // Çiz
                onDrawBehind {
                    // Zemine düşen ışık
                    clipPath(floorShape) { drawCircle(floorGlow, radius = haloRadius, center = floorCenter) }
                    // Hale
                    drawCircle(halo, radius = haloRadius, center = center)
                    // Küre
                    drawCircle(palette.lampLight, radius = orbRadius, center = center, alpha = if (workingCount == 0) GLOW_IDLE_ORB_ALPHA else 1f)
                }
            }
    )
}

// Koltuğun odadaki yeri: istasyonun sol arka köşesinin oda koordinatı
private data class SeatSlot(
    // x
    val x: Float,
    // y
    val y: Float,
    // İstasyonun ortasının derinliği (arkadan öne sıralamak için)
    val depth: Float
)

// Koltukların yerleri ve masaların büyüklüğü
private data class SeatLayout(
    // Yerler
    val slots: List<SeatSlot>,
    // Masa istasyonunun küçültme oranı
    val scale: Float
)

// Çizim sırasındaki parça
private sealed interface DepthItem {
    // Bir koltuk
    data class Seat(val index: Int) : DepthItem

    // Ortadaki ışık
    data object Glow : DepthItem

    // Derinlik: küçük olan önce (arkada) çizilir
    fun depth(slots: List<SeatSlot>): Float = when (this) {
        // Koltuğun derinliği
        is Seat -> slots[index].depth
        // Işık odanın ortasında
        Glow -> ROOM_SIZE
    }
}

// Koltuk sayısı kadar yer: ortadaki ışığın etrafında eşit aralıklı bir halka. İlk koltuk ekranda ışığın sağında durur,
// böylece 2 kişide masalar ışığın iki yanında, 3'te üçgen, 4'te kare olur. Koltuk azaldıkça masalar büyür.
private fun seatLayout(capacity: Int): SeatLayout {
    // Koltuk sayısı (1-8)
    val count = capacity.coerceIn(1, RING_SCALES.size)
    // Masa büyüklüğü
    val scale = RING_SCALES[count - 1]
    // Halkanın yarıçapı
    val radius = RING_RADII[count - 1]
    // Odanın ortası
    val center = ROOM_SIZE / 2f
    // Her koltuk
    val slots = (0 until count).map { index ->
        // Açı (ekranda ışığın sağından başlar)
        val angle = RING_START_ANGLE + index * 2.0 * PI / count
        // İstasyonun ortası
        val centerX = center + radius * cos(angle).toFloat()
        // İstasyonun ortası
        val centerY = center + radius * sin(angle).toFloat()
        // İstasyonun köşesi: ortadan küçültülmüş yarı boyu kadar geri
        SeatSlot(x = centerX - STATION_CENTER_X * scale, y = centerY - STATION_CENTER_Y * scale, depth = centerX + centerY)
    }
    // Sonuç
    return SeatLayout(slots, scale)
}

// Boş koltuktaki masa: hiçbir eşya yok
private val EmptyDesk = DeskSetup(
    // Lamba yok
    lamp = DeskLamp.NONE,
    // Bitki yok
    plant = DeskPlant.NONE,
    // Kitap yok
    books = DeskBooks.NONE,
    // Kupa yok
    mug = DeskMug.NONE,
    // Saat yok
    clock = DeskClock.NONE,
    // Süs yok
    deco = DeskDeco.NONE
)

// Koltuk sayısına göre masa büyüklüğü (1-8 koltuk): az koltukta büyük, 8 koltukta hepsi sığacak kadar
private val RING_SCALES = floatArrayOf(0.6f, 0.55f, 0.5f, 0.46f, 0.42f, 0.39f, 0.36f, 0.34f)

// Koltuk sayısına göre halkanın yarıçapı (oda birimi)
private val RING_RADII = floatArrayOf(0f, 2.6f, 2.8f, 2.9f, 3.0f, 3.1f, 3.2f, 3.3f)

// İlk koltuğun açısı: ekranda ışığın sağı (oda koordinatında x artı, y eksi yönü)
private const val RING_START_ANGLE = -PI / 4.0

// Kameranın en yakın hali
private const val MAX_ZOOM = 3f

// Kameranın en uzak hali (odanın tamamı)
private const val MIN_ZOOM = 1f

// Bir masaya odaklanınca yakınlık
private const val FOCUS_ZOOM = 2.2f

// Kamera geçişinin süresi
private const val CAMERA_MILLIS = 450

// Çift dokunuşta iki dokunuş arası en fazla uzaklık (dokunma eşiğinin katı)
private const val DOUBLE_TAP_DISTANCE_FACTOR = 4f

// Pano sol duvarın biraz önünde
private const val WALL_BOARD_X = 0.03f

// Panonun duvardaki başlangıcı (y)
private const val WALL_BOARD_Y0 = 3.2f

// Panonun duvardaki bitişi (y)
private const val WALL_BOARD_Y1 = 6.8f

// Panonun alt kenarı
private const val WALL_BOARD_Z0 = 3.2f

// Panonun üst kenarı
private const val WALL_BOARD_Z1 = 5.8f

// Çerçeve kalınlığı
private const val WALL_BOARD_FRAME = 0.15f

// Not kağıdının kenarı
private const val WALL_NOTE_SIZE = 0.8f

// Not kağıtlarının yerleri (y, z)
private val WALL_NOTES = listOf(3.6f to 4.6f, 4.8f to 4.3f, 5.7f to 4.7f)

// İstasyonun kendi koordinatındaki ortası (masa ve sandalye birlikte)
private const val STATION_CENTER_X = 5.6f

// İstasyonun kendi koordinatındaki ortası
private const val STATION_CENTER_Y = 2.7f

// Tahta çizgisi kalınlığı (oda birimi)
private const val SHARED_PLANK_STROKE_UNITS = 0.05f

// Ortak ışığın yerden yüksekliği (oda birimi)
private const val GLOW_HEIGHT = 1.6f

// Kürenin yarıçapı (oda birimi)
private const val GLOW_ORB_RADIUS = 0.32f

// Halenin yarıçapı (oda birimi)
private const val GLOW_HALO_RADIUS = 1.1f

// Her çalışan kişi için büyüme
private const val GLOW_GROWTH_PER_PERSON = 0.35f

// Büyüme animasyonunun süresi
private const val GLOW_ANIMATION_MILLIS = 900

// Kimse çalışmazken halenin saydamlığı
private const val GLOW_IDLE_ALPHA = 0.25f

// Biri çalışırken halenin saydamlığı
private const val GLOW_ACTIVE_ALPHA = 0.6f

// Kimse çalışmazken kürenin saydamlığı
private const val GLOW_IDLE_ORB_ALPHA = 0.45f

// Zemindeki ışığın haleye göre parlaklığı
private const val FLOOR_GLOW_FACTOR = 0.6f
