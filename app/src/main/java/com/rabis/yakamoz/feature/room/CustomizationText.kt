package com.rabis.yakamoz.feature.room

import androidx.annotation.StringRes
import com.rabis.yakamoz.R
import com.rabis.yakamoz.domain.model.AvatarAccessory
import com.rabis.yakamoz.domain.model.AvatarExpression
import com.rabis.yakamoz.domain.model.AvatarEyes
import com.rabis.yakamoz.domain.model.AvatarTone
import com.rabis.yakamoz.domain.model.CustomizationSection
import com.rabis.yakamoz.domain.model.CustomizationSlot
import com.rabis.yakamoz.domain.model.DeskBooks
import com.rabis.yakamoz.domain.model.DeskClock
import com.rabis.yakamoz.domain.model.DeskDeco
import com.rabis.yakamoz.domain.model.DeskLamp
import com.rabis.yakamoz.domain.model.DeskMug
import com.rabis.yakamoz.domain.model.DeskPlant
import com.rabis.yakamoz.domain.model.RoomCornerPlant
import com.rabis.yakamoz.domain.model.RoomLights
import com.rabis.yakamoz.domain.model.RoomBoard
import com.rabis.yakamoz.domain.model.RoomRug
import com.rabis.yakamoz.domain.model.RoomShelf
import com.rabis.yakamoz.domain.model.RoomWall
import com.rabis.yakamoz.domain.model.RoomWallArt
import com.rabis.yakamoz.domain.model.Unlockable

// Özelleştirme bölümlerinin, yuvalarının ve seçeneklerinin ekrandaki adları (strings.xml'den)

// Bölümün sekme adı
@StringRes
fun CustomizationSection.titleRes(): Int = when (this) {
    // "Avatar"
    CustomizationSection.AVATAR -> R.string.room_editor_section_avatar
    // "Masa"
    CustomizationSection.DESK -> R.string.room_editor_section_desk
    // "Oda"
    CustomizationSection.ROOM -> R.string.room_editor_section_room
}

// Yuvanın başlığı
@StringRes
fun CustomizationSlot.titleRes(): Int = when (this) {
    // "Renk tonu"
    CustomizationSlot.TONE -> R.string.avatar_slot_tone
    // "Gözler"
    CustomizationSlot.EYES -> R.string.avatar_slot_eyes
    // "İfade"
    CustomizationSlot.EXPRESSION -> R.string.avatar_slot_expression
    // "Aksesuar"
    CustomizationSlot.ACCESSORY -> R.string.avatar_slot_accessory
    // "Lamba"
    CustomizationSlot.LAMP -> R.string.desk_slot_lamp
    // "Bitki"
    CustomizationSlot.PLANT -> R.string.desk_slot_plant
    // "Kitaplar"
    CustomizationSlot.BOOKS -> R.string.desk_slot_books
    // "Kupa"
    CustomizationSlot.MUG -> R.string.desk_slot_mug
    // "Saat"
    CustomizationSlot.CLOCK -> R.string.desk_slot_clock
    // "Süs"
    CustomizationSlot.DECO -> R.string.desk_slot_deco
    // "Duvar rengi"
    CustomizationSlot.WALL -> R.string.room_slot_wall
    // "Halı"
    CustomizationSlot.RUG -> R.string.room_slot_rug
    // "Duvar süsü"
    CustomizationSlot.WALL_ART -> R.string.room_slot_wall_art
    // "Raf"
    CustomizationSlot.SHELF -> R.string.room_slot_shelf
    // "Köşe bitkisi"
    CustomizationSlot.CORNER_PLANT -> R.string.room_slot_corner_plant
    // "Işıklar"
    CustomizationSlot.LIGHTS -> R.string.room_slot_lights
    // "Pano"
    CustomizationSlot.BOARD -> R.string.room_slot_board
}

// Seçeneğin adı. Boş seçenekler (yuvayı boş bırakanlar) "Yok" diye görünür.
@StringRes
fun Enum<*>.optionLabelRes(): Int = when {
    // Boş seçenek
    this is Unlockable && isEmpty -> R.string.room_option_none
    // Avatar seçenekleri
    this is AvatarTone -> toneLabel(this)
    // Göz
    this is AvatarEyes -> eyesLabel(this)
    // İfade
    this is AvatarExpression -> expressionLabel(this)
    // Aksesuar
    this is AvatarAccessory -> accessoryLabel(this)
    // Masa eşyaları
    this is DeskLamp || this is DeskPlant || this is DeskBooks || this is DeskMug || this is DeskClock || this is DeskDeco -> deskLabel(this)
    // Oda eşyaları
    else -> roomLabel(this)
}

// Ton adları
private fun toneLabel(tone: AvatarTone): Int = when (tone) {
    // "Yumuşak"
    AvatarTone.SOFT -> R.string.avatar_tone_soft
    // "Parlak"
    AvatarTone.BRIGHT -> R.string.avatar_tone_bright
    // "Derin"
    AvatarTone.DEEP -> R.string.avatar_tone_deep
    // "Pastel"
    AvatarTone.PASTEL -> R.string.avatar_tone_pastel
}

// Göz adları
private fun eyesLabel(eyes: AvatarEyes): Int = when (eyes) {
    // "Yuvarlak"
    AvatarEyes.ROUND -> R.string.avatar_eyes_round
    // "Işıltılı"
    AvatarEyes.SPARKLE -> R.string.avatar_eyes_sparkle
    // "Mutlu"
    AvatarEyes.HAPPY -> R.string.avatar_eyes_happy
}

// İfade adları
private fun expressionLabel(expression: AvatarExpression): Int = when (expression) {
    // "Gülümseme"
    AvatarExpression.SMILE -> R.string.avatar_expression_smile
    // "Kahkaha"
    AvatarExpression.GRIN -> R.string.avatar_expression_grin
    // "Sakin"
    AvatarExpression.CALM -> R.string.avatar_expression_calm
}

// Aksesuar adları
private fun accessoryLabel(accessory: AvatarAccessory): Int = when (accessory) {
    // "Yok"
    AvatarAccessory.NONE -> R.string.room_option_none
    // "Yaprak"
    AvatarAccessory.LEAF -> R.string.avatar_accessory_leaf
    // "Fiyonk"
    AvatarAccessory.BOW -> R.string.avatar_accessory_bow
    // "Yıldız"
    AvatarAccessory.STAR -> R.string.avatar_accessory_star
    // "Gözlük"
    AvatarAccessory.GLASSES -> R.string.avatar_accessory_glasses
    // "Kulaklık"
    AvatarAccessory.HEADPHONES -> R.string.avatar_accessory_headphones
}

// Masa eşyalarının adları
private fun deskLabel(option: Enum<*>): Int = when (option) {
    // "Masa lambası"
    DeskLamp.CLASSIC -> R.string.desk_lamp_classic
    // "Ay lambası"
    DeskLamp.MOON -> R.string.desk_lamp_moon
    // "Saksı çiçeği"
    DeskPlant.POT -> R.string.desk_plant_pot
    // "Kaktüs"
    DeskPlant.CACTUS -> R.string.desk_plant_cactus
    // "Kitap yığını"
    DeskBooks.STACK -> R.string.desk_books_stack
    // "Çay kupası"
    DeskMug.TEA -> R.string.desk_mug_tea
    // "Masa saati"
    DeskClock.CLOCK -> R.string.desk_clock_clock
    // "Mum"
    DeskDeco.CANDLE -> R.string.desk_deco_candle
    // "Küre"
    DeskDeco.GLOBE -> R.string.desk_deco_globe
    // "Kristal"
    DeskDeco.CRYSTAL -> R.string.desk_deco_crystal
    // Boş seçenekler
    else -> R.string.room_option_none
}

// Oda eşyalarının adları
private fun roomLabel(option: Enum<*>): Int = when (option) {
    // "Tema rengi"
    RoomWall.THEME -> R.string.room_wall_theme
    // "Sıcak"
    RoomWall.WARM -> R.string.room_wall_warm
    // "Serin"
    RoomWall.COOL -> R.string.room_wall_cool
    // "Derin"
    RoomWall.DEEP -> R.string.room_wall_deep
    // "Yuvarlak halı"
    RoomRug.ROUND -> R.string.room_rug_round
    // "Yıldızlı halı"
    RoomRug.STARRY -> R.string.room_rug_starry
    // "Tablo"
    RoomWallArt.PAINTING -> R.string.room_wall_art_painting
    // "Poster"
    RoomWallArt.POSTER -> R.string.room_wall_art_poster
    // "Duvar rafı"
    RoomShelf.WALL_SHELF -> R.string.room_shelf_wall
    // "Kitaplık"
    RoomShelf.BOOKCASE -> R.string.room_shelf_bookcase
    // "Köşe bitkisi"
    RoomCornerPlant.PLANT -> R.string.room_corner_plant
    // "Yakamoz ışıkları"
    RoomLights.STRING -> R.string.room_lights_string
    // "Mantar pano"
    RoomBoard.CORK -> R.string.room_board_cork
    // Boş seçenekler
    else -> R.string.room_option_none
}
