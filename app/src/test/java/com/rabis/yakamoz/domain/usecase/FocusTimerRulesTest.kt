package com.rabis.yakamoz.domain.usecase

import com.rabis.yakamoz.domain.model.ClockReading
import com.rabis.yakamoz.domain.model.FocusPhase
import com.rabis.yakamoz.domain.model.FocusSettings
import com.rabis.yakamoz.domain.model.FocusStatus
import com.rabis.yakamoz.domain.model.FocusTask
import com.rabis.yakamoz.domain.model.FocusTimer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Sayaç kurallarının testleri. Saat dışarıdan verildiği için zaman elle ilerletilir.
class FocusTimerRulesTest {

    // Varsayılan ayar: 25 dakika odak, 5 dakika mola
    private val settings = FocusSettings()

    // Bir dakika (milisaniye)
    private val minute = 60_000L

    // Başlangıç anı (aynı açılış)
    private val t0 = ClockReading(epochMillis = 1_000_000L, elapsedMillis = 50_000L, bootCount = 3)

    // Başlangıçtan verilen süre sonrası (aynı açılış)
    private fun at(millis: Long) = t0.plus(millis)

    // Başlayınca kalan süre tam 25 dakika, 10 dakika sonra 15 dakika
    @Test
    fun remainingIsComputedFromEndTime() {
        // Başlat
        val running = FocusTimerRules.start(FocusTimer(), settings, t0)
        // Durum çalışıyor
        assertEquals(FocusStatus.RUNNING, running.status)
        // Başta 25 dakika
        assertEquals(25 * minute, FocusTimerRules.remainingMillis(running, settings, t0))
        // 10 dakika sonra 15 dakika
        assertEquals(15 * minute, FocusTimerRules.remainingMillis(running, settings, at(10 * minute)))
    }

    // Kullanıcı duvar saatini değiştirse de aynı açılışta kalan süre kaymaz
    @Test
    fun wallClockChangeDoesNotShiftRemaining() {
        // Başlat
        val running = FocusTimerRules.start(FocusTimer(), settings, t0)
        // 5 dakika geçti ama duvar saati 1 saat ileri alındı
        val now = ClockReading(epochMillis = t0.epochMillis + 65 * minute, elapsedMillis = t0.elapsedMillis + 5 * minute, bootCount = 3)
        // Kalan süre 20 dakika
        assertEquals(20 * minute, FocusTimerRules.remainingMillis(running, settings, now))
    }

    // Telefon yeniden başlarsa duvar saatine güvenilir
    @Test
    fun rebootFallsBackToWallClock() {
        // Başlat
        val running = FocusTimerRules.start(FocusTimer(), settings, t0)
        // Yeniden başladı: açılıştan beri süre sıfırlandı, duvar saati 8 dakika ilerledi
        val now = ClockReading(epochMillis = t0.epochMillis + 8 * minute, elapsedMillis = 2_000L, bootCount = 4)
        // Kalan süre 17 dakika
        assertEquals(17 * minute, FocusTimerRules.remainingMillis(running, settings, now))
    }

    // Duraklatılan süre sayılmaz
    @Test
    fun pauseFreezesRemaining() {
        // Başlat ve 10 dakika sonra duraklat
        val paused = FocusTimerRules.pause(FocusTimerRules.start(FocusTimer(), settings, t0), at(10 * minute))
        // 15 dakika kaldı
        assertEquals(15 * minute, FocusTimerRules.remainingMillis(paused, settings, at(40 * minute)))
        // 30 dakika sonra devam et
        val resumed = FocusTimerRules.resume(paused, at(40 * minute))
        // Devam ettikten 5 dakika sonra 10 dakika kaldı
        assertEquals(10 * minute, FocusTimerRules.remainingMillis(resumed, settings, at(45 * minute)))
    }

    // Süre dolmadan tamamlanmaz; dolunca kısa mola hazırlanır ve soru bekler
    @Test
    fun completingFocusPreparesBreakAndReport() {
        // Görevle başlat
        val running = FocusTimerRules.start(FocusTimer(task = FocusTask("t1", "Rapor")), settings, t0)
        // Süre dolmadan tamamlanmaz
        assertNull(FocusTimerRules.complete(running, at(24 * minute)))
        // Süre dolunca tamamlanır (geç işlense bile)
        val done = FocusTimerRules.complete(running, at(30 * minute))
        // Sonuç var
        assertNotNull(done)
        // Kısa mola hazır
        assertEquals(FocusPhase.SHORT_BREAK, done!!.phase)
        // Hazır durumda
        assertEquals(FocusStatus.READY, done.status)
        // Döngüde 1 odak
        assertEquals(1, done.completedInCycle)
        // Rapor cevap bekliyor
        val report = done.pendingReport!!
        // Bitiş anı gerçek bitiş (30. dakika değil 25. dakika)
        assertEquals(t0.epochMillis + 25 * minute, report.endedAtEpochMillis)
        // Tamamlandı
        assertTrue(report.completed)
        // Görev kaydedildi
        assertEquals("t1", report.taskId)
    }

    // Dördüncü odaktan sonra uzun mola, uzun moladan sonra döngü sıfırlanır
    @Test
    fun fourthFocusSuggestsLongBreak() {
        // 3 odak tamamlanmış hazır odak
        val ready = FocusTimer(completedInCycle = 3)
        // Başlat ve tamamla
        val done = FocusTimerRules.complete(FocusTimerRules.start(ready, settings, t0), at(25 * minute))!!
        // Uzun mola önerisi
        assertEquals(FocusPhase.LONG_BREAK, done.phase)
        // Cevapla, uzun molayı başlat ve tamamla
        val afterBreak = FocusTimerRules.complete(
            // Uzun mola çalışıyor
            FocusTimerRules.start(FocusTimerRules.answerReport(done, worked = true), settings, at(26 * minute)),
            // 15 dakika sonra
            at(41 * minute)
        )!!
        // Sıradaki odak
        assertEquals(FocusPhase.FOCUS, afterBreak.phase)
        // Döngü sıfırlandı
        assertEquals(0, afterBreak.completedInCycle)
        // Cevaplı rapor saklandı
        assertEquals(true, afterBreak.storedReports.single().worked)
    }

    // Erken bitirilen odak: tamamlanmadı, gerçek süre kaydedilir, döngü ilerlemez, soru sorulmaz
    @Test
    fun finishingEarlyStoresPartialReport() {
        // Başlat, 5. dakikada duraklat
        val paused = FocusTimerRules.pause(FocusTimerRules.start(FocusTimer(), settings, t0), at(5 * minute))
        // Devam et ve 3 dakika sonra bitir
        val finished = FocusTimerRules.finish(FocusTimerRules.resume(paused, at(20 * minute)), at(23 * minute))
        // Tekrar hazır odak
        assertEquals(FocusPhase.FOCUS, finished.phase)
        // Hazır
        assertEquals(FocusStatus.READY, finished.status)
        // Döngü ilerlemedi
        assertEquals(0, finished.completedInCycle)
        // Soru yok
        assertNull(finished.pendingReport)
        // Saklanan rapor
        val report = finished.storedReports.single()
        // Tamamlanmadı
        assertFalse(report.completed)
        // 8 dakika sayıldı (duraklatma hariç)
        assertEquals(8 * minute, report.focusedMillis)
    }
}
