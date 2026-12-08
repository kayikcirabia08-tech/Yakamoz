package com.rabis.yakamoz.core.focus

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import com.rabis.yakamoz.domain.model.ClockReading
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

// Telefonun iki saatini ve açılış sayısını birlikte okur.
// Açılış sayısı (BOOT_COUNT) telefon her yeniden başladığında artar; böylece kayıtlı bir bitiş anının
// bu açılışa mı yoksa önceki bir açılışa mı ait olduğu anlaşılır.
@Singleton
class AndroidFocusClock @Inject constructor(
    // Sistem ayarını okumak için uygulama bağlamı
    @ApplicationContext private val context: Context
) {

    // Açılış sayısı bir açılış boyunca değişmez, bir kez okunur (okunamazsa -1)
    private val bootCount: Int by lazy {
        // Sistem ayarından oku
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, UNKNOWN_BOOT_COUNT)
    }

    // Şu anın okuması
    fun now(): ClockReading = ClockReading(
        // Duvar saati
        epochMillis = System.currentTimeMillis(),
        // Açılıştan beri geçen süre (derin uykuda da ilerler)
        elapsedMillis = SystemClock.elapsedRealtime(),
        // Açılış sayısı
        bootCount = bootCount
    )

    // Sınıfa ait sabit değerler
    private companion object {
        // Açılış sayısı okunamazsa kullanılan değer (bu durumda duvar saatine güvenilir)
        const val UNKNOWN_BOOT_COUNT = -1
    }
}
