package com.rabis.yakamoz.core.board

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.content.getSystemService
import com.rabis.yakamoz.domain.usecase.BoardAlarm
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

// Pano alarmlarını Android'in alarm servisine kurar ve kaldırır. "Alarmlar ve hatırlatıcılar" izni varsa tam vaktinde,
// yoksa sıradan alarm kurulur (ekran kapalıyken birkaç dakika gecikebilir). Sunucu kullanılmaz.
@Singleton
class BoardAlarmScheduler @Inject constructor(
    // Uygulama bağlamı
    @ApplicationContext private val context: Context
) {

    // Sistemin alarm servisi
    private val alarmManager: AlarmManager? = context.getSystemService()

    // Alarmı kurar (aynı anahtarlı eski alarm varsa yerine geçer)
    fun schedule(alarm: BoardAlarm) {
        // Servis yoksa dur
        val manager = alarmManager ?: return
        // Bekleyen niyet
        val intent = pendingIntent(alarm, create = true) ?: return
        // Tam vaktinde kurulabiliyorsa
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || manager.canScheduleExactAlarms()) {
            // Dene
            try {
                // Telefon uykudayken de tam vaktinde
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, alarm.triggerAtMillis, intent)
                // Kuruldu
                return
            } catch (error: SecurityException) {
                // İzin son anda geri alındıysa sıradan alarma düş
                Log.w(TAG, "Exact board alarm refused", error)
            }
        }
        // Sıradan alarm
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, alarm.triggerAtMillis, intent)
    }

    // Alarmı kaldırır
    fun cancel(alarm: BoardAlarm) {
        // Kurulu niyet varsa
        pendingIntent(alarm, create = false)?.let { intent ->
            // Alarmı kaldır
            alarmManager?.cancel(intent)
            // Niyeti de kaldır
            intent.cancel()
        }
    }

    // Alarmın bekleyen niyeti. Alarmın bilgileri niyete yazılır, alıcı ayrıca bir şey okumaz.
    private fun pendingIntent(alarm: BoardAlarm, create: Boolean): PendingIntent? = PendingIntent.getBroadcast(
        // Bağlam
        context,
        // Anahtar başına ayrı istek kodu
        alarm.key.hashCode(),
        // Alıcıya giden niyet
        Intent(context, BoardAlarmReceiver::class.java).putExtra(EXTRA_ALARM, json.encodeToString(BoardAlarm.serializer(), alarm)),
        // Değiştirilemez; kurarken bilgileri güncelle, kaldırırken sadece var olanı bul
        PendingIntent.FLAG_IMMUTABLE or if (create) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE
    )

    // Sabitler
    companion object {
        // Logcat etiketi
        private const val TAG = "BoardAlarmScheduler"
        // Niyetteki alarm bilgisi
        const val EXTRA_ALARM = "board_alarm"
        // JSON çevirici
        val json = Json { ignoreUnknownKeys = true }
    }
}
