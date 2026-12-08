package com.rabis.yakamoz.domain.model

// Masa lambası yuvası
enum class DeskLamp(override val cost: Long, override val isEmpty: Boolean = false) : Unlockable {
    // Lamba yok
    NONE(0L, isEmpty = true),
    // Şapkalı masa lambası
    CLASSIC(30L),
    // Ay lambası
    MOON(1_600L)
}

// Masa bitkisi yuvası
enum class DeskPlant(override val cost: Long, override val isEmpty: Boolean = false) : Unlockable {
    // Bitki yok
    NONE(0L, isEmpty = true),
    // Saksı çiçeği
    POT(60L),
    // Kaktüs
    CACTUS(700L)
}

// Kitap yuvası
enum class DeskBooks(override val cost: Long, override val isEmpty: Boolean = false) : Unlockable {
    // Kitap yok
    NONE(0L, isEmpty = true),
    // Kitap yığını
    STACK(100L)
}

// Kupa yuvası
enum class DeskMug(override val cost: Long, override val isEmpty: Boolean = false) : Unlockable {
    // Kupa yok
    NONE(0L, isEmpty = true),
    // Çay kupası
    TEA(200L)
}

// Saat yuvası
enum class DeskClock(override val cost: Long, override val isEmpty: Boolean = false) : Unlockable {
    // Saat yok
    NONE(0L, isEmpty = true),
    // Masa saati
    CLOCK(450L)
}

// Süs yuvası
enum class DeskDeco(override val cost: Long, override val isEmpty: Boolean = false) : Unlockable {
    // Süs yok
    NONE(0L, isEmpty = true),
    // Mum
    CANDLE(1_200L),
    // Küre
    GLOBE(2_000L),
    // Kristal
    CRYSTAL(4_500L)
}

// Kullanıcının masası: masanın üstündeki eşyalar. Kişiyle birlikte her odaya gider.
// Firestore'da users/{uid}.desk haritasında sadece seçenek adlarıyla tutulur.
data class DeskSetup(
    // Lamba
    val lamp: DeskLamp,
    // Bitki
    val plant: DeskPlant,
    // Kitaplar
    val books: DeskBooks,
    // Kupa
    val mug: DeskMug,
    // Saat
    val clock: DeskClock,
    // Süs
    val deco: DeskDeco
) {
    // Sınıfa ait yardımcılar
    companion object {
        // Kayıtlı seçimleri puana göre çözer. Kayıt yoksa (null) veya seçim kilitliyse yuva kendiliğinden seçilir.
        fun resolve(
            // Toplam puan
            points: Long,
            // Kayıtlı lamba
            lamp: DeskLamp? = null,
            // Kayıtlı bitki
            plant: DeskPlant? = null,
            // Kayıtlı kitaplar
            books: DeskBooks? = null,
            // Kayıtlı kupa
            mug: DeskMug? = null,
            // Kayıtlı saat
            clock: DeskClock? = null,
            // Kayıtlı süs
            deco: DeskDeco? = null
        ): DeskSetup = DeskSetup(
            // Lamba
            lamp = resolveChoice(lamp, DeskLamp.entries, points),
            // Bitki
            plant = resolveChoice(plant, DeskPlant.entries, points),
            // Kitaplar
            books = resolveChoice(books, DeskBooks.entries, points),
            // Kupa
            mug = resolveChoice(mug, DeskMug.entries, points),
            // Saat
            clock = resolveChoice(clock, DeskClock.entries, points),
            // Süs
            deco = resolveChoice(deco, DeskDeco.entries, points)
        )
    }
}
