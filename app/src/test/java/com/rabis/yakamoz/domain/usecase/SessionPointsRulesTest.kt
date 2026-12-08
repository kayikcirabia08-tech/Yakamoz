package com.rabis.yakamoz.domain.usecase

import com.rabis.yakamoz.domain.model.DayCounters
import com.rabis.yakamoz.domain.model.FocusSessionReport
import com.rabis.yakamoz.domain.model.PointLimits
import com.rabis.yakamoz.domain.model.SessionOutcome
import org.junit.Assert.assertEquals
import org.junit.Test

// Seans puanı kurallarının testleri
class SessionPointsRulesTest {

    // Bir dakika (milisaniye)
    private val minute = 60_000L

    // Bugünün boş sayaçları
    private val empty = DayCounters(day = 100, focusPoints = 0, taskPoints = 0)

    // 25 dakikalık bir seansın raporu
    private fun report(focusedMinutes: Long, completed: Boolean, worked: Boolean?) = FocusSessionReport(
        // Başlangıç
        startedAtEpochMillis = 0L,
        // Bitiş
        endedAtEpochMillis = focusedMinutes * minute,
        // Planlanan
        plannedMinutes = 25,
        // Çalışılan
        focusedMillis = focusedMinutes * minute,
        // Görev yok
        taskId = null,
        // Tamamlandı mı
        completed = completed,
        // Cevap
        worked = worked
    )

    // "Evet, çalıştım" tam puan, "Pek sayılmaz" puansız
    @Test
    fun completedSessionsEarnPlannedMinutesOnlyWhenWorked() {
        // Evet
        val yes = report(25, completed = true, worked = true)
        // Sonuç tamamlandı
        assertEquals(SessionOutcome.COMPLETED, SessionPointsRules.outcomeOf(yes))
        // 25 puan
        assertEquals(25, SessionPointsRules.earnedPoints(yes, SessionOutcome.COMPLETED))
        // Hayır
        val no = report(25, completed = true, worked = false)
        // Sonuç çalışılmadı
        assertEquals(SessionOutcome.NOT_WORKED, SessionPointsRules.outcomeOf(no))
        // 0 puan
        assertEquals(0, SessionPointsRules.earnedPoints(no, SessionOutcome.NOT_WORKED))
    }

    // Erken bitirme: 10 dakikadan kısaysa 0, değilse çalışılan tam dakika
    @Test
    fun earlySessionsNeedTenMinutes() {
        // 9 dakika
        assertEquals(0, SessionPointsRules.earnedPoints(report(9, completed = false, worked = null), SessionOutcome.EARLY))
        // 10 dakika
        assertEquals(10, SessionPointsRules.earnedPoints(report(10, completed = false, worked = null), SessionOutcome.EARLY))
        // 17 dakika
        assertEquals(17, SessionPointsRules.earnedPoints(report(17, completed = false, worked = null), SessionOutcome.EARLY))
    }

    // Verilen puan sunucuda geçen süreyi aşmaz
    @Test
    fun awardIsLimitedByElapsedTime() {
        // 24 dakika 59 saniye geçtiyse en fazla 24
        assertEquals(24, SessionPointsRules.awardedPoints(25, 25 * minute - 1_000L, empty))
        // Tam 25 dakika geçtiyse 25
        assertEquals(25, SessionPointsRules.awardedPoints(25, 25 * minute, empty))
    }

    // Günlük tavan: kalan kadar verilir, doluysa 0
    @Test
    fun awardIsLimitedByDailyCap() {
        // 590 puan varken 25 hak edilen seans 10 alır
        assertEquals(10, SessionPointsRules.awardedPoints(25, 60 * minute, empty.copy(focusPoints = 590)))
        // Tavan doluyken 0
        assertEquals(0, SessionPointsRules.awardedPoints(25, 60 * minute, empty.copy(focusPoints = PointLimits.DAILY_FOCUS_CAP)))
    }

    // Gün değişince sayaçlar sıfırlanır
    @Test
    fun countersResetOnNewDay() {
        // Dünün sayaçları
        val yesterday = DayCounters(day = 99, focusPoints = 600, taskPoints = 50)
        // Bugün sıfır
        assertEquals(DayCounters(day = 100, focusPoints = 0, taskPoints = 0), yesterday.on(100))
    }

    // Türkiye günü UTC+3'e göre döner
    @Test
    fun dayIndexUsesTurkeyTime() {
        // 1970-01-01 20:59:59 UTC (Türkiye'de 23:59:59): gün 0
        assertEquals(0L, PointLimits.dayIndex(21 * 60 * minute - 1_000L))
        // 1970-01-01 21:00:00 UTC (Türkiye'de gece yarısı): gün 1
        assertEquals(1L, PointLimits.dayIndex(21 * 60 * minute))
    }
}
