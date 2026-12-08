package com.rabis.yakamoz.core.focus

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.core.content.getSystemService
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

// Sayacın bitiş anına alarm kurar. Uygulama kapalı olsa bile alarm FocusAlarmReceiver'ı uyandırır.
// "Alarmlar ve hatırlatıcılar" izni varsa alarm tam vaktinde çalar. Yoksa sıradan alarm kurulur;
// telefon derin uykudaysa (ekran kapalı, hareketsiz) birkaç dakika gecikebilir.
@Singleton
class FocusAlarmScheduler @Inject constructor(
    // Alarm servisine ulaşmak için uygulama bağlamı
    @ApplicationContext private val context: Context
) {

    // Android'in alarm servisi
    private val alarmManager: AlarmManager? = context.getSystemService()

    // Tam vaktinde alarm kurulabilir mi (Android 12 öncesinde izin gerekmez)
    fun canScheduleExact(): Boolean =
        // Android 12 ve üstünde izni sor, öncesinde hep açık
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager?.canScheduleExactAlarms() == true

    // Kalan süre sonrasına alarm kurar (önceki alarm varsa yerine geçer)
    fun schedule(remainingMillis: Long) {
        // Alarm servisi yoksa yapacak bir şey yok
        val manager = alarmManager ?: return
        // Çalma anı: açılıştan beri geçen süreye göre (saat ayarından etkilenmez)
        val triggerAt = SystemClock.elapsedRealtime() + remainingMillis.coerceAtLeast(0L)
        // Tam vaktinde mi
        if (canScheduleExact()) {
            // İzin sonradan geri alınırsa hata fırlatabilir
            try {
                // Derin uykuda da tam vaktinde çalan alarm
                manager.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pendingIntent())
                // Kuruldu
                return
            } catch (error: SecurityException) {
                // İzin yok: sıradan alarma düş
                Log.w(TAG, "Tam vaktinde alarm kurulamadı, sıradan alarm kullanılıyor", error)
            }
        }
        // Derin uykuda biraz gecikebilen sıradan alarm
        manager.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pendingIntent())
    }

    // Kurulu alarmı iptal eder
    fun cancel() {
        // Aynı niyetle kurulmuş alarmı iptal et
        alarmManager?.cancel(pendingIntent())
    }

    // Alarm çalınca FocusAlarmReceiver'ı çalıştıran niyet (her seferinde aynı, böylece yeni alarm eskisinin yerine geçer)
    private fun pendingIntent(): PendingIntent = PendingIntent.getBroadcast(
        // Bağlam
        context,
        // İstek kodu
        REQUEST_ALARM,
        // Alıcıya giden niyet
        Intent(context, FocusAlarmReceiver::class.java),
        // Değiştirilemez, varsa güncelle
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    // Sınıfa ait sabit değerler
    private companion object {
        // Logcat etiketi
        const val TAG = "FocusAlarmScheduler"

        // Alarm niyetinin istek kodu
        const val REQUEST_ALARM = 3001
    }
}
