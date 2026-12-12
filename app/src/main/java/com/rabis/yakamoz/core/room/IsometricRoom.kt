package com.rabis.yakamoz.core.room

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.avatar.ElementSpirit
import com.rabis.yakamoz.core.avatar.SPIRIT_HEIGHT_RATIO
import com.rabis.yakamoz.domain.model.Avatar
import com.rabis.yakamoz.domain.model.AvatarMood
import com.rabis.yakamoz.domain.model.CustomizationSection
import com.rabis.yakamoz.domain.model.DeskSetup
import com.rabis.yakamoz.domain.model.Element
import com.rabis.yakamoz.domain.model.RoomSetup
import kotlin.math.roundToInt
import com.rabis.yakamoz.domain.model.Title
import com.rabis.yakamoz.domain.model.RoomBoard

// Kullanıcının izometrik odası: iki duvar ve zemin, sağ duvarda pencere, kullanıcının masa istasyonu
// (masa, sandalye, masa eşyaları ve avatar) ve kullanıcının seçtiği oda eşyaları. Hepsi kodla çizilir, resim dosyası yoktur.
// Renkler seçili temadan gelir. Günün saatine göre gündüz pencereden ışık girer, akşam ve gece lamba (varsa) yanar.
//
// Katmanlar (arkadan öne):
// 1) Zemin, tahta çizgileri, halı, duvarlar ve pencereden düşen ışık (sabit)
// 2) Pencereden görünen yaşayan sahne
// 3) Pencere çerçevesi, oda eşyaları, ışık zinciri, masa istasyonu, gece karartması ve kendi ışığı olan parçalar (sabit)
// 4) Avatar (nefes alır, göz kırpar, dokununca tepki verir)
// 5) Lambanın sıcak ışığı (sadece lamba varsa, akşam ve gece)
//
// Pil: sabit katmanlar her karede yeniden çizilmez, sadece boyut, tema, ışık veya seçimler değişince kurulur.
// Hareketli tek parçalar pencere sahnesi ve avatardır, ikisi de ekranın paylaşılan saatini kullanır.
@Composable
fun IsometricRoom(
    // Kullanıcının elementi (avatarın şekli)
    element: Element,
    // Kullanıcının avatarı
    avatar: Avatar,
    // Masa eşyaları
    desk: DeskSetup,
    // Oda eşyaları ve duvar rengi
    room: RoomSetup,
    // Dışarıdan verilebilecek görünüm ayarları (boyut dışarıdan verilir)
    modifier: Modifier = Modifier,
    // Avatarın hali
    mood: AvatarMood = AvatarMood.IDLE,
    // Odaya (avatar dışında) dokununca yapılacak iş. Null ise dokunma odayı içeren karta geçer.
    onClick: (() -> Unit)? = null,
    // Uzun basınca "Odamı düzenle" ekranını açar; hangi bölümle açılacağını basılan yer belirler. Null ise uzun basma yok.
    onEdit: ((CustomizationSection) -> Unit)? = null,
    // Vitrindeki unvanlar: odada mantar pano varsa panoya iğnelenmiş çıkartmalar olarak görünür
    showcase: List<Title> = emptyList()
) {
    // Temadan türetilen oda renkleri, seçilen duvar rengiyle
    val basePalette = rememberRoomPalette()
    // Duvar rengi uygulanmış palet (tema veya duvar değişince bir kez)
    val palette = remember(basePalette, room.wall) { basePalette.withWall(room.wall) }
    // Günün saatine göre ışık
    val light = rememberRoomLight()
    // Lamba gerçekten yanıyor mu: masada lamba var ve akşam, gece ya da kullanıcı odakta çalışıyor
    val lampOn = (light.lampOn || mood == AvatarMood.FOCUSING) && deskHasLamp(desk)
    // Uzun basma titreşimi
    val haptic = LocalHapticFeedback.current
    // Ekran okuyucu için "Odamı düzenle" eyleminin adı
    val editLabel = stringResource(R.string.room_edit_action)
    // Dokunma ve uzun basma işlerinin en güncel hali (dokunma algılayıcısı yeniden kurulmasın diye)
    val currentOnClick = rememberUpdatedState(onClick)
    // Uzun basma işinin en güncel hali
    val currentOnEdit = rememberUpdatedState(onEdit)
    // Kullanılabilir alanı öğrenmek için kısıtları okuyan kutu
    BoxWithConstraints(
        // Alanın ayarları
        modifier = modifier
            // Ekran okuyucu: uzun basma gizli bir hareket olduğu için "Odamı düzenle" eylemi ayrıca sunulur
            .then(
                // Düzenleme açıksa
                if (onEdit != null) Modifier.semantics {
                    // Özel eylem: odanın bölümüyle aç
                    customActions = listOf(CustomAccessibilityAction(editLabel) { onEdit(CustomizationSection.ROOM); true })
                } else Modifier
            )
    ) {
        // Piksel ve dp çevirisi için ekran yoğunluğu
        val density = LocalDensity.current
        // Alanın genişliği (piksel)
        val widthPx = constraints.maxWidth.toFloat()
        // Alanın yüksekliği (piksel)
        val heightPx = constraints.maxHeight.toFloat()
        // Odayı alana sığdıran dönüşüm (boyut değişmedikçe aynı)
        val projection = remember(widthPx, heightPx) { IsoProjection.fit(widthPx, heightPx) }
        // Odanın dış çizgisi (karartma ve lamba ışığı dışarı taşmasın)
        val silhouette = remember(projection) { buildRoomSilhouette(projection) }
        // Masanın ekrandaki alanı (uzun basmada bölüm seçmek için)
        val deskArea = remember(projection) { deskBounds(projection, DeskAnchor.Personal) }
        // Katman 1: zemin, halı, duvarlar ve gündüz ışığı. Dokunma ve uzun basma da bu katmanda algılanır.
        Spacer(
            // Tüm alan
            modifier = Modifier
                // Tüm alanı kapla
                .fillMaxSize()
                // Dokunma ve uzun basma (ikisi de yoksa algılayıcı kurulmaz, dokunma karta geçer)
                .then(
                    // İş varsa
                    if (onClick != null || onEdit != null) Modifier.pointerInput(Unit) {
                        // Dokunma hareketlerini dinle
                        detectTapGestures(
                            // Dokununca odayı içeren kartın işini yap
                            onTap = { currentOnClick.value?.invoke() },
                            // Uzun basınca basılan yere göre bölümü seç ve düzenleyiciyi aç
                            onLongPress = { position ->
                                // Düzenleme işi yoksa bir şey yapma
                                val edit = currentOnEdit.value ?: return@detectTapGestures
                                // Uzun basma titreşimi
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                // Masaya basıldıysa masa, değilse oda bölümü
                                edit(if (deskArea.contains(position)) CustomizationSection.DESK else CustomizationSection.ROOM)
                            }
                        )
                    } else Modifier
                )
                // Şekiller sadece boyut, tema, ışık veya seçimler değişince kurulur
                .drawWithCache {
                    // Odanın kabuğu
                    val shell = buildRoomShell(projection, palette)
                    // Halı ve diğer oda eşyaları
                    val decor = buildRoomDecor(projection, palette, room)
                    // Tahta çizgilerinin kalınlığı
                    val plankStroke = Stroke(width = projection.unit * PLANK_STROKE_UNITS)
                    // Pencereden düşen ışık lekesi (gece yok)
                    val sunPatch = if (light == RoomLight.NIGHT) null else buildSunPatch(projection)
                    // Işığın rengi: gündüz beyazımsı, akşam turuncu lamba tonu
                    val sunColor = if (light == RoomLight.DAY) palette.daylight else palette.lampLight
                    // Işığın parlaklığı
                    val sunAlpha = if (light == RoomLight.DAY) DAYLIGHT_ALPHA else EVENING_LIGHT_ALPHA
                    // Işık pencereye yakın parlak, uzakta saydam
                    val sunBrush = Brush.linearGradient(
                        // Parlaktan saydama
                        colors = listOf(sunColor.copy(alpha = sunAlpha), sunColor.copy(alpha = 0f)),
                        // Pencere tarafı
                        start = projection.point(5.5f, 2.5f, 0f),
                        // Uzak taraf
                        end = projection.point(6.7f, 7.2f, 0f)
                    )
                    // Her çizimde
                    onDrawBehind {
                        // Zemin
                        shell.floor.forEach { drawPath(it.path, it.color) }
                        // Tahta çizgileri
                        drawPath(shell.planks, palette.floorLine, style = plankStroke)
                        // Halı
                        decor.rug.forEach { drawPath(it.path, it.color) }
                        // Duvarlar
                        shell.walls.forEach { drawPath(it.path, it.color) }
                        // Pencereden düşen ışık
                        sunPatch?.let { drawPath(it, sunBrush) }
                    }
                }
        )
        // Katman 2: pencereden görünen sahne
        RoomWindowScene(projection = projection)
        // Katman 3: pencere çerçevesi, oda eşyaları, masa istasyonu ve gece karartması
        Spacer(
            // Tüm alan
            modifier = Modifier
                // Tüm alanı kapla
                .fillMaxSize()
                // Şekiller sadece boyut, tema, ışık veya seçimler değişince kurulur
                .drawWithCache {
                    // Pencere çerçevesi
                    val frame = buildWindowFrame(projection, palette)
                    // Oda eşyaları
                    val decor = buildRoomDecor(projection, palette, room)
                    // Masa istasyonu (lamba yanıyorsa ampul ışık renginde)
                    val station = buildDeskStation(projection, palette, desk, DeskAnchor.Personal, lampOn)
                    // Panodaki çıkartmalar (pano yoksa boş)
                    val pinned = if (room.board == RoomBoard.CORK) buildPinnedStickers(projection, showcase) else emptyList()
                    // Işık zincirinin teli
                    val wireStroke = Stroke(width = projection.unit * WIRE_STROKE_UNITS)
                    // Karartma miktarı: gündüz yok, akşam az, gece belirgin
                    val dimAlpha = when (light) {
                        // Gündüz
                        RoomLight.DAY -> 0f
                        // Akşam
                        RoomLight.EVENING -> EVENING_DIM_ALPHA
                        // Gece
                        RoomLight.NIGHT -> NIGHT_DIM_ALPHA
                    }
                    // Her çizimde
                    onDrawBehind {
                        // Pencere çerçevesi
                        frame.forEach { drawPath(it.path, it.color) }
                        // Oda eşyaları
                        decor.items.forEach { drawPath(it.path, it.color) }
                        // Panoya iğnelenmiş çıkartmalar
                        drawPinnedStickers(pinned, palette.accent)
                        // Işık zincirinin teli
                        decor.wire?.let { drawPath(it, palette.ink, style = wireStroke) }
                        // Masa istasyonu
                        station.faces.forEach { drawPath(it.path, it.color) }
                        // Karartma (sadece odanın içinde)
                        if (dimAlpha > 0f) drawPath(silhouette, palette.shadow, alpha = dimAlpha)
                        // Kendi ışığı olan parçalar karanlıkta da parlak kalır
                        decor.lit.forEach { drawPath(it.path, it.color) }
                        // Mum alevi gibi masadaki ışıklar
                        station.lit.forEach { drawPath(it.path, it.color) }
                    }
                }
        )
        // Katman 4: avatar sandalyede
        // Oturağın ekrandaki yeri (avatarın tabanı buraya oturur)
        val seat = deskSeat(projection, DeskAnchor.Personal)
        // Avatar alanının genişliği (piksel)
        val avatarWidthPx = projection.unit * AVATAR_WIDTH_UNITS
        // Avatar alanının yüksekliği (piksel, üstte kalp için boşluk dahil)
        val avatarHeightPx = avatarWidthPx * SPIRIT_HEIGHT_RATIO
        // Avatar
        ElementSpirit(
            // Element
            element = element,
            // Seçenekler
            avatar = avatar,
            // Hali
            mood = mood,
            // Uzun basınca avatar bölümüyle düzenleyiciyi aç
            onLongClick = onEdit?.let { edit -> { edit(CustomizationSection.AVATAR) } },
            // Ekran okuyucu için uzun basma eyleminin adı
            onLongClickLabel = if (onEdit != null) editLabel else null,
            // Konumu ve boyutu
            modifier = Modifier
                // Tabanı oturağın ortasına gelecek şekilde yerleştir
                .offset { IntOffset((seat.x - avatarWidthPx / 2f).roundToInt(), (seat.y - avatarHeightPx).roundToInt()) }
                // Boyut
                .size(with(density) { avatarWidthPx.toDp() }, with(density) { avatarHeightPx.toDp() })
        )
        // Katman 5: lambanın sıcak ışığı (lamba varsa; akşam, gece ve odak sırasında)
        val lampPoint = deskLampLight(projection, desk, DeskAnchor.Personal)
        // Lamba yanıyorsa
        if (lampOn && lampPoint != null) {
            // Işık katmanı
            LampGlow(center = lampPoint, unit = projection.unit, light = light, clip = silhouette, palette = palette)
        }
    }
}

// Lambanın sıcak ışığı: lambadan yayılan, kenarlara doğru saydamlaşan daire. Odanın dışına taşmaz.
// Ortak odada her yanan lamba için ayrı çizilebilir.
@Composable
internal fun LampGlow(
    // Işığın merkezi (ekranda)
    center: Offset,
    // Dünyadaki bir birimin piksel karşılığı
    unit: Float,
    // Günün ışığı (gece daha güçlü)
    light: RoomLight,
    // Odanın dış çizgisi
    clip: Path,
    // Oda renkleri
    palette: RoomPalette
) {
    // Işık katmanı
    Spacer(
        // Tüm alan
        modifier = Modifier
            // Tüm alanı kapla
            .fillMaxSize()
            // Işık şekli sadece boyut veya ışık değişince kurulur
            .drawWithCache {
                // Işığın yayıldığı yarıçap
                val radius = unit * LAMP_GLOW_RADIUS
                // Işığın parlaklığı: gece en güçlü, gündüz (odakta yanan lamba) en hafif
                val glowAlpha = when (light) {
                    // Gece
                    RoomLight.NIGHT -> NIGHT_GLOW_ALPHA
                    // Akşam
                    RoomLight.EVENING -> EVENING_GLOW_ALPHA
                    // Gündüz
                    RoomLight.DAY -> DAY_GLOW_ALPHA
                }
                // Merkezde sıcak, kenarda saydam
                val glow = Brush.radialGradient(
                    // Renkler
                    colors = listOf(palette.lampLight.copy(alpha = glowAlpha), palette.lampLight.copy(alpha = 0f)),
                    // Merkez
                    center = center,
                    // Yarıçap
                    radius = radius
                )
                // Her çizimde
                onDrawBehind {
                    // Sadece odanın içinde
                    clipPath(clip) {
                        // Işık dairesi
                        drawCircle(glow, radius = radius, center = center)
                    }
                }
            }
    )
}

// Masada lamba var mı
private fun deskHasLamp(desk: DeskSetup): Boolean = !desk.lamp.isEmpty

// Tahta çizgilerinin kalınlığı (dünya birimi)
private const val PLANK_STROKE_UNITS = 0.05f

// Işık zinciri telinin kalınlığı (dünya birimi)
private const val WIRE_STROKE_UNITS = 0.035f
