package com.rabis.yakamoz.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Arkadaşlık kodu temizleme ve "çalışıyor" hesabının testleri
class SocialTest {

    // Tireli, boşluklu ve küçük harfli kod aynı koda dönüşür
    @Test
    fun normalize_acceptsAnyFormat() {
        // Tireli ve küçük harf
        assertEquals("ABCDEF", FriendCodes.normalize("abc-def"))
        // Boşluklu
        assertEquals("ABCDEF", FriendCodes.normalize(" ABC DEF "))
        // Zaten temiz
        assertEquals("ABCDEF", FriendCodes.normalize("ABCDEF"))
    }

    // Planlanan süre içinde çalışıyor, sonrasında çalışmıyor
    @Test
    fun presence_expiresAfterPlannedMinutes() {
        // 25 dakikalık seans, 1.000.000. milisaniyede başladı
        val presence = FocusPresence(startedAtMillis = 1_000_000L, plannedMinutes = 25)
        // Başlangıç anı
        assertTrue(presence.isWorkingAt(1_000_000L))
        // 24 dakika sonra
        assertTrue(presence.isWorkingAt(1_000_000L + 24 * 60_000L))
        // Tam bitişte artık çalışmıyor (yarıda bırakılan seans sonsuza kadar görünmez)
        assertFalse(presence.isWorkingAt(1_000_000L + 25 * 60_000L))
    }

    // Bakan telefonun saati biraz gerideyse yine çalışıyor görünür, çok gerideyse görünmez
    @Test
    fun presence_toleratesSmallClockSkew() {
        // 25 dakikalık seans
        val presence = FocusPresence(startedAtMillis = 10_000_000L, plannedMinutes = 25)
        // 1 dakika geride
        assertTrue(presence.isWorkingAt(10_000_000L - 60_000L))
        // 10 dakika geride
        assertFalse(presence.isWorkingAt(10_000_000L - 10 * 60_000L))
    }
}
