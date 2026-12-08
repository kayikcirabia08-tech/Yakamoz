package com.rabis.yakamoz.core.room

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import com.rabis.yakamoz.core.avatar.addLeaf
import com.rabis.yakamoz.domain.model.DeskBooks
import com.rabis.yakamoz.domain.model.DeskClock
import com.rabis.yakamoz.domain.model.DeskDeco
import com.rabis.yakamoz.domain.model.DeskLamp
import com.rabis.yakamoz.domain.model.DeskMug
import com.rabis.yakamoz.domain.model.DeskPlant
import com.rabis.yakamoz.domain.model.DeskSetup

// Masa istasyonu: masa, sandalye ve masanın üstündeki eşyalar. Avatar sandalyeye oturur.
// Masa kişiyle birlikte her odaya gider: kişisel odada bir tane, ileride ortak odada her koltukta bir tane çizilir.
// Bütün koordinatlar istasyonun köşesine (DeskAnchor) göredir; ortak odada her masa kendi köşesine yerleşir.

// Masa istasyonunun odadaki yeri (dünya birimi). Kişisel odada (0, 0): masa sağ duvara, pencerenin önüne dayanır.
internal data class DeskAnchor(
    // x kaydırması
    val x: Float,
    // y kaydırması
    val y: Float
) {
    // Sınıfa ait sabit değerler
    companion object {
        // Kişisel odadaki yer
        val Personal = DeskAnchor(0f, 0f)
    }
}

// Masa istasyonunun çizim parçaları
internal class DeskStationLayer(
    // Masa, sandalye ve eşyalar (arkadan öne)
    val faces: List<RoomFace>,
    // Kendi ışığı olan parçalar (mum alevi): gece karartmasından sonra çizilir
    val lit: List<RoomFace>
)

// Masa istasyonunu oluşturur (boyut, renkler, seçimler veya ışık değişince bir kez)
internal fun buildDeskStation(
    // İzometrik dönüşüm
    p: IsoProjection,
    // Oda renkleri
    c: RoomPalette,
    // Masa eşyaları
    desk: DeskSetup,
    // İstasyonun odadaki yeri
    anchor: DeskAnchor,
    // Lamba yanıyor mu (akşam ve gece)
    lampOn: Boolean
): DeskStationLayer {
    // İstasyonun köşesine göre çizen yardımcı dönüşüm
    val q = p.shifted(anchor)
    // Yüzey listesi
    val faces = mutableListOf<RoomFace>()
    // Işıklı parçalar
    val lit = mutableListOf<RoomFace>()
    // Masa
    addDesk(faces, q, c)
    // Masanın arka sırasındaki eşyalar: lamba, bitki, kitaplar (soldan sağa)
    when (desk.lamp) {
        // Lamba yok
        DeskLamp.NONE -> Unit
        // Şapkalı lamba
        DeskLamp.CLASSIC -> addClassicLamp(faces, q, c, lampOn)
        // Ay lambası
        DeskLamp.MOON -> addMoonLamp(faces, q, c, lampOn)
    }
    // Bitki
    when (desk.plant) {
        // Bitki yok
        DeskPlant.NONE -> Unit
        // Saksı çiçeği
        DeskPlant.POT -> addPottedPlant(faces, q, c)
        // Kaktüs
        DeskPlant.CACTUS -> addCactus(faces, q, c)
    }
    // Kitap yığını
    if (desk.books == DeskBooks.STACK) addBooks(faces, q, c)
    // Masanın ön sırasındaki eşyalar: süs, kupa, saat
    when (desk.deco) {
        // Süs yok
        DeskDeco.NONE -> Unit
        // Mum
        DeskDeco.CANDLE -> addCandle(faces, lit, q, c)
        // Küre
        DeskDeco.GLOBE -> addGlobe(faces, q, c)
        // Kristal
        DeskDeco.CRYSTAL -> addCrystal(faces, q, c)
    }
    // Kupa
    if (desk.mug == DeskMug.TEA) addMug(faces, q, c)
    // Saat
    if (desk.clock == DeskClock.CLOCK) addClock(faces, q, c)
    // Sandalye (masanın önünde)
    addChair(faces, q, c)
    // Katmanı döndür
    return DeskStationLayer(faces = faces, lit = lit)
}

// Lambanın ışığının çıktığı noktanın ekrandaki yeri (lamba yoksa null)
internal fun deskLampLight(p: IsoProjection, desk: DeskSetup, anchor: DeskAnchor): Offset? = when (desk.lamp) {
    // Lamba yok
    DeskLamp.NONE -> null
    // Şapkanın altı
    DeskLamp.CLASSIC -> p.shifted(anchor).point(LAMP_X, LAMP_Y, LAMP_SHADE_BOTTOM_Z)
    // Ayın merkezi
    DeskLamp.MOON -> p.shifted(anchor).point(LAMP_X, LAMP_Y, MOON_CENTER_Z)
}

// Avatarın oturduğu noktanın ekrandaki yeri
internal fun deskSeat(p: IsoProjection, anchor: DeskAnchor): Offset = p.shifted(anchor).point(SEAT_X, SEAT_Y, SEAT_Z)

// Masanın ve üstündeki eşyaların ekranda kapladığı dikdörtgen (uzun basmada "masaya basıldı" anlamak için)
internal fun deskBounds(p: IsoProjection, anchor: DeskAnchor): Rect {
    // İstasyonun köşesine göre dönüşüm
    val q = p.shifted(anchor)
    // Masa kutusunun sekiz köşesi
    val corners = listOf(DESK_X0, DESK_X1).flatMap { x ->
        // Her y için
        listOf(DESK_Y0, DESK_Y1).flatMap { y ->
            // Her yükseklik için köşe noktası
            listOf(0f, DESK_ITEMS_TOP_Z).map { z -> q.point(x, y, z) }
        }
    }
    // Köşeleri çevreleyen dikdörtgen
    return Rect(corners.minOf { it.x }, corners.minOf { it.y }, corners.maxOf { it.x }, corners.maxOf { it.y })
}

// Masa: dört ayak ve kalın bir üst tabla
private fun addDesk(faces: MutableList<RoomFace>, p: IsoProjection, c: RoomPalette) {
    // Ayakların ön yüzü
    val legFront = c.darken(c.wood, SIDE_DARKEN)
    // Ayakların yan yüzü
    val legSide = c.darken(c.wood, EDGE_DARKEN)
    // Ayakların üst yüksekliği
    val legTop = DESK_TOP_Z - DESK_THICKNESS
    // Arka sol ayak
    faces.addBox(p, 2.5f, 0.3f, 0f, 2.8f, 0.6f, legTop, c.wood, legFront, legSide)
    // Arka sağ ayak
    faces.addBox(p, 8.4f, 0.3f, 0f, 8.7f, 0.6f, legTop, c.wood, legFront, legSide)
    // Ön sol ayak
    faces.addBox(p, 2.5f, 1.95f, 0f, 2.8f, 2.25f, legTop, c.wood, legFront, legSide)
    // Ön sağ ayak
    faces.addBox(p, 8.4f, 1.95f, 0f, 8.7f, 2.25f, legTop, c.wood, legFront, legSide)
    // Tabla
    faces.addBox(p, DESK_X0, DESK_Y0, legTop, DESK_X1, DESK_Y1, DESK_TOP_Z, c.woodTop, c.wood, legFront)
}

// Şapkalı masa lambası: taban, ince gövde, altta ampul ve üstte koni biçimli şapka
private fun addClassicLamp(faces: MutableList<RoomFace>, p: IsoProjection, c: RoomPalette, lampOn: Boolean) {
    // Gövde ve taban yan yüzü
    val metalSide = c.darken(c.lampMetal, SIDE_DARKEN)
    // Taban
    faces.addBox(p, LAMP_X - 0.4f, LAMP_Y - 0.4f, DESK_TOP_Z, LAMP_X + 0.4f, LAMP_Y + 0.4f, DESK_TOP_Z + 0.12f, c.lampMetal, metalSide, metalSide)
    // Gövde
    faces.addBox(p, LAMP_X - 0.06f, LAMP_Y - 0.06f, DESK_TOP_Z + 0.12f, LAMP_X + 0.06f, LAMP_Y + 0.06f, LAMP_SHADE_BOTTOM_Z, c.lampMetal, metalSide, metalSide)
    // Şapkanın altının ekrandaki merkezi
    val bottom = p.point(LAMP_X, LAMP_Y, LAMP_SHADE_BOTTOM_Z)
    // Şapkanın tepesinin ekrandaki merkezi
    val top = p.point(LAMP_X, LAMP_Y, LAMP_SHADE_TOP_Z)
    // Bir birimin piksel karşılığı
    val u = p.unit
    // Ampul: şapkanın altında görünen elips (yanıyorsa sıcak ışık rengi)
    faces += RoomFace(
        // Şapkanın alt genişliği kadar elips
        screenOval(bottom, LAMP_SHADE_BOTTOM_HALF * u, LAMP_BULB_HALF_HEIGHT * u),
        // Yanıyorsa ışık, sönükse şapkanın koyu iç rengi
        if (lampOn) c.lampLight else c.darken(c.lampShade, EDGE_DARKEN)
    )
    // Şapka: üstü dar, altı geniş bir yamuk (ampulün üst yarısını örter)
    faces += RoomFace(
        // Yamuk yolu
        Path().apply {
            // Sol üst
            moveTo(top.x - LAMP_SHADE_TOP_HALF * u, top.y)
            // Sağ üst
            lineTo(top.x + LAMP_SHADE_TOP_HALF * u, top.y)
            // Sağ alt
            lineTo(bottom.x + LAMP_SHADE_BOTTOM_HALF * u, bottom.y)
            // Sol alt
            lineTo(bottom.x - LAMP_SHADE_BOTTOM_HALF * u, bottom.y)
            // Kapat
            close()
        },
        // Şapka rengi
        c.lampShade
    )
}

// Ay lambası: yuvarlak kaide, ince sap ve üstünde krater desenli bir ay küresi
private fun addMoonLamp(faces: MutableList<RoomFace>, p: IsoProjection, c: RoomPalette, lampOn: Boolean) {
    // Kaide
    faces.addCylinder(p, LAMP_X, LAMP_Y, DESK_TOP_Z, DESK_TOP_Z + 0.12f, 0.4f, c.darken(c.lampMetal, SIDE_DARKEN), c.lampMetal)
    // Sap
    faces.addBox(p, LAMP_X - 0.05f, LAMP_Y - 0.05f, DESK_TOP_Z + 0.12f, LAMP_X + 0.05f, LAMP_Y + 0.05f, MOON_CENTER_Z - MOON_RADIUS, c.lampMetal, c.lampMetal, c.lampMetal)
    // Ayın ekrandaki merkezi
    val center = p.point(LAMP_X, LAMP_Y, MOON_CENTER_Z)
    // Ayın ekrandaki yarıçapı
    val r = MOON_RADIUS * p.unit
    // Ayın rengi: yanıyorsa lamba ışığı, sönükse kağıt rengi
    val moon = if (lampOn) c.lampLight else c.paper
    // Ay küresi
    faces += RoomFace(screenOval(center, r, r), moon)
    // Kraterler (ayın biraz koyusu)
    faces += RoomFace(
        // Üç küçük daire
        Path().apply {
            // Sol üst krater
            addOval(Rect(center.x - r * 0.55f, center.y - r * 0.45f, center.x - r * 0.15f, center.y - r * 0.05f))
            // Sağ krater
            addOval(Rect(center.x + r * 0.15f, center.y - r * 0.1f, center.x + r * 0.5f, center.y + r * 0.25f))
            // Alt krater
            addOval(Rect(center.x - r * 0.3f, center.y + r * 0.3f, center.x - r * 0.05f, center.y + r * 0.55f))
        },
        // Ayın koyu tonu
        c.darken(moon, SIDE_DARKEN)
    )
}

// Saksı çiçeği: kutu saksı, üstünde toprak ve yelpaze gibi açılan yapraklar
private fun addPottedPlant(faces: MutableList<RoomFace>, p: IsoProjection, c: RoomPalette) {
    // Saksı
    addDeskPot(faces, p, c)
    // Yaprakların çıktığı nokta
    val base = p.point(PLANT_X, PLANT_Y, PLANT_POT_TOP_Z)
    // Bir birimin piksel karşılığı
    val u = p.unit
    // Koyu yapraklar (arkada)
    faces += RoomFace(
        // Yaprak yolu
        Path().apply {
            // Sol yaprak
            addLeaf(base, Offset(base.x - 1.1f * u, base.y - 0.9f * u), LEAF_HALF_WIDTH * u)
            // Sağ yaprak
            addLeaf(base, Offset(base.x + 1.1f * u, base.y - 1.0f * u), LEAF_HALF_WIDTH * u)
        },
        // Koyu yaprak rengi
        c.darken(c.leaf, SIDE_DARKEN)
    )
    // Açık yapraklar (önde)
    faces += RoomFace(
        // Yaprak yolu
        Path().apply {
            // Orta yaprak
            addLeaf(base, Offset(base.x + 0.1f * u, base.y - 1.6f * u), LEAF_HALF_WIDTH * u)
            // Sol üst yaprak
            addLeaf(base, Offset(base.x - 0.6f * u, base.y - 1.35f * u), LEAF_HALF_WIDTH * 0.85f * u)
            // Sağ üst yaprak
            addLeaf(base, Offset(base.x + 0.7f * u, base.y - 1.3f * u), LEAF_HALF_WIDTH * 0.85f * u)
        },
        // Yaprak rengi
        c.leaf
    )
}

// Kaktüs: aynı saksıda yuvarlak uçlu bir gövde, iki kol ve tepede küçük bir çiçek
private fun addCactus(faces: MutableList<RoomFace>, p: IsoProjection, c: RoomPalette) {
    // Saksı
    addDeskPot(faces, p, c)
    // Gövdenin tabanı
    val base = p.point(PLANT_X, PLANT_Y, PLANT_POT_TOP_Z)
    // Bir birimin piksel karşılığı
    val u = p.unit
    // Koyu kollar (arkada)
    faces += RoomFace(
        // Kol yolu
        Path().apply {
            // Sol kol
            addRoundRect(RoundRect(base.x - 0.62f * u, base.y - 1.25f * u, base.x - 0.22f * u, base.y - 0.5f * u, 0.2f * u, 0.2f * u))
            // Sağ kol
            addRoundRect(RoundRect(base.x + 0.22f * u, base.y - 1.55f * u, base.x + 0.6f * u, base.y - 0.85f * u, 0.19f * u, 0.19f * u))
        },
        // Koyu yaprak rengi
        c.darken(c.leaf, SIDE_DARKEN)
    )
    // Gövde
    faces += RoomFace(
        // Uzun yuvarlak gövde
        Path().apply {
            // Gövde dikdörtgeni (köşeleri tam yuvarlak)
            addRoundRect(RoundRect(base.x - 0.3f * u, base.y - 1.9f * u, base.x + 0.3f * u, base.y + 0.05f * u, 0.3f * u, 0.3f * u))
        },
        // Yaprak rengi
        c.leaf
    )
    // Tepedeki küçük çiçek
    faces += RoomFace(screenOval(Offset(base.x, base.y - 1.9f * u), 0.16f * u, 0.12f * u), c.accent)
}

// Masa bitkileri için ortak kutu saksı
private fun addDeskPot(faces: MutableList<RoomFace>, p: IsoProjection, c: RoomPalette) {
    // Saksının üstü (toprak rengi gibi koyu)
    val soil = c.darken(c.pot, SOIL_DARKEN)
    // Saksı
    faces.addBox(p, PLANT_X - 0.4f, PLANT_Y - 0.4f, DESK_TOP_Z, PLANT_X + 0.4f, PLANT_Y + 0.4f, PLANT_POT_TOP_Z, soil, c.pot, c.darken(c.pot, SIDE_DARKEN))
}

// Üç kitaplık yığın, her biri biraz kaymış
private fun addBooks(faces: MutableList<RoomFace>, p: IsoProjection, c: RoomPalette) {
    // Alttaki kitap
    faces.addBox(p, 6.8f, 0.5f, DESK_TOP_Z, 8.2f, 1.6f, DESK_TOP_Z + 0.32f, c.bookA, c.darken(c.bookA, SIDE_DARKEN), c.darken(c.bookA, EDGE_DARKEN))
    // Ortadaki kitap
    faces.addBox(p, 6.95f, 0.62f, DESK_TOP_Z + 0.32f, 8.05f, 1.5f, DESK_TOP_Z + 0.58f, c.bookB, c.darken(c.bookB, SIDE_DARKEN), c.darken(c.bookB, EDGE_DARKEN))
    // Üstteki kitap
    faces.addBox(p, 6.85f, 0.55f, DESK_TOP_Z + 0.58f, 8.15f, 1.55f, DESK_TOP_Z + 0.86f, c.bookC, c.darken(c.bookC, SIDE_DARKEN), c.darken(c.bookC, EDGE_DARKEN))
}

// Mum: küçük metal tabak, beyaz mum ve tepesinde yanan alev (alev "lit" listesine gider, karanlıkta parlar)
private fun addCandle(faces: MutableList<RoomFace>, lit: MutableList<RoomFace>, p: IsoProjection, c: RoomPalette) {
    // Tabak
    faces.addCylinder(p, DECO_X, DECO_Y, DESK_TOP_Z, DESK_TOP_Z + 0.06f, 0.32f, c.darken(c.lampMetal, SIDE_DARKEN), c.lampMetal)
    // Mumun tepesi
    val top = DESK_TOP_Z + 0.75f
    // Mum
    faces.addCylinder(p, DECO_X, DECO_Y, DESK_TOP_Z + 0.06f, top, 0.17f, c.darken(c.wax, SIDE_DARKEN), c.wax)
    // Fitilin ekrandaki yeri
    val wick = p.point(DECO_X, DECO_Y, top)
    // Bir birimin piksel karşılığı
    val u = p.unit
    // Alevin hafif halesi
    lit += RoomFace(screenOval(Offset(wick.x, wick.y - 0.25f * u), 0.45f * u, 0.45f * u), c.lampLight.copy(alpha = CANDLE_HALO_ALPHA))
    // Alev: damla biçiminde (aşağı yuvarlak, yukarı sivri)
    lit += RoomFace(
        // Damla yolu
        Path().apply {
            // Sivri uç
            moveTo(wick.x, wick.y - 0.5f * u)
            // Sağ kenar aşağı kıvrılır
            quadraticTo(wick.x + 0.16f * u, wick.y - 0.15f * u, wick.x, wick.y - 0.04f * u)
            // Sol kenar yukarı kıvrılır
            quadraticTo(wick.x - 0.16f * u, wick.y - 0.15f * u, wick.x, wick.y - 0.5f * u)
            // Kapat
            close()
        },
        // Sıcak ışık rengi
        c.lampLight
    )
}

// Küre: yuvarlak kaide, ince sap ve üstünde kıta lekeli bir dünya
private fun addGlobe(faces: MutableList<RoomFace>, p: IsoProjection, c: RoomPalette) {
    // Kaide
    faces.addCylinder(p, DECO_X, DECO_Y, DESK_TOP_Z, DESK_TOP_Z + 0.08f, 0.3f, c.darken(c.wood, SIDE_DARKEN), c.woodTop)
    // Kürenin merkez yüksekliği
    val centerZ = DESK_TOP_Z + 0.95f
    // Sap
    faces.addBox(p, DECO_X - 0.04f, DECO_Y - 0.04f, DESK_TOP_Z + 0.08f, DECO_X + 0.04f, DECO_Y + 0.04f, centerZ - GLOBE_RADIUS * 0.8f, c.wood, c.wood, c.wood)
    // Kürenin ekrandaki merkezi
    val center = p.point(DECO_X, DECO_Y, centerZ)
    // Kürenin ekrandaki yarıçapı
    val r = GLOBE_RADIUS * p.unit
    // Deniz
    faces += RoomFace(screenOval(center, r, r), c.globe)
    // Kıtalar
    faces += RoomFace(
        // İki yuvarlak leke
        Path().apply {
            // Sol üst kıta
            addOval(Rect(center.x - r * 0.75f, center.y - r * 0.6f, center.x - r * 0.05f, center.y + r * 0.05f))
            // Sağ alt kıta
            addOval(Rect(center.x + r * 0.05f, center.y + r * 0.05f, center.x + r * 0.6f, center.y + r * 0.6f))
        },
        // Yaprak yeşili
        c.leaf
    )
}

// Kristal: küçük kaide üstünde, iki yüzü farklı tonda sivri bir taş
private fun addCrystal(faces: MutableList<RoomFace>, p: IsoProjection, c: RoomPalette) {
    // Kaide
    faces.addCylinder(p, DECO_X, DECO_Y, DESK_TOP_Z, DESK_TOP_Z + 0.1f, 0.3f, c.darken(c.lampMetal, SIDE_DARKEN), c.lampMetal)
    // Taşın tabanının ekrandaki yeri
    val base = p.point(DECO_X, DECO_Y, DESK_TOP_Z + 0.1f)
    // Bir birimin piksel karşılığı
    val u = p.unit
    // Taşın tepesi
    val tip = Offset(base.x, base.y - 1.05f * u)
    // Taşın sol omzu
    val left = Offset(base.x - 0.28f * u, base.y - 0.62f * u)
    // Taşın sağ omzu
    val right = Offset(base.x + 0.28f * u, base.y - 0.62f * u)
    // Taşın alt sol köşesi
    val bottomLeft = Offset(base.x - 0.2f * u, base.y)
    // Taşın alt sağ köşesi
    val bottomRight = Offset(base.x + 0.2f * u, base.y)
    // Sol yüz (açık)
    faces += RoomFace(
        // Sol yarı
        Path().apply {
            // Tepe
            moveTo(tip.x, tip.y)
            // Sol omuz
            lineTo(left.x, left.y)
            // Alt sol
            lineTo(bottomLeft.x, bottomLeft.y)
            // Alt orta
            lineTo(base.x, base.y)
            // Kapat
            close()
        },
        // Kristal rengi
        c.crystal
    )
    // Sağ yüz (koyu)
    faces += RoomFace(
        // Sağ yarı
        Path().apply {
            // Tepe
            moveTo(tip.x, tip.y)
            // Sağ omuz
            lineTo(right.x, right.y)
            // Alt sağ
            lineTo(bottomRight.x, bottomRight.y)
            // Alt orta
            lineTo(base.x, base.y)
            // Kapat
            close()
        },
        // Koyu kristal
        c.darken(c.crystal, SIDE_DARKEN * 2f)
    )
}

// Çay kupası: silindir gövde, içinde çay ve sağda kulp
private fun addMug(faces: MutableList<RoomFace>, p: IsoProjection, c: RoomPalette) {
    // Kupanın tepesi
    val top = DESK_TOP_Z + MUG_HEIGHT
    // Kulpun ekrandaki merkezi (gövdenin sağında, ortada)
    val handle = p.point(MUG_X, MUG_Y, DESK_TOP_Z + MUG_HEIGHT / 2f)
    // Bir birimin piksel karşılığı
    val u = p.unit
    // Kulpun yatay uzaklığı
    val handleX = handle.x + MUG_RADIUS * ISO_CIRCLE_WIDTH * u
    // Kulp: dış ve iç elips arasındaki halka (gövdenin arkasında kalan yarısı gövdeyle örtülür)
    faces += RoomFace(
        // Halka yolu
        Path().apply {
            // İç elips boşluk olsun
            fillType = PathFillType.EvenOdd
            // Dış elips
            addOval(Rect(handleX - 0.2f * u, handle.y - 0.2f * u, handleX + 0.2f * u, handle.y + 0.2f * u))
            // İç elips
            addOval(Rect(handleX - 0.1f * u, handle.y - 0.1f * u, handleX + 0.1f * u, handle.y + 0.1f * u))
        },
        // Kupa rengi
        c.darken(c.accent, SIDE_DARKEN)
    )
    // Gövde ve ağız
    faces.addCylinder(p, MUG_X, MUG_Y, DESK_TOP_Z, top, MUG_RADIUS, c.accent, c.darken(c.accent, EDGE_DARKEN))
    // Çay: ağzın içinde biraz küçük elips
    faces += RoomFace(
        // Çay yüzeyi
        screenOval(p.point(MUG_X, MUG_Y, top), MUG_RADIUS * 0.8f * ISO_CIRCLE_WIDTH * u, MUG_RADIUS * 0.8f * ISO_CIRCLE_HEIGHT * u),
        // Koyu sıcak renk (kitap renginin koyusu)
        c.darken(c.bookA, EDGE_DARKEN)
    )
}

// Masa saati: öne bakan ince bir kutu, üstünde yuvarlak kadran ve iki ibre
private fun addClock(faces: MutableList<RoomFace>, p: IsoProjection, c: RoomPalette) {
    // Kutunun tepesi
    val top = DESK_TOP_Z + CLOCK_HEIGHT
    // Kasa
    faces.addBox(p, CLOCK_X0, CLOCK_Y0, DESK_TOP_Z, CLOCK_X1, CLOCK_Y1, top, c.woodTop, c.chair, c.darken(c.chair, SIDE_DARKEN))
    // Kadranın düzlemi (kasanın ön yüzünün biraz önü)
    val y = CLOCK_Y1 + 0.01f
    // Kadranın merkezi
    val cx = (CLOCK_X0 + CLOCK_X1) / 2f
    // Kadranın merkez yüksekliği
    val cz = DESK_TOP_Z + CLOCK_HEIGHT / 2f
    // Kadran
    faces += RoomFace(frontCircle(p, y, cx, cz, CLOCK_FACE_RADIUS), c.paper)
    // İbreler: biri yukarı, biri sağa
    faces += RoomFace(
        // İki ince dörtgen
        Path().apply {
            // Yelkovan (yukarı)
            addPath(frontRect(p, y + 0.01f, cx - 0.02f, cx + 0.02f, cz, cz + CLOCK_FACE_RADIUS * 0.75f))
            // Akrep (sağa)
            addPath(frontRect(p, y + 0.01f, cx, cx + CLOCK_FACE_RADIUS * 0.55f, cz - 0.02f, cz + 0.02f))
        },
        // Mürekkep rengi
        c.ink
    )
}

// Sandalye: dört ayak, oturak ve masaya bakan tarafta sırtlık (avatar sırtlığın önünde oturur, yüzü bize dönük)
private fun addChair(faces: MutableList<RoomFace>, p: IsoProjection, c: RoomPalette) {
    // Ön yüz rengi
    val front = c.darken(c.chair, SIDE_DARKEN)
    // Yan yüz rengi
    val side = c.darken(c.chair, EDGE_DARKEN)
    // Oturağın alt yüksekliği
    val seatBottom = SEAT_Z - CHAIR_SEAT_THICKNESS
    // Arka sol ayak
    faces.addBox(p, 3.5f, 3.7f, 0f, 3.7f, 3.9f, seatBottom, c.chair, front, side)
    // Arka sağ ayak
    faces.addBox(p, 4.7f, 3.7f, 0f, 4.9f, 3.9f, seatBottom, c.chair, front, side)
    // Sırtlık
    faces.addBox(p, 3.4f, 3.6f, seatBottom, 5.0f, 3.85f, CHAIR_BACK_TOP_Z, c.chair, front, side)
    // Ön sol ayak
    faces.addBox(p, 3.5f, 4.9f, 0f, 3.7f, 5.1f, seatBottom, c.chair, front, side)
    // Ön sağ ayak
    faces.addBox(p, 4.7f, 4.9f, 0f, 4.9f, 5.1f, seatBottom, c.chair, front, side)
    // Oturak
    faces.addBox(p, 3.4f, 3.6f, seatBottom, 5.0f, 5.2f, SEAT_Z, c.chair, front, side)
}

// İstasyonun köşesine göre kaydırılmış dönüşüm (ortak odada her masa kendi yerine çizilsin diye)
private fun IsoProjection.shifted(anchor: DeskAnchor): IsoProjection =
    // Kişisel odada kaydırma yok
    if (anchor == DeskAnchor.Personal) this else offsetBy(anchor.x, anchor.y)

// Avatarın oturduğu noktanın x'i (oturağın ortası)
private const val SEAT_X = 4.2f

// Avatarın oturduğu noktanın y'si (oturağın ortasının biraz önü)
private const val SEAT_Y = 4.6f

// Oturağın üst yüksekliği
private const val SEAT_Z = 1.6f

// Lambanın x konumu
private const val LAMP_X = 3.5f

// Lambanın y konumu
private const val LAMP_Y = 0.8f

// Lamba şapkasının alt yüksekliği (ışığın çıktığı yer)
private const val LAMP_SHADE_BOTTOM_Z = 4.2f

// Avatarın genişliği (dünya birimi)
internal const val AVATAR_WIDTH_UNITS = 3.2f

// Masa tablasının sol kenarı
private const val DESK_X0 = 2.4f

// Masa tablasının sağ kenarı
private const val DESK_X1 = 8.8f

// Masa tablasının arka kenarı
private const val DESK_Y0 = 0.15f

// Masa tablasının ön kenarı
private const val DESK_Y1 = 2.4f

// Masa tablasının üst yüksekliği
private const val DESK_TOP_Z = 2.8f

// Masa tablasının kalınlığı
private const val DESK_THICKNESS = 0.3f

// Masadaki eşyaların en yüksek noktası (uzun basma alanı için)
private const val DESK_ITEMS_TOP_Z = 5.0f

// Lamba şapkasının üst yüksekliği
private const val LAMP_SHADE_TOP_Z = 4.9f

// Lamba şapkasının üstteki yarı genişliği (dünya birimi)
private const val LAMP_SHADE_TOP_HALF = 0.3f

// Lamba şapkasının alttaki yarı genişliği
private const val LAMP_SHADE_BOTTOM_HALF = 0.7f

// Ampul elipsinin yarı yüksekliği
private const val LAMP_BULB_HALF_HEIGHT = 0.22f

// Ay lambasının merkez yüksekliği
private const val MOON_CENTER_Z = 4.0f

// Ay lambasının yarıçapı
private const val MOON_RADIUS = 0.6f

// Saksının x konumu
private const val PLANT_X = 5.6f

// Saksının y konumu
private const val PLANT_Y = 0.85f

// Saksının üst yüksekliği
private const val PLANT_POT_TOP_Z = 3.5f

// Yaprakların yarı genişliği
private const val LEAF_HALF_WIDTH = 0.16f

// Süs eşyasının x konumu (lambanın önü)
private const val DECO_X = 4.9f

// Süs eşyasının y konumu
private const val DECO_Y = 1.75f

// Kürenin yarıçapı
private const val GLOBE_RADIUS = 0.5f

// Mum halesinin saydamlığı
private const val CANDLE_HALO_ALPHA = 0.35f

// Kupanın x konumu
private const val MUG_X = 6.2f

// Kupanın y konumu
private const val MUG_Y = 1.85f

// Kupanın yarıçapı
private const val MUG_RADIUS = 0.3f

// Kupanın yüksekliği
private const val MUG_HEIGHT = 0.55f

// Saatin sol kenarı
private const val CLOCK_X0 = 7.9f

// Saatin sağ kenarı
private const val CLOCK_X1 = 8.6f

// Saatin arka kenarı
private const val CLOCK_Y0 = 1.75f

// Saatin ön kenarı
private const val CLOCK_Y1 = 2.05f

// Saatin yüksekliği
private const val CLOCK_HEIGHT = 0.8f

// Kadranın yarıçapı
private const val CLOCK_FACE_RADIUS = 0.26f

// Sandalye oturağının kalınlığı
private const val CHAIR_SEAT_THICKNESS = 0.25f

// Sandalye sırtlığının üst yüksekliği
private const val CHAIR_BACK_TOP_Z = 3.4f

// Saksıdaki toprağın koyulaşma oranı
private const val SOIL_DARKEN = 0.45f
