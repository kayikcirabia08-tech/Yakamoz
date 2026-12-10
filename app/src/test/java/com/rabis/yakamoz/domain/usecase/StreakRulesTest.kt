package com.rabis.yakamoz.domain.usecase

import com.rabis.yakamoz.domain.model.Streak
import com.rabis.yakamoz.domain.model.StreakStatus
import org.junit.Assert.assertEquals
import org.junit.Test

// Seri kurallarının testleri
class StreakRulesTest {

    // Örnek "bugün" gün numarası
    private val today = 20_000L

    // İlk puanlı odak seriyi 1 günle başlatır
    @Test
    fun firstScoringFocusStartsStreak() {
        // Hiç seri yokken
        assertEquals(Streak(days = 1, lastDay = today), StreakRules.afterScoringFocus(Streak.None, today))
    }

    // Aynı gün ikinci seans seriyi büyütmez
    @Test
    fun secondFocusOnSameDayKeepsStreak() {
        // Bugün sayılmış 3 günlük seri
        val current = Streak(days = 3, lastDay = today)
        // Değişmeden kalır
        assertEquals(current, StreakRules.afterScoringFocus(current, today))
    }

    // Dün sayılmış seri bugün bir gün uzar
    @Test
    fun focusDayAfterExtendsStreak() {
        // Dün sayılmış 3 günlük seri
        val current = Streak(days = 3, lastDay = today - 1)
        // 4 güne çıkar
        assertEquals(Streak(days = 4, lastDay = today), StreakRules.afterScoringFocus(current, today))
    }

    // Bir gün boşluk varsa seri 1'den yeniden başlar
    @Test
    fun gapRestartsStreak() {
        // İki gün önce sayılmış 7 günlük seri
        val current = Streak(days = 7, lastDay = today - 2)
        // 1'den başlar
        assertEquals(Streak(days = 1, lastDay = today), StreakRules.afterScoringFocus(current, today))
    }

    // Ekranda görünen haller
    @Test
    fun statusReflectsLastCountedDay() {
        // Hiç seri yok
        assertEquals(StreakStatus.None, StreakRules.status(Streak.None, today))
        // Bugün sayılmış
        assertEquals(StreakStatus.Active(days = 5, doneToday = true), StreakRules.status(Streak(5, today), today))
        // Dün sayılmış: sürüyor ama bugün henüz sayılmadı
        assertEquals(StreakStatus.Active(days = 5, doneToday = false), StreakRules.status(Streak(5, today - 1), today))
        // Daha eski: ara verdi
        assertEquals(StreakStatus.Paused, StreakRules.status(Streak(5, today - 2), today))
        // Telefon saati geride: son gün bugünden ileri görünse de bugün sayılır
        assertEquals(StreakStatus.Active(days = 5, doneToday = true), StreakRules.status(Streak(5, today + 1), today))
    }
}
