package com.rabis.yakamoz.core.room

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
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
import kotlin.math.roundToInt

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
// Oda 3x3'lük bir ızgara gibi düşünülür: ortadaki hücrede ortak ışık, çevresindeki 8 hücrede en fazla 8 masa istasyonu.
// Her üyenin masasında kendi eşyaları ve avatarı durur; çalışan üyenin avatarı çalışma, çalışmayanınki dinlenme halindedir.
// Boş koltuklarda boş bir masa görünür. Ortak ışık o an çalışan kişi sayısıyla büyür.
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
    // Bir avatara dokununca çağrılır (üyenin kimliğiyle); null ise avatarlar sadece zıplar
    onSeatClick: ((String) -> Unit)? = null,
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
    // Animasyonlar açık mı (ortak ışığın büyümesi için)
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
    // Kutu: çizimler ve avatarlar üst üste
    BoxWithConstraints(modifier = modifier) {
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
        // Koltukların yerleri (koltuk sayısı kadar)
        val slots = remember(capacity) { seatSlots(capacity) }
        // Gece ve akşam karartması
        val dimAlpha = when (light) {
            // Gündüz yok
            RoomLight.DAY -> 0f
            // Akşam hafif
            RoomLight.EVENING -> EVENING_DIM_ALPHA
            // Gece daha koyu
            RoomLight.NIGHT -> NIGHT_DIM_ALPHA
        }
        // Zemin, duvarlar ve güneş lekesi
        Spacer(
            // Çizim katmanı
            modifier = Modifier
                // Tüm alan
                .fillMaxSize()
                // Şekiller boyut veya renk değişince bir kez kurulur
                .drawWithCache {
                    // Zemin ve duvarlar
                    val shell = buildRoomShell(projection, palette)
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
        // Arkadan öne çizilecek parçalar: koltuklar ve ortadaki ışık
        val layers = remember(slots) { (slots.indices.map { DepthItem.Seat(it) } + DepthItem.Glow).sortedBy { it.depth(slots) } }
        // Her parçayı sırayla çiz (önde duran masa arkadaki avatarın önüne geçsin)
        layers.forEach { layer ->
            // Parçanın türüne göre
            when (layer) {
                // Ortak ışık
                DepthItem.Glow -> SharedGlow(projection = projection, palette = palette, scale = glowScale, workingCount = workingCount)
                // Koltuk
                is DepthItem.Seat -> {
                    // Koltuğun yeri
                    val slot = slots[layer.index]
                    // Koltuktaki üye (yoksa boş koltuk)
                    val seat = seats.getOrNull(layer.index)
                    // Bu koltuğun küçültülmüş dönüşümü
                    val station = remember(projection, slot) { projection.scaledAt(slot.x, slot.y, STATION_SCALE) }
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
                    // Koltukta biri varsa avatarı
                    if (seat != null) {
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
                }
            }
        }
        // Yanan lambaların ışığı (en üstte, oda şekliyle kırpılır)
        slots.forEachIndexed { index, slot ->
            // Koltuktaki üye
            val seat = seats.getOrNull(index) ?: return@forEachIndexed
            // Lamba yanıyor mu
            val lampOn = (light.lampOn || seat.working) && !seat.desk.lamp.isEmpty
            // Yanmıyorsa geç
            if (!lampOn) return@forEachIndexed
            // Bu koltuğun dönüşümü
            val station = projection.scaledAt(slot.x, slot.y, STATION_SCALE)
            // Lambanın ışık noktası
            val lampPoint = deskLampLight(station, seat.desk, DeskAnchor.Personal) ?: return@forEachIndexed
            // Işık
            LampGlow(center = lampPoint, unit = station.unit, light = light, clip = silhouette, palette = palette)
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
    // Hücrenin merkezinin derinliği (arkadan öne sıralamak için)
    val depth: Float
)

// Çizim sırasındaki parça
private sealed interface DepthItem {
    // Bir koltuk
    data class Seat(val index: Int) : DepthItem

    // Ortadaki ışık
    data object Glow : DepthItem

    // Derinlik: küçük olan önce (arkada) çizilir
    fun depth(slots: List<SeatSlot>): Float = when (this) {
        // Koltuk hücresinin derinliği
        is Seat -> slots[index].depth
        // Işık odanın ortasında
        Glow -> ROOM_SIZE
    }
}

// Koltuk sayısı kadar yer: 3x3 ızgaranın ortası hariç hücreleri, önce yanlar sonra köşeler
private fun seatSlots(capacity: Int): List<SeatSlot> {
    // Bir hücrenin kenarı
    val cell = ROOM_SIZE / GRID_CELLS
    // Hücre sırası (sütun, satır)
    return SEAT_ORDER.take(capacity.coerceIn(1, SEAT_ORDER.size)).map { (column, row) ->
        // Hücrenin merkezi
        val centerX = (column + 0.5f) * cell
        // Hücrenin merkezi
        val centerY = (row + 0.5f) * cell
        // İstasyonun köşesi: merkezden istasyonun küçültülmüş yarı boyu kadar geri
        SeatSlot(
            // x
            x = centerX - STATION_CENTER_X * STATION_SCALE,
            // y
            y = centerY - STATION_CENTER_Y * STATION_SCALE,
            // Derinlik
            depth = centerX + centerY
        )
    }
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

// Izgaranın bir kenarındaki hücre sayısı
private const val GRID_CELLS = 3f

// Koltukların dolma sırası (sütun, satır): karşılıklı yanlar, sonra köşeler
private val SEAT_ORDER = listOf(0 to 1, 2 to 1, 1 to 0, 1 to 2, 0 to 0, 2 to 2, 2 to 0, 0 to 2)

// Masa istasyonunun küçültme oranı (8 masa odaya sığsın)
private const val STATION_SCALE = 0.34f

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
