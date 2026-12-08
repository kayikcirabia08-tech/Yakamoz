package com.rabis.yakamoz.domain.repository

import com.rabis.yakamoz.domain.model.ClockReading
import com.rabis.yakamoz.domain.model.FocusPhase
import com.rabis.yakamoz.domain.model.FocusSettings
import com.rabis.yakamoz.domain.model.FocusTask
import com.rabis.yakamoz.domain.model.FocusTimer
import com.rabis.yakamoz.domain.model.PointsFeedback
import kotlinx.coroutines.flow.Flow

// Odak sayacının tek sahibi. Ekranlar, bildirimdeki butonlar ve bitiş alarmı sayacı hep bunun üzerinden değiştirir.
// Sayaç bu telefonda tutulur. Odak seansları ayrıca Firestore'da açılıp kapatılır (puan için, PointsRepository üzerinden).
interface FocusRepository {

    // Süre seçimi
    val settings: Flow<FocusSettings>

    // Sayacın durumu
    val timer: Flow<FocusTimer>

    // Bildirim izni bir kez soruldu mu
    val notificationPermissionAsked: Flow<Boolean>

    // Tam vaktinde alarm açıklaması kapatıldı mı
    val exactAlarmNoticeDismissed: Flow<Boolean>

    // Son kapanan seansın puan bilgisi ("+25 puan"). Gösterildikten sonra consumePointsFeedback ile silinir.
    val pointsFeedback: Flow<PointsFeedback?>

    // Gösterilen puan bilgisini siler (aynı kimlikliyse)
    fun consumePointsFeedback(id: Long)

    // Şu anın saat okuması (kalan süreyi hesaplamak için)
    fun now(): ClockReading

    // Süre seçimini kaydeder
    suspend fun saveSettings(settings: FocusSettings)

    // Hazır dönemi başlatır
    suspend fun start()

    // Çalışan dönemi duraklatır
    suspend fun pause()

    // Duraklatılan dönemi devam ettirir
    suspend fun resume()

    // Dönemi erken bitirir (odakta tamamlanmadı raporu saklanır, molada mola atlanır)
    suspend fun finish()

    // Hazır bekleyen molayı atlar
    suspend fun skipBreak()

    // Hazır bekleyen molanın türünü seçer (kısa veya uzun)
    suspend fun chooseBreak(phase: FocusPhase)

    // "Çalıştın mı?" sorusunu cevaplar
    suspend fun answerReport(worked: Boolean)

    // Görevi seçer veya seçimi kaldırır
    suspend fun selectTask(task: FocusTask?)

    // Süre dolduysa dönemi tamamlar (bitiş alarmı ve uygulama içindeki zamanlayıcı çağırır)
    suspend fun completeIfDue()

    // Uygulama öne gelince: süresi dolan dönemi tamamlar, sayaç çalışıyorsa bildirimi ve alarmı yeniden kurar
    suspend fun onAppForeground()

    // Bildirim izninin sorulduğunu kaydeder
    suspend fun markNotificationPermissionAsked()

    // Tam vaktinde alarm açıklamasının kapatıldığını kaydeder
    suspend fun dismissExactAlarmNotice()
}
