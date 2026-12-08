package com.rabis.yakamoz.core.focus

import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.content.ContextCompat
import com.rabis.yakamoz.domain.model.FocusStatus
import com.rabis.yakamoz.domain.repository.FocusRepository
import com.rabis.yakamoz.domain.usecase.FocusTimerRules
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

// Sayaç çalışırken açık kalan foreground service. Tek işi kalıcı bildirimi göstermek ve bildirimdeki
// "Duraklat" / "Devam et" komutlarını repository'ye iletmektir. Süreyi kendisi saymaz; kalan süre
// her zaman kayıtlı bitiş anından hesaplanır. Sayaç çalışmıyorsa kendini kapatır.
// Android 14+ kuralı: servis türü "specialUse" olarak bildirilir (manifest'te gerekçesiyle birlikte).
@AndroidEntryPoint
class FocusTimerService : Service() {

    // Sayacın sahibi (Hilt verir)
    @Inject
    lateinit var repository: FocusRepository

    // Bildirimler (Hilt verir)
    @Inject
    lateinit var notifications: FocusNotifications

    // Servisin işleri için kapsam, servis kapanınca iptal edilir
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    // Sayacı izleyen iş (bir kez başlatılır)
    private var observer: Job? = null

    // En son başlatma isteğinin numarası (kapanırken yeni bir istek gelmişse kapanmamak için)
    private var lastStartId = 0

    // Son gösterilen çalışma bildirimi (aynı servis tekrar başlatılırsa hemen bu gösterilir)
    private var lastNotification: Notification? = null

    // Bu servis bağlanarak kullanılmaz
    override fun onBind(intent: Intent?): IBinder? = null

    // Her başlatma isteğinde çalışır
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // İsteğin numarasını sakla
        lastStartId = startId
        // Komut
        val action = intent?.action
        // Foreground olarak başlatıldıysa Android birkaç saniye içinde bildirim bekler: hemen göster
        if (action != ACTION_PAUSE) enterForeground(lastNotification ?: notifications.preparing())
        // Komutu uygula, sonra sayacı izlemeye başla
        scope.launch {
            // Bildirimdeki butonlar
            when (action) {
                // "Duraklat"
                ACTION_PAUSE -> repository.pause()
                // "Devam et"
                ACTION_RESUME -> repository.resume()
            }
            // İzleme henüz başlamadıysa başlat
            if (observer == null) observer = scope.launch { observe() }
        }
        // Android servisi kapatırsa kendisi yeniden başlatmasın; uygulama açılınca doğru durum zaten hesaplanır
        return START_NOT_STICKY
    }

    // Servis kapanırken işleri iptal et
    override fun onDestroy() {
        // Kapsamı iptal et
        scope.cancel()
        // Android'in kendi kapanış işleri
        super.onDestroy()
    }

    // Sayacı izler: çalışırken bildirimi günceller, çalışmıyorsa servisi kapatır
    private suspend fun observe() {
        // Sayaç ve süre ayarı birlikte
        repository.timer.combine(repository.settings) { timer, settings -> timer to settings }.collect { (timer, settings) ->
            // Çalışıyor mu
            if (timer.status == FocusStatus.RUNNING) {
                // Kalan süre
                val remaining = FocusTimerRules.remainingMillis(timer, settings, repository.now())
                // Bildirimi kur
                val notification = notifications.running(timer, remaining)
                // Sakla
                lastNotification = notification
                // Göster
                enterForeground(notification)
            } else {
                // Kalıcı bildirimi kaldır
                stopForeground(STOP_FOREGROUND_REMOVE)
                // Son bildirim artık geçersiz
                lastNotification = null
                // Bu arada yeni bir istek gelmediyse kapan
                stopSelfResult(lastStartId)
            }
        }
    }

    // Servisi bildirimle birlikte ön plana alır (zaten öndeyse bildirimi günceller)
    private fun enterForeground(notification: Notification) {
        // Android 12+ arka plandan başlatma kısıtına takılırsa çökmesin
        try {
            // Android 14 ve üstünde servis türü de verilir
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                // Özel kullanım türüyle
                startForeground(FocusNotifications.RUNNING_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                // Türsüz
                startForeground(FocusNotifications.RUNNING_ID, notification)
            }
        } catch (error: IllegalStateException) {
            // İzin verilmedi: bildirim gösterilemez ama sayaç ve bitiş alarmı çalışmaya devam eder
            Log.w(TAG, "Foreground service başlatılamadı", error)
        }
    }

    // Sınıfa ait sabit değerler ve yardımcılar
    companion object {
        // Logcat etiketi
        private const val TAG = "FocusTimerService"

        // Sadece durumu eşitle (bildirimi göster)
        const val ACTION_SYNC = "com.rabis.yakamoz.focus.SYNC"

        // Bildirimdeki "Duraklat"
        const val ACTION_PAUSE = "com.rabis.yakamoz.focus.PAUSE"

        // Bildirimdeki "Devam et"
        const val ACTION_RESUME = "com.rabis.yakamoz.focus.RESUME"

        // Servise giden komut niyeti
        fun intent(context: Context, action: String): Intent =
            // Bu servise, verilen komutla
            Intent(context, FocusTimerService::class.java).setAction(action)

        // Servisi foreground olarak başlatır. Uygulama ön plandayken çağrılmalıdır;
        // Android arka plandan başlatmaya izin vermezse sessizce vazgeçer (alarm yine çalar).
        fun start(context: Context) {
            // Kısıta takılırsa çökmesin
            try {
                // Foreground service olarak başlat
                ContextCompat.startForegroundService(context, intent(context, ACTION_SYNC))
            } catch (error: IllegalStateException) {
                // İzin verilmedi
                Log.w(TAG, "Foreground service başlatılamadı", error)
            }
        }
    }
}
