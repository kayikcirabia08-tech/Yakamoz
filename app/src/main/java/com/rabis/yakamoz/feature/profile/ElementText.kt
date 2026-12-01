package com.rabis.yakamoz.feature.profile

import androidx.annotation.StringRes
import com.rabis.yakamoz.R
import com.rabis.yakamoz.domain.model.Element

// Elementin strings.xml'deki adı
val Element.nameRes: Int
    // Dönen değer bir metin kaynağı kimliğidir
    @StringRes
    // Elemente göre doğru metni seç
    get() = when (this) {
        // "Ateş"
        Element.FIRE -> R.string.element_fire
        // "Su"
        Element.WATER -> R.string.element_water
        // "Toprak"
        Element.EARTH -> R.string.element_earth
        // "Hava"
        Element.AIR -> R.string.element_air
    }

// Elementin strings.xml'deki kısa açıklaması
val Element.descriptionRes: Int
    // Dönen değer bir metin kaynağı kimliğidir
    @StringRes
    // Elemente göre doğru metni seç
    get() = when (this) {
        // "Tutkulu ve kararlı..."
        Element.FIRE -> R.string.element_fire_description
        // "Sakin ve uyumlu..."
        Element.WATER -> R.string.element_water_description
        // "Sabırlı ve istikrarlı..."
        Element.EARTH -> R.string.element_earth_description
        // "Meraklı ve özgür..."
        Element.AIR -> R.string.element_air_description
    }
