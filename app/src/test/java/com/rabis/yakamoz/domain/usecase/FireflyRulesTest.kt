package com.rabis.yakamoz.domain.usecase

import com.rabis.yakamoz.domain.model.FocusPresence
import com.rabis.yakamoz.domain.model.FocusSpan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Ateşböceği çakışma kurallarının testleri
class FireflyRulesTest {

    // Bir dakika
    private val minute = 60_000L

    // Dakikalarla bir aralık kurar
    private fun span(startMinute: Long, endMinute: Long) = FocusSpan(startMinute * minute, endMinute * minute)

    // Çakışma iki aralığın ortak kısmıdır, ayrık aralıklarda 0'dır
    @Test
    fun overlap() {
        // 10 dakikalık ortak kısım
        assertEquals(10 * minute, FireflyRules.overlapMillis(span(0, 30), span(20, 50)))
        // Ayrık
        assertEquals(0L, FireflyRules.overlapMillis(span(0, 10), span(20, 30)))
        // Biri diğerinin içinde
        assertEquals(15 * minute, FireflyRules.overlapMillis(span(0, 60), span(10, 25)))
    }

    // Uygulama güvenlik payıyla 16 dakika ister (kural 15 dakika ister)
    @Test
    fun safeOverlapNeedsSixteenMinutes() {
        // 15 dakika uygulamada yetmez
        assertFalse(FireflyRules.isSafeOverlap(span(0, 25), span(10, 40)))
        // 16 dakika yeter
        assertTrue(FireflyRules.isSafeOverlap(span(0, 26), span(10, 40)))
    }

    // Partner çalışıyorsa aralığı şu ana kadar, en fazla planlanan bitişe kadar sürer
    @Test
    fun partnerSpanUsesCurrentSession() {
        // 25 dakikalık seans, 10. dakikada başladı
        val current = FocusPresence(startedAtMillis = 10 * minute, plannedMinutes = 25)
        // 20. dakikada: şu ana kadar
        assertEquals(span(10, 20), FireflyRules.partnerSpan(current, null, 20 * minute))
        // 60. dakikada: planlanan bitişte kesilir
        assertEquals(span(10, 35), FireflyRules.partnerSpan(current, span(0, 5), 60 * minute))
    }

    // Partner çalışmıyorsa son seansı kullanılır, o da yoksa aralık yoktur
    @Test
    fun partnerSpanFallsBackToLast() {
        // Son seans
        assertEquals(span(0, 5), FireflyRules.partnerSpan(null, span(0, 5), 60 * minute))
        // Hiçbiri
        assertNull(FireflyRules.partnerSpan(null, null, 60 * minute))
    }
}
