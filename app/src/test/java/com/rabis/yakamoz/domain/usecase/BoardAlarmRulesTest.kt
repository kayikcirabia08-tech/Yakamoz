package com.rabis.yakamoz.domain.usecase

import com.rabis.yakamoz.domain.model.BoardEvent
import com.rabis.yakamoz.domain.model.BoardReminder
import com.rabis.yakamoz.domain.model.Rsvp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

// Pano alarm kurallarının testleri
class BoardAlarmRulesTest {

    // Türkiye saat dilimi
    private val zone = ZoneId.of("Europe/Istanbul")

    // Örnek "şu an": 10 Aralık 2026 12:00
    private val now = LocalDateTime.of(2026, 12, 10, 12, 0).atZone(zone).toInstant().toEpochMilli()

    // Bir saat
    private val hour = 3_600_000L

    // Örnek etkinlik
    private fun event(startsAt: Long, rsvp: Map<String, Rsvp> = emptyMap()) =
        // Etkinlik
        BoardEvent(id = "e1", title = "Kütüphane", place = "Merkez", note = "", startsAtMillis = startsAt, createdBy = "x", rsvp = rsvp)

    // Plan kısaltması
    private fun plan(events: List<BoardEvent> = emptyList(), reminders: List<BoardReminder> = emptyList()) =
        // Hesap
        BoardAlarmRules.plan("room", "Oda", "me", events, reminders, now, zone)

    // İki gün sonraki etkinlik üç alarm alır
    @Test
    fun farEventGetsThreeAlarms() {
        // Başlangıç
        val start = now + 48 * hour
        // Alarmların anları
        val times = plan(events = listOf(event(start))).associate { it.kind to it.triggerAtMillis }
        // Bir gün önce, bir saat önce ve başlarken
        assertEquals(mapOf(BoardAlarmKind.EVENT_DAY_BEFORE to start - 24 * hour, BoardAlarmKind.EVENT_HOUR_BEFORE to start - hour, BoardAlarmKind.EVENT_START to start), times)
    }

    // Katılmayacağını söyleyen sadece başlangıç alarmını alır
    @Test
    fun declinedGetsOnlyStart() {
        // Katılmıyorum
        val alarms = plan(events = listOf(event(now + 48 * hour, mapOf("me" to Rsvp.NO))))
        // Tek alarm
        assertEquals(listOf(BoardAlarmKind.EVENT_START), alarms.map { it.kind })
    }

    // Geçmişte kalan anlar atlanır
    @Test
    fun pastMomentsAreSkipped() {
        // 30 dakika sonra başlayan etkinlik
        val alarms = plan(events = listOf(event(now + hour / 2)))
        // Sadece başlangıç
        assertEquals(listOf(BoardAlarmKind.EVENT_START), alarms.map { it.kind })
    }

    // Tarihli hatırlatma: önceki gün 20:00 ve o gün 09:00
    @Test
    fun datedReminderGetsEveAndMorning() {
        // 12 Aralık
        val reminder = BoardReminder(id = "r1", text = "Kitap getir", date = LocalDate.of(2026, 12, 12), createdBy = "x", createdAtMillis = now)
        // Alarmlar
        val times = plan(reminders = listOf(reminder)).associate { it.kind to it.triggerAtMillis }
        // Beklenen anlar
        val eve = LocalDateTime.of(2026, 12, 11, 20, 0).atZone(zone).toInstant().toEpochMilli()
        // Sabah
        val morning = LocalDateTime.of(2026, 12, 12, 9, 0).atZone(zone).toInstant().toEpochMilli()
        // Karşılaştır
        assertEquals(mapOf(BoardAlarmKind.REMINDER_EVE to eve, BoardAlarmKind.REMINDER_MORNING to morning), times)
    }

    // Tarihsiz hatırlatma alarm almaz
    @Test
    fun undatedReminderHasNoAlarm() {
        // Tarihsiz
        val reminder = BoardReminder(id = "r2", text = "Sessiz ol", date = null, createdBy = "x", createdAtMillis = now)
        // Alarm yok
        assertTrue(plan(reminders = listOf(reminder)).isEmpty())
    }

    // Anahtarlar oda, doküman ve türe göre benzersizdir
    @Test
    fun keysAreUnique() {
        // Alarmlar
        val alarms = plan(events = listOf(event(now + 48 * hour)))
        // Anahtar sayısı alarm sayısına eşit
        assertEquals(alarms.size, alarms.map { it.key }.toSet().size)
    }
}
