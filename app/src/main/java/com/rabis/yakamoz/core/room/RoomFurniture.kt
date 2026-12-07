package com.rabis.yakamoz.core.room

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import com.rabis.yakamoz.core.avatar.addLeaf
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Odanın kabuğu: zemin, tahta çizgileri, halı ve iki duvar. Pencerenin arkasında kalan her şey.
internal class RoomShell(
    // Zemin (tahta çizgilerinden önce çizilir)
    val floor: List<RoomFace>,
    // Zemin tahtalarının çizgileri
    val planks: Path,
    // Halı ve duvarlar (tahta çizgilerinden sonra çizilir)
    val walls: List<RoomFace>
)

// Odanın kabuğunu oluşturur (boyut veya tema değişince bir kez)
internal fun buildRoomShell(p: IsoProjection, c: RoomPalette): RoomShell {
    // Duvar ve zemin kalınlığı
    val t = WALL_THICKNESS
    // Zemin yüzeyleri
    val floor = mutableListOf<RoomFace>()
    // Zemin: ince bir döşeme kutusu
    floor.addBox(p, 0f, 0f, -t, ROOM_SIZE, ROOM_SIZE, 0f, top = c.floor, front = c.floorEdge, side = c.darken(c.floorEdge, SIDE_DARKEN))
    // Tahta çizgileri: zemin boyunca x yönünde paralel çizgiler
    val planks = Path().apply {
        // Her tahta aralığı için
        for (i in 1 until PLANK_COUNT) {
            // Çizginin y konumu
            val y = i * ROOM_SIZE / PLANK_COUNT
            // Çizginin başı
            val start = p.point(0f, y, 0f)
            // Çizginin sonu
            val end = p.point(ROOM_SIZE, y, 0f)
            // Başa git
            moveTo(start.x, start.y)
            // Sona çiz
            lineTo(end.x, end.y)
        }
    }
    // Halı ve duvar yüzeyleri
    val walls = mutableListOf<RoomFace>()
    // Yuvarlak halı (zeminde daire, ekranda elips görünür)
    walls += RoomFace(floorCircle(p, RUG_X, RUG_Y, RUG_RADIUS), c.rug)
    // Halının iç halkası
    walls += RoomFace(floorCircle(p, RUG_X, RUG_Y, RUG_RADIUS * RUG_INNER_RATIO), c.rugInner)
    // Sağ duvar (pencereli): iç yüzü bize bakar
    walls.addBox(p, -t, -t, -t, ROOM_SIZE, 0f, WALL_HEIGHT, top = c.wallCap, front = c.wallRight, side = c.wallEdge)
    // Sol duvar: iç yüzü bize bakar (sağ duvardan sonra çizilir, köşeyi o kapatır)
    walls.addBox(p, -t, 0f, -t, 0f, ROOM_SIZE, WALL_HEIGHT, top = c.wallCap, front = c.wallEdge, side = c.wallLeft)
    // Kabuğu döndür
    return RoomShell(floor = floor, planks = planks, walls = walls)
}

// Pencerenin önündeki ve odadaki eşyaları oluşturur: pencere çerçevesi, tablo, masa, lamba, saksı, kitaplar ve sandalye.
// Liste çizim sırasındadır: arkadakiler önce, öndekiler sonra.
internal fun buildFurniture(
    // İzometrik dönüşüm
    p: IsoProjection,
    // Oda renkleri
    c: RoomPalette,
    // Lamba yanıyor mu
    lampOn: Boolean
): List<RoomFace> {
    // Yüzey listesi
    val faces = mutableListOf<RoomFace>()
    // Pencere çerçevesi (sağ duvarda, duvardan çok az önde)
    addWindowFrame(faces, p, c)
    // Sol duvardaki tablo
    addPoster(faces, p, c)
    // Masa
    addDesk(faces, p, c)
    // Masa lambası
    addLamp(faces, p, c, lampOn)
    // Saksı çiçeği
    addPlant(faces, p, c)
    // Kitap yığını
    addBooks(faces, p, c)
    // Sandalye
    addChair(faces, p, c)
    // Listeyi döndür
    return faces
}

// Pencere çerçevesi ve pervazı: dört kenar, ortada artı şeklinde çıtalar, altta çıkıntılı pervaz
private fun addWindowFrame(faces: MutableList<RoomFace>, p: IsoProjection, c: RoomPalette) {
    // Çerçeve kalınlığı
    val b = WINDOW_BAR
    // Duvardan öne çıkma
    val d = WINDOW_DEPTH
    // Çerçeve rengi
    val frame = c.wallCap
    // Çerçevenin yan yüzü
    val frameSide = c.darken(c.wallCap, SIDE_DARKEN)
    // Üst kenar
    faces.addBox(p, WINDOW_X0 - b, 0f, WINDOW_Z1, WINDOW_X1 + b, d, WINDOW_Z1 + b, frame, frameSide, frameSide)
    // Sol kenar
    faces.addBox(p, WINDOW_X0 - b, 0f, WINDOW_Z0, WINDOW_X0, d, WINDOW_Z1, frame, frameSide, frameSide)
    // Sağ kenar
    faces.addBox(p, WINDOW_X1, 0f, WINDOW_Z0, WINDOW_X1 + b, d, WINDOW_Z1, frame, frameSide, frameSide)
    // Dikey orta çıta
    val midX = (WINDOW_X0 + WINDOW_X1) / 2f
    // Dikey çıtayı ekle
    faces.addBox(p, midX - b / 2f, 0f, WINDOW_Z0, midX + b / 2f, d / 2f, WINDOW_Z1, frame, frameSide, frameSide)
    // Yatay orta çıta
    val midZ = (WINDOW_Z0 + WINDOW_Z1) / 2f
    // Yatay çıtayı ekle
    faces.addBox(p, WINDOW_X0, 0f, midZ - b / 2f, WINDOW_X1, d / 2f, midZ + b / 2f, frame, frameSide, frameSide)
    // Pervaz: pencerenin altında öne çıkan raf
    faces.addBox(p, WINDOW_X0 - b * 2f, 0f, WINDOW_Z0 - b, WINDOW_X1 + b * 2f, SILL_DEPTH, WINDOW_Z0, frame, frameSide, c.darken(frame, EDGE_DARKEN))
}

// Sol duvardaki küçük tablo: çerçeve ve içinde bir resim
private fun addPoster(faces: MutableList<RoomFace>, p: IsoProjection, c: RoomPalette) {
    // Duvardan çok az önde
    val x = POSTER_OFFSET
    // Çerçeve
    faces += RoomFace(
        // Sol duvar düzleminde dörtgen
        p.quad(p.point(x, POSTER_Y0, POSTER_Z1), p.point(x, POSTER_Y1, POSTER_Z1), p.point(x, POSTER_Y1, POSTER_Z0), p.point(x, POSTER_Y0, POSTER_Z0)),
        // Çerçeve rengi
        c.posterFrame
    )
    // Resim için iç boşluk
    val m = POSTER_MARGIN
    // Resim
    faces += RoomFace(
        // Çerçevenin içinde daha küçük dörtgen
        p.quad(
            // Sol üst
            p.point(x, POSTER_Y0 + m, POSTER_Z1 - m),
            // Sağ üst
            p.point(x, POSTER_Y1 - m, POSTER_Z1 - m),
            // Sağ alt
            p.point(x, POSTER_Y1 - m, POSTER_Z0 + m),
            // Sol alt
            p.point(x, POSTER_Y0 + m, POSTER_Z0 + m)
        ),
        // Resim rengi
        c.posterArt
    )
}

// Masa: dört ayak ve kalın bir üst tabla
private fun addDesk(faces: MutableList<RoomFace>, p: IsoProjection, c: RoomPalette) {
    // Ayakların ön yüzü
    val legFront = c.darken(c.wood, SIDE_DARKEN)
    // Ayakların yan yüzü
    val legSide = c.darken(c.wood, EDGE_DARKEN)
    // Arka sol ayak
    faces.addBox(p, 2.5f, 0.3f, 0f, 2.8f, 0.6f, DESK_TOP_Z - DESK_THICKNESS, c.wood, legFront, legSide)
    // Arka sağ ayak
    faces.addBox(p, 8.4f, 0.3f, 0f, 8.7f, 0.6f, DESK_TOP_Z - DESK_THICKNESS, c.wood, legFront, legSide)
    // Ön sol ayak
    faces.addBox(p, 2.5f, 1.95f, 0f, 2.8f, 2.25f, DESK_TOP_Z - DESK_THICKNESS, c.wood, legFront, legSide)
    // Ön sağ ayak
    faces.addBox(p, 8.4f, 1.95f, 0f, 8.7f, 2.25f, DESK_TOP_Z - DESK_THICKNESS, c.wood, legFront, legSide)
    // Tabla
    faces.addBox(p, 2.4f, 0.15f, DESK_TOP_Z - DESK_THICKNESS, 8.8f, 2.4f, DESK_TOP_Z, c.woodTop, c.wood, legFront)
}

// Masa lambası: taban, ince gövde, altta ampul ve üstte koni biçimli şapka
private fun addLamp(faces: MutableList<RoomFace>, p: IsoProjection, c: RoomPalette, lampOn: Boolean) {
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
        // Elips yolu
        Path().apply {
            // Şapkanın alt genişliği kadar elips
            addOval(Rect(bottom.x - LAMP_SHADE_BOTTOM_HALF * u, bottom.y - LAMP_BULB_HALF_HEIGHT * u, bottom.x + LAMP_SHADE_BOTTOM_HALF * u, bottom.y + LAMP_BULB_HALF_HEIGHT * u))
        },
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

// Saksı çiçeği: kutu saksı, üstünde toprak ve yelpaze gibi açılan yapraklar
private fun addPlant(faces: MutableList<RoomFace>, p: IsoProjection, c: RoomPalette) {
    // Saksının üstü (toprak rengi gibi koyu)
    val soil = c.darken(c.pot, SOIL_DARKEN)
    // Saksı
    faces.addBox(p, PLANT_X - 0.4f, PLANT_Y - 0.4f, DESK_TOP_Z, PLANT_X + 0.4f, PLANT_Y + 0.4f, PLANT_POT_TOP_Z, soil, c.pot, c.darken(c.pot, SIDE_DARKEN))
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

// Üç kitaplık yığın, her biri biraz kaymış
private fun addBooks(faces: MutableList<RoomFace>, p: IsoProjection, c: RoomPalette) {
    // Alttaki kitap
    faces.addBox(p, 6.8f, 0.5f, DESK_TOP_Z, 8.2f, 1.6f, DESK_TOP_Z + 0.32f, c.bookA, c.darken(c.bookA, SIDE_DARKEN), c.darken(c.bookA, EDGE_DARKEN))
    // Ortadaki kitap
    faces.addBox(p, 6.95f, 0.62f, DESK_TOP_Z + 0.32f, 8.05f, 1.5f, DESK_TOP_Z + 0.58f, c.bookB, c.darken(c.bookB, SIDE_DARKEN), c.darken(c.bookB, EDGE_DARKEN))
    // Üstteki kitap
    faces.addBox(p, 6.85f, 0.55f, DESK_TOP_Z + 0.58f, 8.15f, 1.55f, DESK_TOP_Z + 0.86f, c.bookC, c.darken(c.bookC, SIDE_DARKEN), c.darken(c.bookC, EDGE_DARKEN))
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

// Zeminde verilen merkez ve yarıçapta bir daire (ekranda elips görünür)
private fun floorCircle(p: IsoProjection, cx: Float, cy: Float, radius: Float): Path = Path().apply {
    // Dairenin çevresindeki her nokta için
    for (i in 0..CIRCLE_SEGMENTS) {
        // Noktanın açısı
        val angle = i * 2.0 * PI / CIRCLE_SEGMENTS
        // Noktanın ekrandaki konumu
        val point = p.point(cx + radius * cos(angle).toFloat(), cy + radius * sin(angle).toFloat(), RUG_Z)
        // İlk noktaysa oradan başla, değilse çizgi çek
        if (i == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
    }
    // Kapat
    close()
}

// Pencerenin sol kenarı (sağ duvar boyunca x)
internal const val WINDOW_X0 = 3.0f

// Pencerenin sağ kenarı
internal const val WINDOW_X1 = 7.0f

// Pencerenin alt kenarı (yükseklik)
internal const val WINDOW_Z0 = 3.4f

// Pencerenin üst kenarı
internal const val WINDOW_Z1 = 6.6f

// Avatarın oturduğu noktanın x'i (oturağın ortası)
internal const val SEAT_X = 4.2f

// Avatarın oturduğu noktanın y'si (oturağın ortasının biraz önü)
internal const val SEAT_Y = 4.6f

// Oturağın üst yüksekliği
internal const val SEAT_Z = 1.6f

// Lambanın x konumu
internal const val LAMP_X = 3.5f

// Lambanın y konumu
internal const val LAMP_Y = 0.8f

// Lamba şapkasının alt yüksekliği (ışığın çıktığı yer)
internal const val LAMP_SHADE_BOTTOM_Z = 4.2f

// Avatarın genişliği (dünya birimi)
internal const val AVATAR_WIDTH_UNITS = 3.2f

// Masa tablasının üst yüksekliği
private const val DESK_TOP_Z = 2.8f

// Masa tablasının kalınlığı
private const val DESK_THICKNESS = 0.3f

// Lamba şapkasının üst yüksekliği
private const val LAMP_SHADE_TOP_Z = 4.9f

// Lamba şapkasının üstteki yarı genişliği (dünya birimi)
private const val LAMP_SHADE_TOP_HALF = 0.3f

// Lamba şapkasının alttaki yarı genişliği
private const val LAMP_SHADE_BOTTOM_HALF = 0.7f

// Ampul elipsinin yarı yüksekliği
private const val LAMP_BULB_HALF_HEIGHT = 0.22f

// Saksının x konumu
private const val PLANT_X = 5.6f

// Saksının y konumu
private const val PLANT_Y = 0.85f

// Saksının üst yüksekliği
private const val PLANT_POT_TOP_Z = 3.5f

// Yaprakların yarı genişliği
private const val LEAF_HALF_WIDTH = 0.16f

// Sandalye oturağının kalınlığı
private const val CHAIR_SEAT_THICKNESS = 0.25f

// Sandalye sırtlığının üst yüksekliği
private const val CHAIR_BACK_TOP_Z = 3.4f

// Pencere çerçevesinin kalınlığı
private const val WINDOW_BAR = 0.2f

// Pencere çerçevesinin duvardan öne çıkışı
private const val WINDOW_DEPTH = 0.12f

// Pervazın duvardan öne çıkışı
private const val SILL_DEPTH = 0.45f

// Tablonun duvardan öne çıkışı
private const val POSTER_OFFSET = 0.03f

// Tablonun ön kenarı (sol duvar boyunca y)
private const val POSTER_Y0 = 3.0f

// Tablonun arka kenarı
private const val POSTER_Y1 = 5.4f

// Tablonun alt kenarı
private const val POSTER_Z0 = 3.6f

// Tablonun üst kenarı
private const val POSTER_Z1 = 5.8f

// Tablo çerçevesinin kalınlığı
private const val POSTER_MARGIN = 0.25f

// Halının merkezinin x'i
private const val RUG_X = 4.4f

// Halının merkezinin y'si
private const val RUG_Y = 5.2f

// Halının yarıçapı
private const val RUG_RADIUS = 2.6f

// Halı iç halkasının dış halkaya oranı
private const val RUG_INNER_RATIO = 0.7f

// Halının zeminden yüksekliği (tahta çizgilerinin üstünde kalsın)
private const val RUG_Z = 0.02f

// Dairenin kaç parçayla çizileceği
private const val CIRCLE_SEGMENTS = 32

// Zemin tahtası sayısı
private const val PLANK_COUNT = 8

// Yan yüzlerin koyulaşma oranı
private const val SIDE_DARKEN = 0.15f

// Kenar yüzlerin koyulaşma oranı
private const val EDGE_DARKEN = 0.28f

// Saksıdaki toprağın koyulaşma oranı
private const val SOIL_DARKEN = 0.45f
