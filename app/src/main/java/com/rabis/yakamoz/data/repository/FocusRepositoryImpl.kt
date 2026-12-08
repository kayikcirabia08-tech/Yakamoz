package com.rabis.yakamoz.data.repository

import android.content.Context
import com.rabis.yakamoz.core.focus.AndroidFocusClock
import com.rabis.yakamoz.core.focus.FocusAlarmScheduler
import com.rabis.yakamoz.core.focus.FocusNotifications
import com.rabis.yakamoz.core.focus.FocusTimerService
import com.rabis.yakamoz.data.local.FocusDataStore
import com.rabis.yakamoz.domain.model.ClockReading
import com.rabis.yakamoz.domain.model.FocusPhase
import com.rabis.yakamoz.domain.model.FocusSettings
import com.rabis.yakamoz.domain.model.FocusStatus
import com.rabis.yakamoz.domain.model.FocusTask
import com.rabis.yakamoz.domain.model.FocusTimer
import com.rabis.yakamoz.domain.repository.FocusRepository
import com.rabis.yakamoz.domain.usecase.FocusTimerRules
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

// FocusRepository'nin gerçek uygulaması. Her değişiklik aynı sırayla yapılır:
// 1) Kayıtlı durum okunur, 2) süresi dolmuş bir dönem varsa önce o tamamlanır, 3) istenen geçiş kurallarla uygulanır,
// 4) yeni durum DataStore'a yazılır, 5) yan etkiler (alarm, bildirim, foreground service) yeni duruma göre ayarlanır.
// Kilit (Mutex) sayesinde iki değişiklik (ör. bildirimden "Duraklat" ve tam o an çalan bitiş alarmı) birbirini ezmez.
@Singleton
class FocusRepositoryImpl @Inject constructor(
    // Servisi başlatmak için uygulama bağlamı
    @ApplicationContext private val context: Context,
    // Telefondaki kayıt
    private val store: FocusDataStore,
    // Saat okuması
    private val clock: AndroidFocusClock,
    // Bitiş alarmı
    private val alarms: FocusAlarmScheduler,
    // Bildirimler
    private val notifications: FocusNotifications
) : FocusRepository {

    // Aynı anda tek değişiklik
    private val mutex = Mutex()

    // Uygulama açık kaldığı sürece yaşayan kapsam (uygulama içindeki bitiş zamanlayıcısı için)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // Süre seçimi
    override val settings: Flow<FocusSettings> = store.settings

    // Sayacın durumu
    override val timer: Flow<FocusTimer> = store.timer

    // Bildirim izni soruldu mu
    override val notificationPermissionAsked: Flow<Boolean> = store.notificationPermissionAsked

    // Tam vaktinde alarm açıklaması kapatıldı mı
    override val exactAlarmNoticeDismissed: Flow<Boolean> = store.exactAlarmNoticeDismissed

    // Uygulama açıkken bitişi alarm beklemeden yakalayan zamanlayıcı.
    // Sayaç her değiştiğinde önceki bekleme iptal edilir; çalışıyorsa bitiş anına kadar beklenir.
    // Telefon derin uykudaysa bu bekleme uzayabilir, o durumda bitiş alarmı devreye girer.
    init {
        // Arka planda izle
        scope.launch {
            // Her yeni durumda öncekini iptal et
            store.timer.collectLatest { current ->
                // Sadece çalışırken
                if (current.status != FocusStatus.RUNNING) return@collectLatest
                // Bitiş anına kalan süre
                val remaining = current.endsAt?.millisUntil(clock.now()) ?: 0L
                // O ana kadar bekle
                delay(remaining.coerceAtLeast(0L))
                // Süre dolduysa tamamla
                completeIfDue()
            }
        }
    }

    // Şu anın saat okuması
    override fun now(): ClockReading = clock.now()

    // Süre seçimini kaydeder
    override suspend fun saveSettings(settings: FocusSettings) = store.saveSettings(settings)

    // Hazır dönemi başlatır
    override suspend fun start() = change { timer, settings, now -> FocusTimerRules.start(timer, settings, now) }

    // Çalışan dönemi duraklatır
    override suspend fun pause() = change { timer, _, now -> FocusTimerRules.pause(timer, now) }

    // Duraklatılan dönemi devam ettirir
    override suspend fun resume() = change { timer, _, now -> FocusTimerRules.resume(timer, now) }

    // Dönemi erken bitirir
    override suspend fun finish() = change { timer, _, now -> FocusTimerRules.finish(timer, now) }

    // Hazır bekleyen molayı atlar
    override suspend fun skipBreak() = change { timer, _, _ -> FocusTimerRules.skipBreak(timer) }

    // Molanın türünü seçer
    override suspend fun chooseBreak(phase: FocusPhase) = change { timer, _, _ -> FocusTimerRules.chooseBreak(timer, phase) }

    // "Çalıştın mı?" cevabı
    override suspend fun answerReport(worked: Boolean) = change { timer, _, _ -> FocusTimerRules.answerReport(timer, worked) }

    // Görev seçimi
    override suspend fun selectTask(task: FocusTask?) = change { timer, _, _ -> FocusTimerRules.selectTask(timer, task) }

    // Süre dolduysa tamamlar (değişiklik fonksiyonu zaten önce bunu yapar)
    override suspend fun completeIfDue() = change { timer, _, _ -> timer }

    // Uygulama öne gelince: süre dolduysa tamamla, çalışıyorsa alarmı ve bildirimi yeniden kur
    // (telefon yeniden başladıysa alarm silinmiş olur, izin değiştiyse alarmın türü değişir)
    override suspend fun onAppForeground() {
        // Önce süresi dolanı tamamla
        completeIfDue()
        // Güncel durum
        val current = store.timer.first()
        // Çalışmıyorsa yapacak bir şey yok
        if (current.status != FocusStatus.RUNNING) return
        // Alarmı yeniden kur
        alarms.schedule(current.endsAt?.millisUntil(clock.now()) ?: 0L)
        // Kalıcı bildirim (servis zaten açıksa sadece güncellenir)
        FocusTimerService.start(context)
    }

    // Bildirim izninin sorulduğunu kaydeder
    override suspend fun markNotificationPermissionAsked() = store.markNotificationPermissionAsked()

    // Tam vaktinde alarm açıklamasını kapatır
    override suspend fun dismissExactAlarmNotice() = store.dismissExactAlarmNotice()

    // Ortak değişiklik akışı (sınıfın başındaki açıklamadaki 5 adım)
    private suspend fun change(transition: (FocusTimer, FocusSettings, ClockReading) -> FocusTimer) {
        // Kilidi al
        mutex.withLock {
            // Kayıtlı durum
            val before = store.timer.first()
            // Süre ayarı
            val settings = store.settings.first()
            // Şu an
            val now = clock.now()
            // Süresi dolmuş dönem varsa önce tamamla
            val completed = FocusTimerRules.complete(before, now)
            // Tamamlanmış (veya aynı) durumdan istenen geçiş
            val after = transition(completed ?: before, settings, now)
            // Değiştiyse kaydet
            if (after != before) store.saveTimer(after)
            // Yan etkileri ayarla
            applyEffects(before = before, after = after, endedPhase = if (completed != null) before.phase else null, settings = settings, now = now)
        }
    }

    // Alarm, bildirim ve foreground service'i yeni duruma göre ayarlar
    private fun applyEffects(before: FocusTimer, after: FocusTimer, endedPhase: FocusPhase?, settings: FocusSettings, now: ClockReading) {
        // Kalan süre
        val remaining = FocusTimerRules.remainingMillis(after, settings, now)
        // Çalışıyorsa bitiş alarmı kurulu olsun, değilse iptal
        if (after.status == FocusStatus.RUNNING) alarms.schedule(remaining) else alarms.cancel()
        // Duraklatıldıysa "duraklatıldı" bildirimi, değilse kaldır
        if (after.status == FocusStatus.PAUSED) notifications.showPaused(after, remaining) else notifications.cancelPaused()
        // Yeni başladıysa veya devam ettiyse
        if (after.status == FocusStatus.RUNNING && before.status != FocusStatus.RUNNING) {
            // Eski "bitti" bildirimi kalmasın
            notifications.cancelPhaseEnded()
            // Kalıcı bildirimi gösteren servisi başlat (durmaya geçince servis kendini kapatır)
            FocusTimerService.start(context)
        }
        // Süre doğal olarak bittiyse titreşimli bildirim
        if (endedPhase != null) notifications.showPhaseEnded(endedPhase)
    }
}
