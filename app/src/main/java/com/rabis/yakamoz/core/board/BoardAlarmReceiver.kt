package com.rabis.yakamoz.core.board

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.rabis.yakamoz.domain.usecase.BoardAlarm
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

// Pano alarmı çalınca bildirimi gösterir. Alarmın bilgileri niyetin içindedir, hiçbir okuma yapılmaz.
@AndroidEntryPoint
class BoardAlarmReceiver : BroadcastReceiver() {

    // Bildirimler (Hilt verir)
    @Inject
    lateinit var notifications: BoardNotifications

    // Alarm geldi
    override fun onReceive(context: Context, intent: Intent) {
        // Alarmın bilgisi
        val text = intent.getStringExtra(BoardAlarmScheduler.EXTRA_ALARM) ?: return
        // Çöz (bozuksa dur)
        val alarm = runCatching { BoardAlarmScheduler.json.decodeFromString(BoardAlarm.serializer(), text) }.getOrNull() ?: return
        // Bildirimi göster
        notifications.show(alarm)
    }
}
