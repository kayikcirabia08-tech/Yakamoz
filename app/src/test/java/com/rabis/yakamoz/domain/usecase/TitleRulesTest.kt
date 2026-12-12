package com.rabis.yakamoz.domain.usecase

import com.rabis.yakamoz.domain.model.AboutRules
import com.rabis.yakamoz.domain.model.SessionOutcome
import com.rabis.yakamoz.domain.model.Streak
import com.rabis.yakamoz.domain.model.Title
import com.rabis.yakamoz.domain.model.TitleCounters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.OffsetDateTime
import java.time.ZoneOffset

// Unvan kurallarının testleri
class TitleRulesTest {

    // Türkiye saatiyle verilen anın milisaniyesi
    private fun tr(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0): Long =
        // UTC+3
        OffsetDateTime.of(year, month, day, hour, minute, 0, 0, ZoneOffset.ofHours(3)).toInstant().toEpochMilli()

    // Örnek seans bilgisi
    private fun facts(
        // Puan
        gain: Int = 25,
        // Sonuç
        outcome: SessionOutcome = SessionOutcome.COMPLETED,
        // Süre
        planned: Int = 25,
        // Başlangıç
        startedAt: Long = tr(2026, 3, 10, 14),
        // Önceki seri
        previous: Streak = Streak(5, 99L),
        // Yeni seri
        newDays: Int = 6
    ) = FocusCloseFacts(gain, outcome, planned, startedAt, previous, newDays, today = 100L)

    // Gece başlayan seans gece sayacına, sabah erken başlayan seans tan sayacına yazılır
    @Test
    fun timeOfDayCounters() {
        // Gece 02:00
        val night = TitleRules.afterFocusClose(TitleCounters(), facts(startedAt = tr(2026, 3, 10, 2))).counters
        // Gece sayacı arttı
        assertEquals(25L, night.nightMinutes)
        // Sabah 06:30
        val dawn = TitleRules.afterFocusClose(TitleCounters(), facts(startedAt = tr(2026, 3, 10, 6, 30))).counters
        // Tan sayacı arttı
        assertEquals(25L, dawn.dawnMinutes)
        // Öğleden sonra ikisi de değişmez
        val day = TitleRules.afterFocusClose(TitleCounters(), facts()).counters
        // İkisi de sıfır
        assertEquals(0L, day.nightMinutes + day.dawnMinutes)
    }

    // Puansız seans hiçbir sayaca dokunmaz
    @Test
    fun zeroGainChangesNothing() {
        // Önceki sayaçlar
        val before = TitleCounters(bestStreak = 3, focusChain = 2)
        // Puansız seans
        val after = TitleRules.afterFocusClose(before, facts(gain = 0))
        // Aynı
        assertEquals(before, after.counters)
        // Zincir ilerlemedi
        assertFalse(after.chainAdvanced)
    }

    // 40 dakika içinde başlayan tamamlanmış odak zinciri uzatır, geç başlayan 1'den başlatır
    @Test
    fun focusChain() {
        // Önceki odak 14:00'te bitti
        val before = TitleCounters(focusChain = 3, focusChainEndedAtMillis = tr(2026, 3, 10, 14))
        // 14:30'da başlayan odak
        val soon = TitleRules.afterFocusClose(before, facts(startedAt = tr(2026, 3, 10, 14, 30)))
        // Zincir 4 oldu ve Dalgıç kazanıldı
        assertEquals(4, soon.counters.focusChain)
        // Dalgıç
        assertTrue(Title.DIVER in TitleRules.counterTitles(soon.counters, 6, null, 0L))
        // 15:00'te başlayan odak zinciri yeniden başlatır
        assertEquals(1, TitleRules.afterFocusClose(before, facts(startedAt = tr(2026, 3, 10, 15))).counters.focusChain)
        // Erken bitirilen seans zincire dokunmaz
        assertEquals(3, TitleRules.afterFocusClose(before, facts(outcome = SessionOutcome.EARLY, startedAt = tr(2026, 3, 10, 14, 30))).counters.focusChain)
    }

    // En az 7 günlük seri bozulup yeniden başlarsa Anka işareti açılır
    @Test
    fun phoenixComeback() {
        // 8 günlük seri 3 gün önce bitti, bugün yeniden başlıyor
        val after = TitleRules.afterFocusClose(TitleCounters(), facts(previous = Streak(8, 97L), newDays = 1)).counters
        // İşaret açıldı
        assertTrue(after.streakComeback)
        // 3 günlük seri bozulunca açılmaz
        assertFalse(TitleRules.afterFocusClose(TitleCounters(), facts(previous = Streak(3, 97L), newDays = 1)).counters.streakComeback)
        // İşaretle 30 günlük seri Anka Kuşu kazandırır
        assertTrue(Title.PHOENIX in TitleRules.counterTitles(after, 30, null, 0L))
    }

    // Aktif gün aynı günde bir kez sayılır
    @Test
    fun activeDays() {
        // İlk puan
        val first = TitleRules.afterGain(TitleCounters(), 5, today = 100L)
        // Aynı gün ikinci puan
        val second = TitleRules.afterGain(first, 5, today = 100L)
        // Bir gün sayıldı
        assertEquals(1, second.activeDays)
        // Ertesi gün
        assertEquals(2, TitleRules.afterGain(second, 5, today = 101L).activeDays)
    }

    // Olay unvanları
    @Test
    fun eventTitles() {
        // 40 gün önce son odak: Ayı
        assertTrue(Title.BEAR in TitleRules.focusEventTitles(10, 60L, 100L, tr(2026, 3, 10, 14)))
        // 10 gün önce: Ayı değil
        assertFalse(Title.BEAR in TitleRules.focusEventTitles(10, 90L, 100L, tr(2026, 3, 10, 14)))
        // 1 Ocak 00:30: Yılbaşı Kuşu
        assertTrue(Title.NEW_YEAR_BIRD in TitleRules.focusEventTitles(10, 99L, 100L, tr(2027, 1, 1, 0, 30)))
        // 1 Ocak 03:00: değil
        assertFalse(Title.NEW_YEAR_BIRD in TitleRules.focusEventTitles(10, 99L, 100L, tr(2027, 1, 1, 3)))
        // Pi tam 314'te
        assertEquals(setOf(Title.PI), TitleRules.pointsEventTitles(300L, 314L))
        // 314 geçilirse değil
        assertTrue(TitleRules.pointsEventTitles(310L, 320L).isEmpty())
    }

    // Hakkımda yazısında link olamaz
    @Test
    fun aboutLinks() {
        // Düz yazı
        assertFalse(AboutRules.containsLink("YKS'ye hazırlanıyorum. Sabahları çalışırım."))
        // http
        assertTrue(AboutRules.containsLink("bak https://ornek"))
        // www
        assertTrue(AboutRules.containsLink("WWW.ornek"))
        // Alan adı ikinci satırda
        assertTrue(AboutRules.containsLink("merhaba\nornek.com/profil"))
        // "3.tr" gibi değil ama "site.tr" link
        assertTrue(AboutRules.containsLink("site.tr"))
    }

    // Başlangıç unvanları profildeki değerlerden hesaplanır
    @Test
    fun starterTitles() {
        // Hiçbir şey yapmamış yeni kullanıcı: unvan yok
        assertTrue(TitleRules.starterTitles(TitleCounters(), Streak.None, 0L).isEmpty())
        // Bir puanlı odak (seri alanı yazıldı), 25 puan
        assertEquals(setOf(Title.FIRST_SPARK), TitleRules.starterTitles(TitleCounters(), Streak(1, 100L), 25L))
        // Puanlı görev, bir arkadaş, 100 puan, 3 günlük en uzun seri (şu an seri yok)
        val all = TitleRules.starterTitles(TitleCounters(hasTaskReward = true, friendCount = 1, bestStreak = 3), Streak.None, 100L)
        // İlk Kıvılcım hariç hepsi
        assertEquals(setOf(Title.FIRST_STEP, Title.COMPANION, Title.WARM_UP, Title.STEADY), all)
        // 99 puan Isınma Turu değil
        assertFalse(Title.WARM_UP in TitleRules.starterTitles(TitleCounters(), Streak.None, 99L))
        // Şu anki seri 3 ise en uzun seri yazılmamış olsa da Kararlı
        assertTrue(Title.STEADY in TitleRules.starterTitles(TitleCounters(), Streak(3, 100L), 0L))
    }

    // Unvanlar ekranında alınabilecekler: zaten kazanılanlar ve olay unvanları hariç
    @Test
    fun claimableTitles() {
        // 320 puanlı, 30 günlük en uzun serisi olan eski kullanıcı; Karınca zaten var
        val claimable = TitleRules.claimableTitles(
            earned = listOf(Title.ANT),
            counters = TitleCounters(bestStreak = 30),
            streak = Streak(2, 100L),
            totalPoints = 320L,
            createdAtMillis = null,
            nowMillis = 0L
        )
        // İlk Kıvılcım, Isınma Turu ve Kararlı alınır; Karınca tekrar alınmaz, Pi olay unvanı olduğu için alınmaz
        assertEquals(setOf(Title.FIRST_SPARK, Title.WARM_UP, Title.STEADY), claimable)
    }

    // Ateşböceği 10 ortak odakta açılır
    @Test
    fun fireflyNeedsTenSessions() {
        // 9 ortak odak yetmez
        assertFalse(Title.FIREFLY in TitleRules.counterTitles(TitleCounters(fireflySessions = 9), 0, null, 0L))
        // 10 ortak odak yeter
        assertTrue(Title.FIREFLY in TitleRules.counterTitles(TitleCounters(fireflySessions = 10), 0, null, 0L))
    }
}
