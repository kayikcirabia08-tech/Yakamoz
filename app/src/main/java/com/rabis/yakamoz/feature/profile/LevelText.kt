package com.rabis.yakamoz.feature.profile

import androidx.annotation.StringRes
import com.rabis.yakamoz.R
import com.rabis.yakamoz.domain.model.Element
import com.rabis.yakamoz.domain.model.Level

// Seviyenin elemente göre adı (ör. Ateş 2. seviye "Kor", Su 2. seviye "Pınar")
@StringRes
fun Level.nameRes(element: Element): Int = when (element) {
    // Ateş: Kıvılcım, Kor, Alev, Ocak, Yanardağ
    Element.FIRE -> FIRE_LEVELS[ordinal]
    // Su: Damla, Pınar, Dere, Irmak, Derya
    Element.WATER -> WATER_LEVELS[ordinal]
    // Toprak: Tohum, Filiz, Fidan, Ağaç, Çınar
    Element.EARTH -> EARTH_LEVELS[ordinal]
    // Hava: Esinti, Meltem, Rüzgar, Poyraz, Fırtına
    Element.AIR -> AIR_LEVELS[ordinal]
}

// Ateş seviye adları (1'den 5'e)
private val FIRE_LEVELS = listOf(R.string.level_fire_1, R.string.level_fire_2, R.string.level_fire_3, R.string.level_fire_4, R.string.level_fire_5)

// Su seviye adları
private val WATER_LEVELS = listOf(R.string.level_water_1, R.string.level_water_2, R.string.level_water_3, R.string.level_water_4, R.string.level_water_5)

// Toprak seviye adları
private val EARTH_LEVELS = listOf(R.string.level_earth_1, R.string.level_earth_2, R.string.level_earth_3, R.string.level_earth_4, R.string.level_earth_5)

// Hava seviye adları
private val AIR_LEVELS = listOf(R.string.level_air_1, R.string.level_air_2, R.string.level_air_3, R.string.level_air_4, R.string.level_air_5)
