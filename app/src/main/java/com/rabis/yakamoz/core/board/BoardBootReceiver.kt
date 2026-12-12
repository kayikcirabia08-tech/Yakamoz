package com.rabis.yakamoz.core.board

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

// Telefon yeniden başlayınca (veya uygulama güncellenince) Android kurulu alarmları siler. Bu alıcı, telefonda saklanan
// pano alarmlarını yeniden kurar. Okuma yapılmaz.
@AndroidEntryPoint
class BoardBootReceiver : BroadcastReceiver() {

    // Alarm senkronu (Hilt verir)
    @Inject
    lateinit var sync: BoardAlarmSync

    // Sistem haberi geldi
    override fun onReceive(context: Context, intent: Intent) {
        // Sadece açılış ve güncelleme haberleri
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        // İş bitene kadar alıcıyı açık tut
        val pending = goAsync()
        // Arka planda yeniden kur
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            // Dene
            try {
                // Saklanan alarmları kur
                sync.rescheduleStored()
            } finally {
                // Alıcıyı bırak
                pending.finish()
            }
        }
    }
}
