package com.rabis.yakamoz.core.social

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.rabis.yakamoz.domain.model.SocialLimits
import com.rabis.yakamoz.domain.repository.AuthRepository
import com.rabis.yakamoz.domain.repository.NudgeRepository
import com.rabis.yakamoz.domain.repository.SocialPreferencesRepository
import com.rabis.yakamoz.domain.model.InboxKind
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

// Uygulama kapalıyken gelen kutusundaki yeni dürtme ve arkadaşlık isteklerini bulan arka plan işi. WorkManager bunu yaklaşık 30 dakikada bir,
// internet varken çalıştırır (Android pil tasarrufu için biraz geciktirebilir).
// Her çalışmada en fazla bir sorgu yapılır; yeni dürtme yoksa sorgu 1 okuma sayılır.
class NudgeWorker(
    // Uygulama bağlamı
    context: Context,
    // İşin ayarları
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    // İşin kendisi
    override suspend fun doWork(): Result {
        // Hilt'ten gerekli sınıfları al (Worker'ı Hilt oluşturmadığı için giriş noktası kullanılır)
        val entryPoint = EntryPointAccessors.fromApplication(applicationContext, NudgeWorkerEntryPoint::class.java)
        // Oturumdaki kullanıcı; oturum yoksa yapılacak bir şey yok
        val uid = entryPoint.authRepository().currentUser.first()?.uid ?: return Result.success()
        // Telefondaki sosyal ayarlar
        val preferences = entryPoint.socialPreferences()
        // Dürtme bildirimleri açık mı
        val nudgesOn = preferences.nudgeNotificationsEnabled.first()
        // İstek bildirimleri açık mı
        val requestsOn = preferences.requestNotificationsEnabled.first()
        // İkisi de kapalıysa hiç okuma yapma
        if (!nudgesOn && !requestsOn) return Result.success()
        // Gelen kutusu
        val repository = entryPoint.nudgeRepository()
        // Görülmemiş notları tek sorguyla oku; okunamazsa bir sonraki çalışmayı bekle
        val nudges = repository.fetchUnseen(uid) ?: return Result.success()
        // Yeni not yoksa bitti
        if (nudges.isEmpty()) return Result.success()
        // Sessize alınan arkadaşlar
        val muted = preferences.mutedUids(uid).first()
        // Bildirimler
        val notifications = entryPoint.nudgeNotifications()
        // Gösterilecek olanlar: açık türler, sessizdeki kişilerin dürtmeleri hariç
        nudges.filter { nudge ->
            // Türüne göre
            when (nudge.kind) {
                // Dürtme ve teşekkür (dürtme anahtarına bağlı)
                InboxKind.NUDGE, InboxKind.THANKS -> nudgesOn && nudge.fromUid !in muted
                // Arkadaşlık isteği ve oda daveti (istek anahtarına bağlı)
                InboxKind.REQUEST, InboxKind.INVITE -> requestsOn
            }
        }.forEach { nudge -> notifications.show(nudge) }
        // Hepsini görüldü say
        repository.markSeen(uid, nudges.maxOf { it.sentAtMillis })
        // Başarılı
        return Result.success()
    }

    // Arka plan işini kurma
    companion object {
        // İşin benzersiz adı (aynı iş iki kez kurulmasın)
        private const val WORK_NAME = "nudge_check"

        // Periyodik kontrolü kurar. Zaten kuruluysa dokunmaz (KEEP), böylece her açılışta sayaç sıfırlanmaz.
        fun schedule(context: Context) {
            // Sadece internet varken çalışsın
            val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
            // 30 dakikada bir
            val request = PeriodicWorkRequestBuilder<NudgeWorker>(SocialLimits.NUDGE_CHECK_INTERVAL_MINUTES, TimeUnit.MINUTES)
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
interface NudgeWorkerEntryPoint {
    // Oturumdaki kullanıcı
    fun authRepository(): AuthRepository
    // Dürtmeler
    fun nudgeRepository(): NudgeRepository
    // Bildirimler
    fun nudgeNotifications(): NudgeNotifications
    // Telefondaki sosyal ayarlar
    fun socialPreferences(): SocialPreferencesRepository
}
