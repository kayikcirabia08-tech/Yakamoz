package com.rabis.yakamoz.core.focus

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.rabis.yakamoz.domain.repository.FocusRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

// Sayacın bitiş alarmı çalınca uyanan alıcı. Uygulama tamamen kapalıyken bile çalışır.
// Tek işi süresi dolan dönemi tamamlamaktır; titreşimli "bitti" bildirimini repository gösterir.
@AndroidEntryPoint
class FocusAlarmReceiver : BroadcastReceiver() {

    // Sayacın sahibi (Hilt verir)
    @Inject
    lateinit var repository: FocusRepository

    // Alarm çaldığında
    override fun onReceive(context: Context, intent: Intent) {
        // İş bitene kadar Android alıcıyı kapatmasın (en fazla birkaç saniye)
        val pending = goAsync()
        // Kısa ömürlü kapsamda çalış
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            // Hata olsa da alıcı serbest bırakılsın
            try {
                // Süre dolduysa tamamla (dolmadıysa alarmı yeniden kurar)
                repository.completeIfDue()
            } finally {
                // Alıcıyı serbest bırak
                pending.finish()
            }
        }
    }
}
