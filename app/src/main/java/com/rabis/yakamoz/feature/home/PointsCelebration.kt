package com.rabis.yakamoz.feature.home

import com.rabis.yakamoz.domain.model.Title

import com.rabis.yakamoz.domain.model.CustomizationSlot
import com.rabis.yakamoz.domain.model.Level
import com.rabis.yakamoz.domain.model.Unlockable

// Puan artınca ana iskelette sırayla gösterilen kutlamalar
sealed interface PointsCelebration {

    // Seviye atlandı
    data class LevelUp(
        // Ulaşılan seviye
        val level: Level
    ) : PointsCelebration

    // Yeni eşyalar açıldı
    data class Unlocks(
        // Açılan eşyalar (yuvasıyla, eşiğe göre sıralı)
        val items: List<Pair<CustomizationSlot, Unlockable>>
    ) : PointsCelebration

    // Yeni unvan kazanıldı
    data class NewTitle(
        // Kazanılan unvan
        val title: Title
    ) : PointsCelebration
}
