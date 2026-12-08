package com.rabis.yakamoz.core.room

import androidx.compose.ui.graphics.Path

// Odanın kabuğu: zemin, tahta çizgileri ve iki duvar. Her odada (kişisel ve ileride ortak) aynıdır.
// Duvarların rengi paletten gelir; kişisel odada kullanıcının seçtiği duvar rengi palete önceden uygulanır.
internal class RoomShell(
    // Zemin (tahta çizgilerinden önce çizilir)
    val floor: List<RoomFace>,
    // Zemin tahtalarının çizgileri
    val planks: Path,
    // Duvarlar
    val walls: List<RoomFace>
)

// Odanın kabuğunu oluşturur (boyut veya renkler değişince bir kez)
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
    // Duvar yüzeyleri
    val walls = mutableListOf<RoomFace>()
    // Sağ duvar (pencereli): iç yüzü bize bakar
    walls.addBox(p, -t, -t, -t, ROOM_SIZE, 0f, WALL_HEIGHT, top = c.wallCap, front = c.wallRight, side = c.wallEdge)
    // Sol duvar: iç yüzü bize bakar (sağ duvardan sonra çizilir, köşeyi o kapatır)
    walls.addBox(p, -t, 0f, -t, 0f, ROOM_SIZE, WALL_HEIGHT, top = c.wallCap, front = c.wallEdge, side = c.wallLeft)
    // Kabuğu döndür
    return RoomShell(floor = floor, planks = planks, walls = walls)
}

// Pencere çerçevesi ve pervazı: dört kenar, ortada artı şeklinde çıtalar, altta çıkıntılı pervaz.
// Pencereden görünen sahneden sonra çizilir.
internal fun buildWindowFrame(p: IsoProjection, c: RoomPalette): List<RoomFace> {
    // Yüzey listesi
    val faces = mutableListOf<RoomFace>()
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
    // Listeyi döndür
    return faces
}

// Pencerenin sol kenarı (sağ duvar boyunca x)
internal const val WINDOW_X0 = 3.0f

// Pencerenin sağ kenarı
internal const val WINDOW_X1 = 7.0f

// Pencerenin alt kenarı (yükseklik)
internal const val WINDOW_Z0 = 3.4f

// Pencerenin üst kenarı
internal const val WINDOW_Z1 = 6.6f

// Pencere çerçevesinin kalınlığı
private const val WINDOW_BAR = 0.2f

// Pencere çerçevesinin duvardan öne çıkışı
private const val WINDOW_DEPTH = 0.12f

// Pervazın duvardan öne çıkışı
private const val SILL_DEPTH = 0.45f

// Zemin tahtası sayısı
private const val PLANK_COUNT = 8
