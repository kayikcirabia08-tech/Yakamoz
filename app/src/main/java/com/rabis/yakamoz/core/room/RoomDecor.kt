package com.rabis.yakamoz.core.room

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import com.rabis.yakamoz.core.avatar.addLeaf
import com.rabis.yakamoz.domain.model.RoomBoard
import com.rabis.yakamoz.domain.model.RoomCornerPlant
import com.rabis.yakamoz.domain.model.RoomLights
import com.rabis.yakamoz.domain.model.RoomRug
import com.rabis.yakamoz.domain.model.RoomSetup
import com.rabis.yakamoz.domain.model.RoomShelf
import com.rabis.yakamoz.domain.model.RoomWallArt
import kotlin.math.PI
import kotlin.math.sin

// Oda eşyaları: halı, duvar süsü, mantar pano, raf, köşe bitkisi ve ışık zinciri. Sadece kişisel odada çizilir;
// ortak odaların duvarları konteynerin kendisine aittir. Duvar rengi palete ayrıca uygulanır (RoomPalette.withWall).
internal class RoomDecorLayer(
    // Zemindeki halı (gün ışığından önce çizilir)
    val rug: List<RoomFace>,
    // Duvardaki ve zemindeki eşyalar (pencere çerçevesinden sonra, masadan önce)
    val items: List<RoomFace>,
    // Işık zincirinin teli (yoksa null)
    val wire: Path?,
    // Kendi ışığı olan parçalar: gece karartmasından sonra çizilir, böylece karanlıkta parlar
    val lit: List<RoomFace>
)

// Oda eşyalarını oluşturur (boyut, renkler veya seçimler değişince bir kez)
internal fun buildRoomDecor(p: IsoProjection, c: RoomPalette, room: RoomSetup): RoomDecorLayer {
    // Halı yüzeyleri
    val rug = mutableListOf<RoomFace>()
    // Seçilen halıya göre
    when (room.rug) {
        // Halı yok
        RoomRug.NONE -> Unit
        // Yuvarlak halı
        RoomRug.ROUND -> addRoundRug(rug, p, c)
        // Yıldızlı halı
        RoomRug.STARRY -> addStarryRug(rug, p, c)
    }
    // Eşya yüzeyleri (arkadan öne)
    val items = mutableListOf<RoomFace>()
    // Duvar süsü
    when (room.wallArt) {
        // Duvar boş
        RoomWallArt.NONE -> Unit
        // Tablo
        RoomWallArt.PAINTING -> addPainting(items, p, c)
        // Poster
        RoomWallArt.POSTER -> addPoster(items, p, c)
    }
    // Mantar pano (sağ duvarda, pencerenin yanında)
    if (room.board == RoomBoard.CORK) addCorkBoard(items, p, c)
    // Raf
    when (room.shelf) {
        // Raf yok
        RoomShelf.NONE -> Unit
        // Duvar rafı
        RoomShelf.WALL_SHELF -> addWallShelf(items, p, c)
        // Kitaplık
        RoomShelf.BOOKCASE -> addBookcase(items, p, c)
    }
    // Köşe bitkisi (raftan önde durur)
    if (room.cornerPlant == RoomCornerPlant.PLANT) addCornerPlant(items, p, c)
    // Işık zinciri seçildiyse teli ve ampulleri
    val lit = mutableListOf<RoomFace>()
    // Tel yolu
    val wire = if (room.lights == RoomLights.STRING) buildStringLights(lit, p, c) else null
    // Katmanı döndür
    return RoomDecorLayer(rug = rug, items = items, wire = wire, lit = lit)
}

// Yuvarlak halı: dış ve iç halka
private fun addRoundRug(faces: MutableList<RoomFace>, p: IsoProjection, c: RoomPalette) {
    // Dış halka
    faces += RoomFace(horizontalCircle(p, RUG_X, RUG_Y, RUG_Z, RUG_RADIUS), c.rug)
    // İç halka
    faces += RoomFace(horizontalCircle(p, RUG_X, RUG_Y, RUG_Z, RUG_RADIUS * RUG_INNER_RATIO), c.rugInner)
}

// Yıldızlı halı: ana renk tonunda daha büyük bir halı, üstünde küçük parlak yıldızlar
private fun addStarryRug(faces: MutableList<RoomFace>, p: IsoProjection, c: RoomPalette) {
    // Dış halka
    faces += RoomFace(horizontalCircle(p, RUG_X, RUG_Y, RUG_Z, STARRY_RUG_RADIUS), c.starRug)
    // İç halka
    faces += RoomFace(horizontalCircle(p, RUG_X, RUG_Y, RUG_Z, STARRY_RUG_RADIUS * RUG_INNER_RATIO), c.darken(c.starRug, SIDE_DARKEN))
    // Yıldızlar: zeminde dört köşeli küçük parıltılar
    val stars = Path().apply {
        // Her yıldızın konumu ve boyutu
        for ((dx, dy, size) in RUG_STARS) {
            // Yıldızın merkezi
            val x = RUG_X + dx
            // Yıldızın merkezi
            val y = RUG_Y + dy
            // Dört uç: x ve y yönünde
            val a = p.point(x - size, y, RUG_STAR_Z)
            // İkinci uç
            val b = p.point(x, y - size, RUG_STAR_Z)
            // Üçüncü uç
            val d = p.point(x + size, y, RUG_STAR_Z)
            // Dördüncü uç
            val e = p.point(x, y + size, RUG_STAR_Z)
            // Ortadaki daralma noktası
            val m = p.point(x, y, RUG_STAR_Z)
            // Ucun içe doğru daralma oranı
            val k = RUG_STAR_WAIST
            // Yıldızı çiz: uçlar arasında merkeze yakın noktalardan geçerek
            moveTo(a.x, a.y)
            // Birinci içe girinti ve ikinci uç
            lineTo(m.x + (a.x - m.x) * k + (b.x - m.x) * k, m.y + (a.y - m.y) * k + (b.y - m.y) * k)
            // İkinci uç
            lineTo(b.x, b.y)
            // İkinci içe girinti
            lineTo(m.x + (b.x - m.x) * k + (d.x - m.x) * k, m.y + (b.y - m.y) * k + (d.y - m.y) * k)
            // Üçüncü uç
            lineTo(d.x, d.y)
            // Üçüncü içe girinti
            lineTo(m.x + (d.x - m.x) * k + (e.x - m.x) * k, m.y + (d.y - m.y) * k + (e.y - m.y) * k)
            // Dördüncü uç
            lineTo(e.x, e.y)
            // Dördüncü içe girinti
            lineTo(m.x + (e.x - m.x) * k + (a.x - m.x) * k, m.y + (e.y - m.y) * k + (a.y - m.y) * k)
            // Kapat
            close()
        }
    }
    // Yıldızlar vurgu renginde
    faces += RoomFace(stars, c.accent)
}

// Sol duvardaki tablo: çerçeve ve içinde bir resim
private fun addPainting(faces: MutableList<RoomFace>, p: IsoProjection, c: RoomPalette) {
    // Duvardan çok az önde
    val x = WALL_ART_OFFSET
    // Çerçeve
    faces += RoomFace(leftWallRect(p, x, ART_Y0, ART_Y1, ART_Z0, ART_Z1), c.posterFrame)
    // Resim için iç boşluk
    val m = PAINTING_MARGIN
    // Resim
    faces += RoomFace(leftWallRect(p, x, ART_Y0 + m, ART_Y1 - m, ART_Z0 + m, ART_Z1 - m), c.posterArt)
}

// Sol duvardaki poster: kağıt, gökyüzü, güneş ve iki dağ
private fun addPoster(faces: MutableList<RoomFace>, p: IsoProjection, c: RoomPalette) {
    // Duvardan çok az önde
    val x = WALL_ART_OFFSET
    // Kağıt (tablodan biraz daha uzun)
    faces += RoomFace(leftWallRect(p, x, ART_Y0, ART_Y1, POSTER_Z0, POSTER_Z1), c.paper)
    // Kağıt kenar boşluğu
    val m = POSTER_MARGIN
    // Gökyüzü
    faces += RoomFace(leftWallRect(p, x, ART_Y0 + m, ART_Y1 - m, POSTER_Z0 + m * 3f, POSTER_Z1 - m), c.posterSky)
    // Güneş
    faces += RoomFace(leftWallCircle(p, x, ART_Y0 + 1.6f, POSTER_Z1 - 0.8f, POSTER_SUN_RADIUS), c.accent)
    // Dağların taban yüksekliği
    val base = POSTER_Z0 + m * 3f
    // Arkadaki dağ (koyu)
    faces += RoomFace(
        // Üçgen
        Path().apply {
            // Sol taban
            val a = p.point(x, ART_Y0 + m, base)
            // Tepe
            val b = p.point(x, ART_Y0 + 0.9f, base + 1.3f)
            // Sağ taban
            val d = p.point(x, ART_Y0 + 1.9f, base)
            // Sol tabandan başla
            moveTo(a.x, a.y)
            // Tepeye
            lineTo(b.x, b.y)
            // Sağ tabana
            lineTo(d.x, d.y)
            // Kapat
            close()
        },
        // Koyu ana renk
        c.darken(c.primary, SIDE_DARKEN)
    )
    // Öndeki dağ
    faces += RoomFace(
        // Üçgen
        Path().apply {
            // Sol taban
            val a = p.point(x, ART_Y0 + 0.9f, base)
            // Tepe
            val b = p.point(x, ART_Y0 + 1.7f, base + 0.95f)
            // Sağ taban
            val d = p.point(x, ART_Y1 - m, base)
            // Sol tabandan başla
            moveTo(a.x, a.y)
            // Tepeye
            lineTo(b.x, b.y)
            // Sağ tabana
            lineTo(d.x, d.y)
            // Kapat
            close()
        },
        // Ana renk
        c.primary
    )
}

// Sol duvardaki raf: ince tahta, üstünde üç dik kitap ve küçük bir saksı
private fun addWallShelf(faces: MutableList<RoomFace>, p: IsoProjection, c: RoomPalette) {
    // Tahtanın üst yüksekliği
    val top = SHELF_BOARD_Z + SHELF_BOARD_THICKNESS
    // Raf tahtası
    faces.addBox(p, 0f, SHELF_Y0, SHELF_BOARD_Z, SHELF_DEPTH, SHELF_Y1, top, c.woodTop, c.wood, c.darken(c.wood, SIDE_DARKEN))
    // Birinci kitap
    faces.addBox(p, 0.1f, SHELF_Y0 + 0.2f, top, 0.6f, SHELF_Y0 + 0.42f, top + 0.75f, c.bookA, c.darken(c.bookA, SIDE_DARKEN), c.darken(c.bookA, EDGE_DARKEN))
    // İkinci kitap
    faces.addBox(p, 0.1f, SHELF_Y0 + 0.44f, top, 0.6f, SHELF_Y0 + 0.62f, top + 0.6f, c.bookB, c.darken(c.bookB, SIDE_DARKEN), c.darken(c.bookB, EDGE_DARKEN))
    // Üçüncü kitap
    faces.addBox(p, 0.1f, SHELF_Y0 + 0.64f, top, 0.6f, SHELF_Y0 + 0.88f, top + 0.82f, c.bookC, c.darken(c.bookC, SIDE_DARKEN), c.darken(c.bookC, EDGE_DARKEN))
    // Küçük saksı
    faces.addBox(p, 0.15f, SHELF_Y1 - 0.75f, top, 0.55f, SHELF_Y1 - 0.35f, top + 0.4f, c.darken(c.pot, SOIL_DARKEN), c.pot, c.darken(c.pot, SIDE_DARKEN))
    // Saksıdaki yaprakların çıktığı nokta
    val base = p.point(0.35f, SHELF_Y1 - 0.55f, top + 0.4f)
    // Bir birimin piksel karşılığı
    val u = p.unit
    // Sarkan küçük yapraklar
    faces += RoomFace(
        // Yaprak yolu
        Path().apply {
            // Sol yaprak
            addLeaf(base, Offset(base.x - 0.5f * u, base.y - 0.45f * u), SMALL_LEAF_HALF_WIDTH * u)
            // Sağ yaprak
            addLeaf(base, Offset(base.x + 0.45f * u, base.y - 0.5f * u), SMALL_LEAF_HALF_WIDTH * u)
            // Orta yaprak
            addLeaf(base, Offset(base.x, base.y - 0.7f * u), SMALL_LEAF_HALF_WIDTH * u)
        },
        // Yaprak rengi
        c.leaf
    )
}

// Sol duvara dayalı kitaplık: dış kasa, açık ön yüzde iki raf ve renkli kitap sırtları
private fun addBookcase(faces: MutableList<RoomFace>, p: IsoProjection, c: RoomPalette) {
    // Kasa
    faces.addBox(p, 0f, SHELF_Y0, 0f, BOOKCASE_DEPTH, SHELF_Y1, BOOKCASE_HEIGHT, c.woodTop, c.wood, c.darken(c.wood, SIDE_DARKEN))
    // Açık ön yüzün düzlemi (kasanın odaya bakan yüzü)
    val x = BOOKCASE_DEPTH + FACE_OFFSET
    // Kasanın kalınlığı
    val b = BOOKCASE_BOARD
    // İç boşluk (koyu)
    faces += RoomFace(leftWallRect(p, x, SHELF_Y0 + b, SHELF_Y1 - b, b, BOOKCASE_HEIGHT - b), c.darken(c.wood, EDGE_DARKEN * 2f))
    // Her raf katı için
    for (level in 0 until BOOKCASE_LEVELS) {
        // Katın taban yüksekliği
        val floorZ = b + level * BOOKCASE_LEVEL_HEIGHT
        // Kitap sırtlarını sırayla diz
        var y = SHELF_Y0 + b + 0.08f
        // Kitap renkleri sırayla
        val colors = listOf(c.bookA, c.bookB, c.bookC, c.accent, c.bookA, c.bookC, c.bookB)
        // Her kitap için
        for ((i, color) in colors.withIndex()) {
            // Kitabın kalınlığı (biraz değişken)
            val width = 0.22f + (i % 3) * 0.04f
            // Kitap kasaya sığmıyorsa dur
            if (y + width > SHELF_Y1 - b - 0.1f) break
            // Kitabın boyu (biraz değişken)
            val height = BOOKCASE_LEVEL_HEIGHT * (0.62f + ((i + level) % 3) * 0.1f)
            // Kitap sırtı
            faces += RoomFace(leftWallRect(p, x + FACE_OFFSET, y, y + width, floorZ, floorZ + height), color)
            // Sonraki kitabın başı
            y += width + 0.03f
        }
        // Katın üstündeki raf tahtası (en üst kat hariç, onun tavanı kasadır)
        if (level < BOOKCASE_LEVELS - 1) {
            // Tahtanın yüksekliği
            val boardZ = floorZ + BOOKCASE_LEVEL_HEIGHT - b
            // Raf tahtası
            faces += RoomFace(leftWallRect(p, x + FACE_OFFSET * 2f, SHELF_Y0 + b, SHELF_Y1 - b, boardZ, boardZ + b), c.wood)
        }
    }
}

// Sol ön köşedeki büyük bitki: kutu saksı ve uzun, yelpaze gibi açılan yapraklar
private fun addCornerPlant(faces: MutableList<RoomFace>, p: IsoProjection, c: RoomPalette) {
    // Saksının merkezi
    val cx = CORNER_PLANT_X
    // Saksının merkezi
    val cy = CORNER_PLANT_Y
    // Saksı
    faces.addBox(p, cx - 0.5f, cy - 0.5f, 0f, cx + 0.5f, cy + 0.5f, CORNER_POT_HEIGHT, c.darken(c.pot, SOIL_DARKEN), c.pot, c.darken(c.pot, SIDE_DARKEN))
    // Yaprakların çıktığı nokta
    val base = p.point(cx, cy, CORNER_POT_HEIGHT)
    // Bir birimin piksel karşılığı
    val u = p.unit
    // Yaprak genişliği
    val w = CORNER_LEAF_HALF_WIDTH * u
    // Arkadaki koyu yapraklar
    faces += RoomFace(
        // Yaprak yolu
        Path().apply {
            // Sol uzun yaprak
            addLeaf(base, Offset(base.x - 1.5f * u, base.y - 2.4f * u), w)
            // Sağ uzun yaprak
            addLeaf(base, Offset(base.x + 1.4f * u, base.y - 2.6f * u), w)
            // Sol alçak yaprak
            addLeaf(base, Offset(base.x - 1.7f * u, base.y - 1.1f * u), w)
        },
        // Koyu yaprak rengi
        c.darken(c.leaf, SIDE_DARKEN)
    )
    // Öndeki açık yapraklar
    faces += RoomFace(
        // Yaprak yolu
        Path().apply {
            // Orta uzun yaprak
            addLeaf(base, Offset(base.x - 0.1f * u, base.y - 3.4f * u), w)
            // Sol orta yaprak
            addLeaf(base, Offset(base.x - 0.9f * u, base.y - 2.9f * u), w)
            // Sağ orta yaprak
            addLeaf(base, Offset(base.x + 0.8f * u, base.y - 3.0f * u), w)
            // Sağ alçak yaprak
            addLeaf(base, Offset(base.x + 1.6f * u, base.y - 1.4f * u), w)
        },
        // Yaprak rengi
        c.leaf
    )
}

// Yakamoz ışıkları: iki duvarın üst kenarı boyunca sarkan bir tel ve üstünde renkli küçük ampuller.
// Ampuller ve haleleri "lit" listesine eklenir; tel yolu döndürülür.
private fun buildStringLights(lit: MutableList<RoomFace>, p: IsoProjection, c: RoomPalette): Path {
    // Tel yolu
    val wire = Path()
    // Ampul renkleri sırayla
    val bulbColors = listOf(c.lampLight, c.accent, c.daylight)
    // Ampul yarıçapı (piksel)
    val bulbRadius = BULB_RADIUS * p.unit
    // Hale yarıçapı (piksel)
    val haloRadius = BULB_HALO_RADIUS * p.unit
    // Ampul sırası (renkleri sırayla dağıtmak için)
    var index = 0
    // İki duvar: sol duvar (y boyunca) ve sağ duvar (x boyunca)
    for (leftWall in listOf(true, false)) {
        // Tel boyunca her nokta için
        for (i in 0..STRING_SEGMENTS) {
            // Telin ilerlemesi (0-1)
            val t = i / STRING_SEGMENTS.toFloat()
            // Duvar boyunca konum
            val along = STRING_START + (STRING_END - STRING_START) * t
            // İki salınım: tel iki yerden sarkar
            val sag = STRING_SAG * sin(t * 2f * PI.toFloat()).let { it * it }
            // Telin yüksekliği
            val z = STRING_Z - sag
            // Noktanın ekrandaki yeri (sol duvarda x sabit, sağ duvarda y sabit)
            val point = if (leftWall) p.point(FACE_OFFSET * 3f, along, z) else p.point(along, FACE_OFFSET * 3f, z)
            // İlk noktaysa oradan başla, değilse çizgi çek
            if (i == 0) wire.moveTo(point.x, point.y) else wire.lineTo(point.x, point.y)
            // Her birkaç noktada bir ampul (uçlar hariç)
            if (i % BULB_EVERY == BULB_EVERY / 2) {
                // Ampulün rengi
                val color = bulbColors[index % bulbColors.size]
                // Hafif hale
                lit += RoomFace(screenOval(point, haloRadius, haloRadius), color.copy(alpha = BULB_HALO_ALPHA))
                // Ampul (telin biraz altında sallanır)
                lit += RoomFace(screenOval(Offset(point.x, point.y + bulbRadius), bulbRadius, bulbRadius * BULB_STRETCH), color)
                // Sonraki ampul
                index++
            }
        }
    }
    // Teli döndür
    return wire
}

// Yıldızlı halıdaki yıldızlar: merkeze göre x, y ve boyut
private val RUG_STARS = listOf(
    // Sol üst
    Triple(-1.6f, -0.8f, 0.32f),
    // Sağ üst
    Triple(0.9f, -1.5f, 0.24f),
    // Orta
    Triple(0.2f, 0.3f, 0.4f),
    // Sol alt
    Triple(-0.9f, 1.4f, 0.26f),
    // Sağ alt
    Triple(1.7f, 0.9f, 0.3f)
)

// Halının merkezinin x'i
private const val RUG_X = 4.4f

// Halının merkezinin y'si
private const val RUG_Y = 5.2f

// Yuvarlak halının yarıçapı
private const val RUG_RADIUS = 2.6f

// Yıldızlı halının yarıçapı
private const val STARRY_RUG_RADIUS = 3.0f

// Halı iç halkasının dış halkaya oranı
private const val RUG_INNER_RATIO = 0.7f

// Halının zeminden yüksekliği (tahta çizgilerinin üstünde kalsın)
private const val RUG_Z = 0.02f

// Halıdaki yıldızların yüksekliği
private const val RUG_STAR_Z = 0.03f

// Yıldız uçlarının içe daralma oranı
private const val RUG_STAR_WAIST = 0.22f

// Duvar süslerinin duvardan öne çıkışı
private const val WALL_ART_OFFSET = 0.03f

// Duvar süsünün ön kenarı (sol duvar boyunca y)
private const val ART_Y0 = 3.0f

// Duvar süsünün arka kenarı
private const val ART_Y1 = 5.4f

// Tablonun alt kenarı
private const val ART_Z0 = 3.6f

// Tablonun üst kenarı
private const val ART_Z1 = 5.8f

// Tablo çerçevesinin kalınlığı
private const val PAINTING_MARGIN = 0.25f

// Posterin alt kenarı
private const val POSTER_Z0 = 3.3f

// Posterin üst kenarı
private const val POSTER_Z1 = 6.1f

// Poster kağıdının kenar boşluğu
private const val POSTER_MARGIN = 0.15f

// Poster güneşinin yarıçapı
private const val POSTER_SUN_RADIUS = 0.35f

// Rafın ön kenarı (sol duvar boyunca y)
private const val SHELF_Y0 = 6.2f

// Rafın arka kenarı
private const val SHELF_Y1 = 8.6f

// Duvar rafının derinliği
private const val SHELF_DEPTH = 0.75f

// Duvar rafı tahtasının yüksekliği
private const val SHELF_BOARD_Z = 4.3f

// Duvar rafı tahtasının kalınlığı
private const val SHELF_BOARD_THICKNESS = 0.15f

// Kitaplığın derinliği
private const val BOOKCASE_DEPTH = 1.0f

// Kitaplığın yüksekliği
private const val BOOKCASE_HEIGHT = 4.6f

// Kitaplık tahtalarının kalınlığı
private const val BOOKCASE_BOARD = 0.15f

// Kitaplığın kat sayısı
private const val BOOKCASE_LEVELS = 3

// Bir katın yüksekliği
private const val BOOKCASE_LEVEL_HEIGHT = 1.45f

// Yüzeylerin üst üste binmemesi için küçük öne çıkma
private const val FACE_OFFSET = 0.02f

// Küçük yaprakların yarı genişliği
private const val SMALL_LEAF_HALF_WIDTH = 0.12f

// Köşe bitkisinin x'i
private const val CORNER_PLANT_X = 0.8f

// Köşe bitkisinin y'si
private const val CORNER_PLANT_Y = 9.2f

// Köşe saksısının yüksekliği
private const val CORNER_POT_HEIGHT = 1.3f

// Köşe bitkisi yapraklarının yarı genişliği
private const val CORNER_LEAF_HALF_WIDTH = 0.26f

// Saksıdaki toprağın koyulaşma oranı
private const val SOIL_DARKEN = 0.45f

// Işık zincirinin duvar boyunca başladığı yer
private const val STRING_START = 0.4f

// Işık zincirinin duvar boyunca bittiği yer
private const val STRING_END = 9.6f

// Işık zincirinin tutturulduğu yükseklik
private const val STRING_Z = 7.15f

// Telin en çok sarktığı mesafe
private const val STRING_SAG = 0.55f

// Telin kaç parçayla çizileceği
private const val STRING_SEGMENTS = 48

// Kaç parçada bir ampul
private const val BULB_EVERY = 6

// Ampul yarıçapı (dünya birimi)
private const val BULB_RADIUS = 0.1f

// Ampulün dikey uzaması (damla gibi)
private const val BULB_STRETCH = 1.3f

// Ampul halesinin yarıçapı (dünya birimi)
private const val BULB_HALO_RADIUS = 0.32f

// Ampul halesinin saydamlığı
private const val BULB_HALO_ALPHA = 0.3f
