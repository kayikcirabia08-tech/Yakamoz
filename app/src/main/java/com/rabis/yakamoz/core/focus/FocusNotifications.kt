package com.rabis.yakamoz.core.focus

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import com.rabis.yakamoz.MainActivity
import com.rabis.yakamoz.R
import com.rabis.yakamoz.domain.model.FocusPhase
import com.rabis.yakamoz.domain.model.FocusTimer
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

// Odak sayacının bildirimleri. İki kanal vardır:
// "Odak sayacı" sessiz ve kalıcıdır, sayaç çalışırken veya duraklatılmışken kalan süreyi gösterir.
// "Odak ve mola bitişi" yüksek öncelikli ve titreşimlidir, süre bitince haber verir.
// Kanal, kullanıcının Android ayarlarında her bildirim türünü ayrı ayrı açıp kapatabilmesini sağlar.
@Singleton
class FocusNotifications @Inject constructor(
    // Metinlere ve sistem servislerine ulaşmak için uygulama bağlamı
    @ApplicationContext private val context: Context
) {

    // Bildirim göndermek için
    private val manager = NotificationManagerCompat.from(context)

    // Bildirim gösterilebilir mi (Android 13+ izni ve kullanıcının uygulama bildirim ayarı)
    fun canPost(): Boolean {
        // Android 13 ve üstünde çalışma anı izni gerekir
        val permitted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            // İzin verilmiş mi
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        // İzin ve ayar birlikte
        return permitted && manager.areNotificationsEnabled()
    }

    // Foreground service hemen başlarken gösterilen geçici bildirim (asıl içerik birkaç milisaniye sonra gelir)
    fun preparing(): Notification = ongoingBuilder()
        // "Odak sayacı hazırlanıyor"
        .setContentTitle(context.getString(R.string.focus_notification_preparing))
        // Bildirimi oluştur
        .build()

    // Sayaç çalışırken gösterilen kalıcı bildirim. Kalan süreyi Android'in kendi geri sayımı gösterir,
    // uygulama her saniye bildirimi güncellemez (pil için).
    fun running(timer: FocusTimer, remainingMillis: Long): Notification = ongoingBuilder()
        // Dönemin adı ("Odak", "Mola")
        .setContentTitle(context.getString(timer.phase.titleRes()))
        // Açıklama: görev varsa "Şu an: ...", yoksa döneme göre kısa bir söz
        .setContentText(runningText(timer))
        // Bitiş anı (duvar saati)
        .setWhen(System.currentTimeMillis() + remainingMillis)
        // Zaman yerine kronometre göster
        .setUsesChronometer(true)
        // Kronometre geri saysın
        .setChronometerCountDown(true)
        // Zaman görünsün
        .setShowWhen(true)
        // "Duraklat" butonu
        .addAction(R.drawable.ic_pause, context.getString(R.string.focus_action_pause), servicePendingIntent(FocusTimerService.ACTION_PAUSE))
        // Bildirimi oluştur
        .build()

    // Duraklatılmış sayacın bildirimi (foreground service kapanır, bu normal bir bildirimdir)
    @SuppressLint("MissingPermission")
    fun showPaused(timer: FocusTimer, remainingMillis: Long) {
        // İzin yoksa gösterme
        if (!canPost()) return
        // Kanallar hazır olsun
        ensureChannels()
        // Bildirimi kur
        val notification = ongoingBuilder()
            // "Odak duraklatıldı"
            .setContentTitle(context.getString(R.string.focus_notification_paused_title, context.getString(timer.phase.titleRes())))
            // "12:34 kaldı"
            .setContentText(context.getString(R.string.focus_notification_paused_text, formatClock(remainingMillis)))
            // Kaydırarak kapatılabilsin
            .setOngoing(false)
            // "Devam et" butonu: foreground service'i yeniden başlatır
            .addAction(R.drawable.ic_play, context.getString(R.string.focus_action_resume), resumePendingIntent())
            // Bildirimi oluştur
            .build()
        // Göster (izin yukarıda kontrol edildi)
        manager.notify(PAUSED_ID, notification)
    }

    // Duraklatılmış bildirimini kaldırır
    fun cancelPaused() {
        // Kaldır
        manager.cancel(PAUSED_ID)
    }

    // Süre bitince titreşimli bildirim gösterir. Bildirim izni yoksa en azından titreşir.
    @SuppressLint("MissingPermission")
    fun showPhaseEnded(phase: FocusPhase) {
        // Bildirim gösterilemiyorsa sadece titret
        if (!canPost()) {
            // Titreşim
            vibrate()
            // Bitti
            return
        }
        // Kanallar hazır olsun
        ensureChannels()
        // Biten dönem odak mı
        val focusEnded = phase == FocusPhase.FOCUS
        // Bildirimi kur
        val notification = NotificationCompat.Builder(context, CHANNEL_DONE)
            // Küçük ikon
            .setSmallIcon(R.drawable.ic_tab_focus_filled)
            // Başlık
            .setContentTitle(context.getString(if (focusEnded) R.string.focus_notification_focus_done_title else R.string.focus_notification_break_done_title))
            // Açıklama
            .setContentText(context.getString(if (focusEnded) R.string.focus_notification_focus_done_text else R.string.focus_notification_break_done_text))
            // Yüksek öncelik (Android 7 ve öncesi için; sonrasında kanal belirler)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            // Tür: hatırlatma
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            // Titreşim (Android 7 ve öncesi için; sonrasında kanal belirler)
            .setVibrate(VIBRATION_PATTERN)
            // Dokununca Odak sekmesini aç
            .setContentIntent(openFocusPendingIntent())
            // Dokununca kapansın
            .setAutoCancel(true)
            // Bildirimi oluştur
            .build()
        // Göster (izin yukarıda kontrol edildi)
        manager.notify(DONE_ID, notification)
    }

    // Bitiş bildirimini kaldırır (yeni dönem başlarken)
    fun cancelPhaseEnded() {
        // Kaldır
        manager.cancel(DONE_ID)
    }

    // Kanalları oluşturur. Zaten varsa Android bir şey değiştirmez, tekrar çağırmak güvenlidir.
    fun ensureChannels() {
        // Sistem bildirim servisi
        val system = context.getSystemService<NotificationManager>() ?: return
        // Sessiz kalıcı sayaç kanalı
        val running = NotificationChannel(CHANNEL_RUNNING, context.getString(R.string.focus_channel_running_name), NotificationManager.IMPORTANCE_LOW).apply {
            // Kanalın açıklaması (Android ayarlarında görünür)
            description = context.getString(R.string.focus_channel_running_description)
            // Rozet gösterme
            setShowBadge(false)
        }
        // Titreşimli bitiş kanalı
        val done = NotificationChannel(CHANNEL_DONE, context.getString(R.string.focus_channel_done_name), NotificationManager.IMPORTANCE_HIGH).apply {
            // Kanalın açıklaması
            description = context.getString(R.string.focus_channel_done_description)
            // Titreşim açık
            enableVibration(true)
            // Titreşim deseni
            vibrationPattern = VIBRATION_PATTERN
        }
        // İkisini birden oluştur
        system.createNotificationChannels(listOf(running, done))
    }

    // Kalıcı sayaç bildirimlerinin ortak kısmı
    private fun ongoingBuilder(): NotificationCompat.Builder {
        // Kanallar hazır olsun
        ensureChannels()
        // Ortak ayarlar
        return NotificationCompat.Builder(context, CHANNEL_RUNNING)
            // Küçük ikon (zamanlayıcı)
            .setSmallIcon(R.drawable.ic_tab_focus_filled)
            // Kaydırarak kapatılamasın (Android 14+ yine de izin verebilir; sayaç bundan etkilenmez)
            .setOngoing(true)
            // Güncellenince tekrar ses veya titreşim olmasın
            .setOnlyAlertOnce(true)
            // Sessiz
            .setSilent(true)
            // Tür: kronometre
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            // Şifreli kilit ekranında içerik (görev adı) gizlensin, sadece bildirimin varlığı görünsün
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            // Dokununca Odak sekmesini aç
            .setContentIntent(openFocusPendingIntent())
            // Foreground service bildirimi hemen gösterilsin (Android 12+ 10 saniye bekletebiliyor)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
    }

    // Çalışırken bildirimin açıklaması
    private fun runningText(timer: FocusTimer): String {
        // Odakta görev seçiliyse "Şu an: ..."
        val task = timer.task
        // Odak ve görev var
        if (timer.phase == FocusPhase.FOCUS && task != null) return context.getString(R.string.focus_current_task, task.title)
        // Yoksa döneme göre kısa söz
        return context.getString(if (timer.phase.isBreak) R.string.focus_notification_running_break_text else R.string.focus_notification_running_focus_text)
    }

    // Servise komut gönderen niyet (ör. "Duraklat"; servis zaten çalışırken kullanılır)
    private fun servicePendingIntent(action: String): PendingIntent = PendingIntent.getService(
        // Bağlam
        context,
        // İstek kodu
        REQUEST_PAUSE,
        // Servise giden komut
        FocusTimerService.intent(context, action),
        // Değiştirilemez, varsa güncelle
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    // "Devam et": servis kapalıyken foreground service olarak başlatır.
    // Bildirimdeki bir butona basmak Android'in "kullanıcı etkileşimi" istisnasına girer, arka plandan başlatmaya izin verilir.
    private fun resumePendingIntent(): PendingIntent = PendingIntent.getForegroundService(
        // Bağlam
        context,
        // İstek kodu
        REQUEST_RESUME,
        // Servise giden komut
        FocusTimerService.intent(context, FocusTimerService.ACTION_RESUME),
        // Değiştirilemez, varsa güncelle
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    // Uygulamayı Odak sekmesinde açan niyet
    private fun openFocusPendingIntent(): PendingIntent = PendingIntent.getActivity(
        // Bağlam
        context,
        // İstek kodu
        REQUEST_OPEN,
        // Açık olan aktiviteyi öne getir, yeni bir kopya açma
        Intent(context, MainActivity::class.java)
            // Odak sekmesini aç
            .putExtra(MainActivity.EXTRA_OPEN_FOCUS, true)
            // Varsa mevcut aktiviteye gönder
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        // Değiştirilemez, varsa güncelle
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    // Bildirim izni yokken bitişi titreşimle haber verir
    private fun vibrate() {
        // Telefonun titreşim motoru (Android 12+ yeni yoldan)
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Titreşim yöneticisinden varsayılan motor
            context.getSystemService<VibratorManager>()?.defaultVibrator
        } else {
            // Eski yol
            @Suppress("DEPRECATION")
            context.getSystemService<Vibrator>()
        }
        // Motor yoksa titreme
        if (vibrator?.hasVibrator() != true) return
        // Desenle bir kez titret
        vibrator.vibrate(VibrationEffect.createWaveform(VIBRATION_PATTERN, NO_REPEAT))
    }

    // Sınıfa ait sabit değerler
    companion object {
        // Sayaç kanalının kimliği
        private const val CHANNEL_RUNNING = "focus_timer"

        // Bitiş kanalının kimliği
        private const val CHANNEL_DONE = "focus_done"

        // Foreground service bildiriminin kimliği
        const val RUNNING_ID = 1001

        // Duraklatılmış bildiriminin kimliği
        private const val PAUSED_ID = 1002

        // Bitiş bildiriminin kimliği
        private const val DONE_ID = 1003

        // "Duraklat" niyetinin istek kodu
        private const val REQUEST_PAUSE = 2001

        // "Devam et" niyetinin istek kodu
        private const val REQUEST_RESUME = 2002

        // Uygulamayı açan niyetin istek kodu
        private const val REQUEST_OPEN = 2003

        // Titreşim deseni: bekle, titre, bekle, titre (milisaniye)
        private val VIBRATION_PATTERN = longArrayOf(0L, 400L, 200L, 400L)

        // Titreşim tekrar etmesin
        private const val NO_REPEAT = -1
    }
}

// Dönemin bildirimdeki ve ekrandaki adı
@StringRes
fun FocusPhase.titleRes(): Int = when (this) {
    // "Odak"
    FocusPhase.FOCUS -> R.string.focus_phase_focus
    // "Mola"
    FocusPhase.SHORT_BREAK -> R.string.focus_phase_short_break
    // "Uzun mola"
    FocusPhase.LONG_BREAK -> R.string.focus_phase_long_break
}

// Kalan süreyi "dakika:saniye" biçiminde yazar (ör. 18:42). Saniyeler yukarı yuvarlanır, böylece 00:00 tam bitişte görünür.
fun formatClock(millis: Long): String {
    // Toplam saniye (yukarı yuvarlanmış)
    val totalSeconds = (millis.coerceAtLeast(0L) + MILLIS_PER_SECOND - 1) / MILLIS_PER_SECOND
    // Dakika ve saniye, rakamlar her dilde aynı
    return String.format(Locale.ROOT, "%02d:%02d", totalSeconds / SECONDS_PER_MINUTE, totalSeconds % SECONDS_PER_MINUTE)
}

// Bir saniyenin milisaniye karşılığı
private const val MILLIS_PER_SECOND = 1_000L

// Bir dakikanın saniye karşılığı
private const val SECONDS_PER_MINUTE = 60L
