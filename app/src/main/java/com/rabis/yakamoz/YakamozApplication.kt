package com.rabis.yakamoz

import android.app.Application
import com.rabis.yakamoz.core.board.BoardSyncWorker
import com.rabis.yakamoz.core.social.NudgeWorker
import dagger.hilt.android.HiltAndroidApp

// Uygulama açıldığında ilk oluşturulan sınıf.
// @HiltAndroidApp işareti, Hilt'in tüm bağımlılık sistemini burada başlatmasını sağlar.
@HiltAndroidApp
// Android'in Application sınıfından türeyen uygulama sınıfımız
class YakamozApplication : Application() {

    // Uygulama açılırken bir kez çalışır
    override fun onCreate() {
        // Android'in kendi hazırlığı
        super.onCreate()
        // Dürtmeler için periyodik arka plan kontrolünü kur (zaten kuruluysa dokunmaz)
        NudgeWorker.schedule(this)
        // Ortak panoların alarm senkronunu kur (yaklaşık 6 saatte bir)
        BoardSyncWorker.schedule(this)
    }
}
