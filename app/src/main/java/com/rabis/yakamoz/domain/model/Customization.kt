package com.rabis.yakamoz.domain.model

// "Odamı düzenle" ekranının üç bölümü. Odaya uzun basınca basılan yere göre ekran bu bölümle açılır.
enum class CustomizationSection {
    // Avatar: ton, göz, ifade ve aksesuar
    AVATAR,
    // Masa: masanın üstündeki eşyalar (kişiyle birlikte her odaya gider)
    DESK,
    // Oda: duvar rengi ve odadaki eşyalar (sadece kişisel odada)
    ROOM
}

// Özelleştirilebilen her yuva, bölümü ve seçenekleri. Seçenekler puan eşiğine göre sıralıdır.
// Ton, göz ve ifade baştan açıktır (eşik 0); aksesuarlar, masa ve oda eşyaları puanla açılır.
enum class CustomizationSlot(
    // Yuvanın bölümü
    val section: CustomizationSection,
    // Yuvanın seçenekleri
    val options: List<Enum<*>>
) {
    // Avatarın renk tonu
    TONE(CustomizationSection.AVATAR, AvatarTone.entries),
    // Avatarın gözleri
    EYES(CustomizationSection.AVATAR, AvatarEyes.entries),
    // Avatarın ifadesi
    EXPRESSION(CustomizationSection.AVATAR, AvatarExpression.entries),
    // Avatarın aksesuarı
    ACCESSORY(CustomizationSection.AVATAR, AvatarAccessory.entries.sortedBy { it.cost }),
    // Masa lambası
    LAMP(CustomizationSection.DESK, DeskLamp.entries),
    // Masa bitkisi
    PLANT(CustomizationSection.DESK, DeskPlant.entries),
    // Kitaplar
    BOOKS(CustomizationSection.DESK, DeskBooks.entries),
    // Kupa
    MUG(CustomizationSection.DESK, DeskMug.entries),
    // Saat
    CLOCK(CustomizationSection.DESK, DeskClock.entries),
    // Süs
    DECO(CustomizationSection.DESK, DeskDeco.entries),
    // Duvar rengi
    WALL(CustomizationSection.ROOM, RoomWall.entries),
    // Halı
    RUG(CustomizationSection.ROOM, RoomRug.entries),
    // Duvar süsü
    WALL_ART(CustomizationSection.ROOM, RoomWallArt.entries),
    // Raf
    SHELF(CustomizationSection.ROOM, RoomShelf.entries),
    // Köşe bitkisi
    CORNER_PLANT(CustomizationSection.ROOM, RoomCornerPlant.entries),
    // Işıklar
    LIGHTS(CustomizationSection.ROOM, RoomLights.entries),
    // Mantar pano
    BOARD(CustomizationSection.ROOM, RoomBoard.entries)
}

// Bir seçeneğin açılma eşiği (puanla açılmayan seçenekler için 0)
val Enum<*>.unlockCost: Long
    // Puanla açılan bir seçenekse eşiği, değilse 0
    get() = (this as? Unlockable)?.cost ?: 0L

// Kullanıcının bütün seçimleri: avatar, masa ve oda
data class Customization(
    // Avatar
    val avatar: Avatar,
    // Masa
    val desk: DeskSetup,
    // Oda
    val room: RoomSetup,
    // Vitrindeki unvanlar (odada mantar pano varsa panoda görünür, editörde değişmez)
    val showcase: List<Title> = emptyList()
) {
    // Bir yuvada seçili olan seçenek
    fun selected(slot: CustomizationSlot): Enum<*> = when (slot) {
        // Ton
        CustomizationSlot.TONE -> avatar.tone
        // Göz
        CustomizationSlot.EYES -> avatar.eyes
        // İfade
        CustomizationSlot.EXPRESSION -> avatar.expression
        // Aksesuar
        CustomizationSlot.ACCESSORY -> avatar.accessory
        // Lamba
        CustomizationSlot.LAMP -> desk.lamp
        // Bitki
        CustomizationSlot.PLANT -> desk.plant
        // Kitaplar
        CustomizationSlot.BOOKS -> desk.books
        // Kupa
        CustomizationSlot.MUG -> desk.mug
        // Saat
        CustomizationSlot.CLOCK -> desk.clock
        // Süs
        CustomizationSlot.DECO -> desk.deco
        // Duvar rengi
        CustomizationSlot.WALL -> room.wall
        // Halı
        CustomizationSlot.RUG -> room.rug
        // Duvar süsü
        CustomizationSlot.WALL_ART -> room.wallArt
        // Raf
        CustomizationSlot.SHELF -> room.shelf
        // Köşe bitkisi
        CustomizationSlot.CORNER_PLANT -> room.cornerPlant
        // Işıklar
        CustomizationSlot.LIGHTS -> room.lights
        // Mantar pano
        CustomizationSlot.BOARD -> room.board
    }

    // Bir yuvada başka bir seçenek seçilmiş halini döndürür (seçenek o yuvaya ait değilse aynısı)
    fun with(slot: CustomizationSlot, option: Enum<*>): Customization = when {
        // Ton
        slot == CustomizationSlot.TONE && option is AvatarTone -> copy(avatar = avatar.copy(tone = option))
        // Göz
        slot == CustomizationSlot.EYES && option is AvatarEyes -> copy(avatar = avatar.copy(eyes = option))
        // İfade
        slot == CustomizationSlot.EXPRESSION && option is AvatarExpression -> copy(avatar = avatar.copy(expression = option))
        // Aksesuar
        slot == CustomizationSlot.ACCESSORY && option is AvatarAccessory -> copy(avatar = avatar.copy(accessory = option))
        // Lamba
        slot == CustomizationSlot.LAMP && option is DeskLamp -> copy(desk = desk.copy(lamp = option))
        // Bitki
        slot == CustomizationSlot.PLANT && option is DeskPlant -> copy(desk = desk.copy(plant = option))
        // Kitaplar
        slot == CustomizationSlot.BOOKS && option is DeskBooks -> copy(desk = desk.copy(books = option))
        // Kupa
        slot == CustomizationSlot.MUG && option is DeskMug -> copy(desk = desk.copy(mug = option))
        // Saat
        slot == CustomizationSlot.CLOCK && option is DeskClock -> copy(desk = desk.copy(clock = option))
        // Süs
        slot == CustomizationSlot.DECO && option is DeskDeco -> copy(desk = desk.copy(deco = option))
        // Duvar rengi
        slot == CustomizationSlot.WALL && option is RoomWall -> copy(room = room.copy(wall = option))
        // Halı
        slot == CustomizationSlot.RUG && option is RoomRug -> copy(room = room.copy(rug = option))
        // Duvar süsü
        slot == CustomizationSlot.WALL_ART && option is RoomWallArt -> copy(room = room.copy(wallArt = option))
        // Raf
        slot == CustomizationSlot.SHELF && option is RoomShelf -> copy(room = room.copy(shelf = option))
        // Köşe bitkisi
        slot == CustomizationSlot.CORNER_PLANT && option is RoomCornerPlant -> copy(room = room.copy(cornerPlant = option))
        // Işıklar
        slot == CustomizationSlot.LIGHTS && option is RoomLights -> copy(room = room.copy(lights = option))
        // Mantar pano
        slot == CustomizationSlot.BOARD && option is RoomBoard -> copy(room = room.copy(board = option))
        // Eşleşmeyen seçenek: değişiklik yok
        else -> this
    }
}

// Puanla açılan bütün eşyalar (yuvasıyla birlikte), eşiğe göre sıralı. "Yok" ve baştan açık seçenekler dahil değil.
val ALL_UNLOCKABLES: List<Pair<CustomizationSlot, Unlockable>> = CustomizationSlot.entries
    // Her yuvanın puanla açılan seçenekleri
    .flatMap { slot -> slot.options.filterIsInstance<Unlockable>().filter { it.cost > 0 }.map { slot to it } }
    // Eşiğe göre sırala
    .sortedBy { it.second.cost }
