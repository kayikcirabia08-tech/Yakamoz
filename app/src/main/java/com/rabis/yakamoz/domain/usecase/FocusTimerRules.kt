package com.rabis.yakamoz.domain.usecase

import com.rabis.yakamoz.domain.model.ClockReading
import com.rabis.yakamoz.domain.model.FocusLimits
import com.rabis.yakamoz.domain.model.FocusPhase
import com.rabis.yakamoz.domain.model.FocusSessionReport
import com.rabis.yakamoz.domain.model.FocusSettings
import com.rabis.yakamoz.domain.model.FocusStatus
import com.rabis.yakamoz.domain.model.FocusTask
import com.rabis.yakamoz.domain.model.FocusTimer

// Sayacın tüm kuralları: kalan süre hesabı ve başlat, duraklat, devam et, bitir, tamamla geçişleri.
// Saf fonksiyonlardır: saat okuması dışarıdan verilir, Android bilmez, birim testiyle denenebilir.
// Hiçbir fonksiyon saniye saymaz; kalan süre her seferinde bitiş anından hesaplanır.
object FocusTimerRules {

    // Bir dakikanın milisaniye karşılığı
    private const val MINUTE_MILLIS = 60_000L

    // Dönemin toplam süresi (milisaniye). Başlamadan önce ayarlardan, başladıktan sonra kayıttan gelir.
    fun durationMillis(timer: FocusTimer, settings: FocusSettings): Long =
        // Hazırsa ayarlardaki süre, değilse kayıtlı süre
        if (timer.status == FocusStatus.READY) settings.minutesFor(timer.phase) * MINUTE_MILLIS else timer.durationMillis

    // Kalan süre (milisaniye, 0 ile toplam süre arasında)
    fun remainingMillis(timer: FocusTimer, settings: FocusSettings, now: ClockReading): Long = when (timer.status) {
        // Hazır: tüm süre
        FocusStatus.READY -> durationMillis(timer, settings)
        // Çalışıyor: bitiş anına kalan süre
        FocusStatus.RUNNING -> (timer.endsAt?.millisUntil(now) ?: 0L).coerceIn(0L, timer.durationMillis)
        // Duraklatıldı: kaydedilen kalan süre
        FocusStatus.PAUSED -> timer.pausedRemainingMillis
    }

    // Çalışan dönemin süresi doldu mu
    fun isDue(timer: FocusTimer, now: ClockReading): Boolean =
        // Çalışıyorsa ve bitiş anı geçtiyse
        timer.status == FocusStatus.RUNNING && (timer.endsAt?.millisUntil(now) ?: 0L) <= 0L

    // Hazır olan dönemi başlatır
    fun start(timer: FocusTimer, settings: FocusSettings, now: ClockReading): FocusTimer {
        // Sadece hazırken başlatılabilir
        if (timer.status != FocusStatus.READY) return timer
        // Dönemin süresi
        val duration = durationMillis(timer, settings)
        // Çalışır duruma geç
        return timer.copy(
            // Çalışıyor
            status = FocusStatus.RUNNING,
            // Süre artık kayıtlı (ayarlar sonradan değişse de bu dönem etkilenmez)
            durationMillis = duration,
            // Bitiş anı
            endsAt = now.plus(duration),
            // Odak başladıysa başlangıç anını rapor için sakla
            startedAtEpochMillis = if (timer.phase == FocusPhase.FOCUS) now.epochMillis else null
        )
    }

    // Çalışan dönemi duraklatır (süre dolmuşsa duraklatılmaz, önce tamamlanmalı)
    fun pause(timer: FocusTimer, now: ClockReading): FocusTimer {
        // Sadece çalışırken ve süre dolmamışken
        if (timer.status != FocusStatus.RUNNING || isDue(timer, now)) return timer
        // Kalan süreyi sakla, bitiş anını sil
        return timer.copy(
            // Duraklatıldı
            status = FocusStatus.PAUSED,
            // Kalan süre
            pausedRemainingMillis = (timer.endsAt?.millisUntil(now) ?: 0L).coerceIn(0L, timer.durationMillis),
            // Bitiş anı yok
            endsAt = null
        )
    }

    // Duraklatılan dönemi devam ettirir
    fun resume(timer: FocusTimer, now: ClockReading): FocusTimer {
        // Sadece duraklatılmışken
        if (timer.status != FocusStatus.PAUSED) return timer
        // Kalan süreden yeni bitiş anı hesapla
        return timer.copy(
            // Çalışıyor
            status = FocusStatus.RUNNING,
            // Yeni bitiş anı
            endsAt = now.plus(timer.pausedRemainingMillis),
            // Duraklatma bilgisi temizlenir
            pausedRemainingMillis = 0L
        )
    }

    // Süresi dolan dönemi tamamlar. Süre dolmadıysa null döner (değişiklik yok).
    // Odak doğal olarak bittiyse "Çalıştın mı?" raporu bekletilir ve sıradaki mola hazırlanır.
    fun complete(timer: FocusTimer, now: ClockReading): FocusTimer? {
        // Süre dolmadıysa tamamlanmaz
        if (!isDue(timer, now)) return null
        // Bitiş anının duvar saati (tamamlama geç işlense bile gerçek bitiş anı)
        val endedAt = timer.endsAt?.epochMillis ?: now.epochMillis
        // Biten dönem odak mı
        if (timer.phase == FocusPhase.FOCUS) {
            // Döngüde tamamlanan odak sayısı
            val completed = timer.completedInCycle + 1
            // Odağın raporu (cevap bekliyor)
            val report = FocusSessionReport(
                // Başlangıç (bilinmiyorsa bitişten süre kadar önce)
                startedAtEpochMillis = timer.startedAtEpochMillis ?: (endedAt - timer.durationMillis),
                // Bitiş
                endedAtEpochMillis = endedAt,
                // Planlanan süre
                plannedMinutes = (timer.durationMillis / MINUTE_MILLIS).toInt(),
                // Tüm süre odakta geçti
                focusedMillis = timer.durationMillis,
                // Görev
                taskId = timer.task?.id,
                // Doğal olarak bitti
                completed = true,
                // Henüz cevaplanmadı
                worked = null,
                // Firestore'daki seans
                sessionId = timer.sessionId,
                // Seansın açıldığı an
                sessionOpenedAt = timer.sessionOpenedAt
            )
            // Önceki cevapsız rapor varsa cevapsız olarak sakla, yenisi beklesin
            val stored = timer.pendingReport?.let { timer.storedReports.plusCapped(it) } ?: timer.storedReports
            // Sıradaki mola: 4 odaktan sonra uzun mola önerilir
            return readyFor(
                // Sıradaki dönem
                phase = if (completed >= FocusLimits.SESSIONS_PER_CYCLE) FocusPhase.LONG_BREAK else FocusPhase.SHORT_BREAK,
                // Önceki durum
                from = timer
            ).copy(completedInCycle = completed, pendingReport = report, storedReports = stored)
        }
        // Mola bitti: sıradaki odak hazır, döngü tamamlandıysa sayaç sıfırlanır
        return afterBreak(timer)
    }

    // Bitir: çalışan veya duraklatılan dönemi erken bitirir.
    // Odak erken bitince "tamamlanmadı" raporu saklanır (gerçekte sayılan süreyle), döngü ilerlemez, soru sorulmaz.
    // Molada Bitir molayı atlar.
    fun finish(timer: FocusTimer, now: ClockReading): FocusTimer {
        // Hazırken bitirilecek bir şey yok
        if (timer.status == FocusStatus.READY) return timer
        // Molaysa atla
        if (timer.phase.isBreak) return afterBreak(timer)
        // Kalan süre
        val remaining = when (timer.status) {
            // Çalışıyorsa bitiş anından
            FocusStatus.RUNNING -> (timer.endsAt?.millisUntil(now) ?: 0L).coerceIn(0L, timer.durationMillis)
            // Duraklatılmışsa kayıttan
            else -> timer.pausedRemainingMillis
        }
        // Erken bitirilen odağın raporu
        val report = FocusSessionReport(
            // Başlangıç
            startedAtEpochMillis = timer.startedAtEpochMillis ?: now.epochMillis,
            // Bitiş: şimdi
            endedAtEpochMillis = now.epochMillis,
            // Planlanan süre
            plannedMinutes = (timer.durationMillis / MINUTE_MILLIS).toInt(),
            // Gerçekte sayılan süre (duraklatmalar sayılmaz)
            focusedMillis = timer.durationMillis - remaining,
            // Görev
            taskId = timer.task?.id,
            // Tamamlanmadı
            completed = false,
            // Sorulmadı
            worked = null,
            // Firestore'daki seans
            sessionId = timer.sessionId,
            // Seansın açıldığı an
            sessionOpenedAt = timer.sessionOpenedAt
        )
        // Aynı odak tekrar hazır, döngü ilerlemez
        return readyFor(FocusPhase.FOCUS, timer).copy(storedReports = timer.storedReports.plusCapped(report))
    }

    // Hazır bekleyen molayı atlar ve odağa geçer
    fun skipBreak(timer: FocusTimer): FocusTimer =
        // Sadece hazır bir molada
        if (timer.status == FocusStatus.READY && timer.phase.isBreak) afterBreak(timer) else timer

    // Hazır bekleyen molanın türünü değiştirir (ör. uzun mola yerine kısa mola)
    fun chooseBreak(timer: FocusTimer, phase: FocusPhase): FocusTimer =
        // Sadece hazır bir molada ve mola türü seçildiyse
        if (timer.status == FocusStatus.READY && timer.phase.isBreak && phase.isBreak) timer.copy(phase = phase) else timer

    // "Çalıştın mı?" cevabını rapora yazar ve raporu saklananlara taşır
    fun answerReport(timer: FocusTimer, worked: Boolean): FocusTimer {
        // Bekleyen rapor yoksa değişiklik yok
        val pending = timer.pendingReport ?: return timer
        // Cevaplı raporu sakla, bekleyeni temizle
        return timer.copy(pendingReport = null, storedReports = timer.storedReports.plusCapped(pending.copy(worked = worked)))
    }

    // Firestore'da açılan seansı, hâlâ süren aynı odağa bağlar (başlangıç anı eşleşmeli).
    // Odak bu arada bittiyse değişiklik olmaz; açık kalan seans sonraki başlatmada puansız kapatılır.
    fun attachSession(timer: FocusTimer, startedAtEpochMillis: Long, sessionId: String, openedAt: ClockReading): FocusTimer =
        // Aynı odak hâlâ sürüyorsa bağla
        if (isSameFocus(timer, startedAtEpochMillis)) timer.copy(sessionId = sessionId, sessionOpenedAt = openedAt) else timer

    // Seans açılamadıysa odağı "puan almayacak" diye işaretler
    fun blockPoints(timer: FocusTimer, startedAtEpochMillis: Long): FocusTimer =
        // Aynı odak hâlâ sürüyorsa işaretle
        if (isSameFocus(timer, startedAtEpochMillis)) timer.copy(pointsBlocked = true) else timer

    // Sayaç, verilen anda başlayan odağı mı gösteriyor (çalışıyor veya duraklatılmış)
    private fun isSameFocus(timer: FocusTimer, startedAtEpochMillis: Long): Boolean =
        // Odakta, hazır değil ve başlangıç anı aynı
        timer.phase == FocusPhase.FOCUS && timer.status != FocusStatus.READY && timer.startedAtEpochMillis == startedAtEpochMillis

    // Görevi seçer veya seçimi kaldırır (sadece odak çalışmıyorken)
    fun selectTask(timer: FocusTimer, task: FocusTask?): FocusTimer =
        // Hazırken seçilebilir
        if (timer.status == FocusStatus.READY) timer.copy(task = task) else timer

    // Moladan sonraki hazır odak. Döngüdeki 4 odak tamamlandıysa sayaç sıfırlanır.
    private fun afterBreak(timer: FocusTimer): FocusTimer =
        // Hazır odak
        readyFor(FocusPhase.FOCUS, timer).copy(
            // Döngü bittiyse baştan
            completedInCycle = if (timer.completedInCycle >= FocusLimits.SESSIONS_PER_CYCLE) 0 else timer.completedInCycle
        )

    // Verilen dönem için hazır durum (görev, döngü ve raporlar korunur)
    private fun readyFor(phase: FocusPhase, from: FocusTimer): FocusTimer = from.copy(
        // Dönem
        phase = phase,
        // Hazır
        status = FocusStatus.READY,
        // Süre ayarlardan gelecek
        durationMillis = 0L,
        // Bitiş anı yok
        endsAt = null,
        // Kalan süre yok
        pausedRemainingMillis = 0L,
        // Başlangıç yok
        startedAtEpochMillis = null,
        // Seans yok
        sessionId = null,
        // Seansın açılış anı yok
        sessionOpenedAt = null,
        // Puan engeli yok
        pointsBlocked = false
    )

    // Rapor listesine ekler, en fazla MAX_STORED_REPORTS tane tutar (en eskiler düşer)
    private fun List<FocusSessionReport>.plusCapped(report: FocusSessionReport): List<FocusSessionReport> =
        // Ekle ve son kayıtları tut
        (this + report).takeLast(FocusLimits.MAX_STORED_REPORTS)
}
