package com.rabis.yakamoz.core.board

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.rabis.yakamoz.domain.repository.AuthRepository
import com.rabis.yakamoz.domain.repository.SharedRoomRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

// Uygulama kapalıyken ortak odaların panolarındaki yeni etkinlik ve hatırlatmaları bulup yerel alarm kuran arka plan işi.
// Yaklaşık 6 saatte bir, internet varken çalışır. Okuma: oda sayısı kadar; sadece alarmı değişen odaların etkinlikleri okunur.
class BoardSyncWorker(
    // Uygulama bağlamı
    context: Context,
    // İşin ayarları
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    // İşin kendisi
    override suspend fun doWork(): Result {
        // Hilt'ten gerekli sınıfları al
        val entryPoint = EntryPointAccessors.fromApplication(applicationContext, BoardSyncEntryPoint::class.java)
        // Oturumdaki kullanıcı yoksa iş yok
        val uid = entryPoint.authRepository().currentUser.first()?.uid ?: return Result.success()
        // Odalar (okunamazsa bir sonraki çalışmayı bekle)
        val rooms = entryPoint.sharedRoomRepository().roomsFromServer(uid) ?: return Result.success()
        // Senkronla
        entryPoint.boardAlarmSync().syncRooms(uid, rooms)
        // Başarılı
        return Result.success()
    }

    // Arka plan işini kurma
    companion object {
        // İşin benzersiz adı
        private const val WORK_NAME = "board_alarm_sync"
        // Kaç saatte bir
        private const val INTERVAL_HOURS = 6L

        // Periyodik senkronu kurar. Zaten kuruluysa dokunmaz.
        fun schedule(context: Context) {
            // Sadece internet varken
            val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
            // 6 saatte bir
            val request = PeriodicWorkRequestBuilder<BoardSyncWorker>(INTERVAL_HOURS, TimeUnit.HOURS)
                // Koşullar
                .setConstraints(constraints)
                // Hazırla
                .build()
            // Kur
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}

// Worker'ın Hilt'ten sınıf alabilmesi için giriş noktası
@EntryPoint
@InstallIn(SingletonComponent::class)
interface BoardSyncEntryPoint {
    // Oturumdaki kullanıcı
    fun authRepository(): AuthRepository
    // Odalar
    fun sharedRoomRepository(): SharedRoomRepository
    // Alarm senkronu
    fun boardAlarmSync(): BoardAlarmSync
}
