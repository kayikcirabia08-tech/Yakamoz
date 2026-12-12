package com.rabis.yakamoz.core.board

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import com.rabis.yakamoz.MainActivity
import com.rabis.yakamoz.R
import com.rabis.yakamoz.domain.usecase.BoardAlarm
import com.rabis.yakamoz.domain.usecase.BoardAlarmKind
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import javax.inject.Inject
import javax.inject.Singleton

// Pano alarmı çalınca gösterilen yerel bildirim ("Etkinlik hatırlatmaları" kanalı). Dokununca uygulama açılır.
@Singleton
class BoardNotifications @Inject constructor(
    // Uygulama bağlamı
    @ApplicationContext private val context: Context
) {

    // Bildirim yöneticisi
    private val manager = NotificationManagerCompat.from(context)

    // Alarmın bildirimini gösterir
    fun show(alarm: BoardAlarm) {
        // İzin yoksa veya bildirimler kapalıysa gösterme
        if (!canPost()) return
        // Kanal hazır olsun
        ensureChannel()
        // Başlık türe göre
        val title = context.getString(
            // Tür
            when (alarm.kind) {
                // Yarın (etkinlik)
                BoardAlarmKind.EVENT_DAY_BEFORE -> R.string.board_alarm_event_tomorrow
                // 1 saat sonra
                BoardAlarmKind.EVENT_HOUR_BEFORE -> R.string.board_alarm_event_soon
                // Şimdi
                BoardAlarmKind.EVENT_START -> R.string.board_alarm_event_now
                // Yarın (hatırlatma)
                BoardAlarmKind.REMINDER_EVE -> R.string.board_alarm_reminder_tomorrow
                // Bugün
                BoardAlarmKind.REMINDER_MORNING -> R.string.board_alarm_reminder_today
            },
            // Konu veya metin
            alarm.title
        )
        // Metin: oda, saat ve yer
        val body = alarm.eventStartsAtMillis?.let { startsAt ->
            // Saat (telefonun diline ve saat dilimine göre kısa biçim)
            val time = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).format(Instant.ofEpochMilli(startsAt).atZone(ZoneId.systemDefault()))
            // Yer varsa üçlü, yoksa ikili
            if (alarm.place.isNotBlank()) context.getString(R.string.board_alarm_event_body_place, alarm.roomName, time, alarm.place)
            // Yer yok
            else context.getString(R.string.board_alarm_event_body, alarm.roomName, time)
        } ?: alarm.roomName
        // Bildirim
        val notification = NotificationCompat.Builder(context, CHANNEL_BOARD)
            // Küçük ikon
            .setSmallIcon(R.drawable.ic_event)
            // Başlık
            .setContentTitle(title)
            // Metin
            .setContentText(body)
            // Dokununca uygulamayı aç
            .setContentIntent(openAppIntent(alarm))
            // Dokununca kapansın
            .setAutoCancel(true)
            // Hatırlatma kategorisi
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            // Hazırla
            .build()
        // Göster (alarm başına ayrı bildirim; izin yukarıda kontrol edildi)
        try {
            // Göster
            manager.notify(TAG_BOARD, alarm.key.hashCode(), notification)
        } catch (error: SecurityException) {
            // İzin son anda kaldırıldı, gösterilemez
        }
    }

    // Bildirim gösterilebilir mi
    private fun canPost(): Boolean {
        // Android 13 ve üstünde çalışma anı izni gerekir
        val permitted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            // İzin verilmiş mi
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        // İzin ve ayar birlikte
        return permitted && manager.areNotificationsEnabled()
    }

    // Kanalı oluşturur (zaten varsa bir şey değişmez)
    private fun ensureChannel() {
        // Sistem bildirim yöneticisi
        val system = context.getSystemService<NotificationManager>() ?: return
        // Yüksek önemde kanal: hatırlatma kaçırılmasın
        val channel = NotificationChannel(CHANNEL_BOARD, context.getString(R.string.board_channel_name), NotificationManager.IMPORTANCE_HIGH).apply {
            // Ayarlarda görünen açıklama
            description = context.getString(R.string.board_channel_description)
        }
        // Oluştur
        system.createNotificationChannel(channel)
    }

    // Uygulamayı açan niyet
    private fun openAppIntent(alarm: BoardAlarm): PendingIntent = PendingIntent.getActivity(
        // Bağlam
        context,
        // Alarm başına istek kodu
        alarm.key.hashCode(),
        // Açık olan aktiviteyi öne getir
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        // Değiştirilemez
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    // Sabitler
    private companion object {
        // Kanalın kimliği
        const val CHANNEL_BOARD = "board_reminders"
        // Bildirim etiketi
        const val TAG_BOARD = "board_alarm"
    }
}
