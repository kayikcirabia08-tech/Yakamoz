package com.rabis.yakamoz.domain.model

// Duvar rengi yuvası (renkler temadan türetilir)
enum class RoomWall(override val cost: Long, override val isEmpty: Boolean = false) : Unlockable {
    // Temanın kendi duvar rengi
    THEME(0L),
    // Sıcak (vurgu tonunda)
    WARM(250L),
    // Serin (ikincil tonda)
    COOL(900L),
    // Derin (ana renk tonunda)
    DEEP(3_000L)
}

// Halı yuvası
enum class RoomRug(override val cost: Long, override val isEmpty: Boolean = false) : Unlockable {
    // Halı yok
    NONE(0L, isEmpty = true),
    // Yuvarlak halı
    ROUND(80L),
    // Yıldızlı halı
    STARRY(1_400L)
}

// Duvar süsü yuvası
enum class RoomWallArt(override val cost: Long, override val isEmpty: Boolean = false) : Unlockable {
    // Duvar boş
    NONE(0L, isEmpty = true),
    // Tablo
    PAINTING(160L),
    // Poster
    POSTER(600L)
}

// Raf yuvası
enum class RoomShelf(override val cost: Long, override val isEmpty: Boolean = false) : Unlockable {
    // Raf yok
    NONE(0L, isEmpty = true),
    // Duvar rafı
    WALL_SHELF(350L),
    // Kitaplık
    BOOKCASE(2_400L)
}

// Köşe bitkisi yuvası
enum class RoomCornerPlant(override val cost: Long, override val isEmpty: Boolean = false) : Unlockable {
    // Bitki yok
    NONE(0L, isEmpty = true),
    // Köşe bitkisi
    PLANT(3_500L)
}

// Işık yuvası
enum class RoomLights(override val cost: Long, override val isEmpty: Boolean = false) : Unlockable {
    // Işık yok
    NONE(0L, isEmpty = true),
    // Yakamoz ışıkları (duvarda zincir ışık)
    STRING(6_000L)
}

// Mantar pano yuvası: vitrindeki unvan çıkartmaları panoya iğneyle tutturulmuş görünür
enum class RoomBoard(override val cost: Long, override val isEmpty: Boolean = false) : Unlockable {
    // Pano yok
    NONE(0L, isEmpty = true),
    // Mantar pano
    CORK(350L)
}

// Kullanıcının odası: duvar rengi ve odadaki eşyalar. Sadece kişisel odada görünür;
// ortak odaların duvarları konteynerin kendisine aittir.
// Firestore'da users/{uid}.room haritasında sadece seçenek adlarıyla tutulur.
data class RoomSetup(
    // Duvar rengi
    val wall: RoomWall,
    // Halı
    val rug: RoomRug,
    // Duvar süsü
    val wallArt: RoomWallArt,
    // Raf
    val shelf: RoomShelf,
    // Köşe bitkisi
    val cornerPlant: RoomCornerPlant,
    // Işıklar
    val lights: RoomLights,
    // Mantar pano
    val board: RoomBoard
) {
    // Sınıfa ait yardımcılar
    companion object {
        // Kayıtlı seçimleri puana göre çözer. Kayıt yoksa (null) veya seçim kilitliyse yuva kendiliğinden seçilir.
        fun resolve(
            // Toplam puan
            points: Long,
            // Kayıtlı duvar rengi
            wall: RoomWall? = null,
            // Kayıtlı halı
            rug: RoomRug? = null,
            // Kayıtlı duvar süsü
            wallArt: RoomWallArt? = null,
            // Kayıtlı raf
            shelf: RoomShelf? = null,
            // Kayıtlı köşe bitkisi
            cornerPlant: RoomCornerPlant? = null,
            // Kayıtlı ışıklar
            lights: RoomLights? = null,
            // Kayıtlı pano
            board: RoomBoard? = null
        ): RoomSetup = RoomSetup(
            // Duvar rengi (boş seçeneği yok, kendiliğinden tema rengi gelir)
            wall = resolveChoice(wall, RoomWall.entries, points),
            // Halı
            rug = resolveChoice(rug, RoomRug.entries, points),
            // Duvar süsü
            wallArt = resolveChoice(wallArt, RoomWallArt.entries, points),
            // Raf
            shelf = resolveChoice(shelf, RoomShelf.entries, points),
            // Köşe bitkisi
            cornerPlant = resolveChoice(cornerPlant, RoomCornerPlant.entries, points),
            // Işıklar
            lights = resolveChoice(lights, RoomLights.entries, points),
            // Mantar pano
            board = resolveChoice(board, RoomBoard.entries, points)
        )
    }
}
