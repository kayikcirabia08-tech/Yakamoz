package com.rabis.yakamoz.data.repository

import android.util.Log
import com.rabis.yakamoz.data.local.NudgeSeenStore
import com.rabis.yakamoz.data.mapper.toNudge
import com.rabis.yakamoz.data.remote.FirestoreSocialDataSource
import com.rabis.yakamoz.domain.model.Nudge
import com.rabis.yakamoz.domain.model.NudgeMessage
import com.rabis.yakamoz.domain.model.NudgeResult
import com.rabis.yakamoz.domain.model.PointLimits
import com.rabis.yakamoz.domain.model.SocialLimits
import com.rabis.yakamoz.domain.repository.NudgeRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import javax.inject.Singleton

// NudgeRepository'nin Firestore ve telefondaki "görüldü" kaydıyla çalışan gerçek uygulaması
@Singleton
class NudgeRepositoryImpl @Inject constructor(
    // Arkadaşlık ve dürtme işlemleri
    private val dataSource: FirestoreSocialDataSource,
    // Son görülen dürtmenin anı
    private val seenStore: NudgeSeenStore
) : NudgeRepository {

    // Dürtmeyi gönderir; günlük hak dolduysa DAILY_LIMIT, kural reddederse (bir saat dolmadı) TOO_SOON
    override suspend fun send(fromUid: String, fromNick: String, toUid: String, message: NudgeMessage): NudgeResult =
        // Günlük sayaçlı yazma
        sendCounted("Dürtme gönderilemedi") { day -> dataSource.sendNudge(fromUid, fromNick, toUid, message.name, day, SocialLimits.MAX_NUDGES_PER_DAY) }

    // Teşekkür notunu gönderir; günlük hak dolduysa DAILY_LIMIT, kural reddederse (zaten teşekkür edildi,
    // dürtme 24 saatten eski veya artık arkadaş değil) TOO_SOON
    override suspend fun sendThanks(fromUid: String, fromNick: String, toUid: String): NudgeResult =
        // Günlük sayaçlı yazma
        sendCounted("Teşekkür gönderilemedi") { day -> dataSource.sendThanks(fromUid, toUid, fromNick, day, SocialLimits.MAX_NUDGES_PER_DAY) }

    // Günlük dürtme sayacını artıran bir yazmayı dener. Gün telefon saatinden tahmin edilir; gece yarısına çok
    // yakınsa ve kural reddederse komşu günle bir kez daha denenir.
    // write: verilen günle yazar; gönderildiyse true, günlük hak dolduysa false döner.
    private suspend fun sendCounted(failureLog: String, write: suspend (day: Long) -> Boolean): NudgeResult = try {
        // Şu an
        val now = System.currentTimeMillis()
        // Telefon saatine göre bugün
        val today = PointLimits.dayIndex(now)
        // Gece yarısına yakınsa komşu gün de denenir
        val neighbor = PointLimits.dayIndex(now + MIDNIGHT_MARGIN_MILLIS).takeIf { it != today }
            // Ya da az önce gece yarısı olduysa dün
            ?: PointLimits.dayIndex(now - MIDNIGHT_MARGIN_MILLIS).takeIf { it != today }
        // Önce bugün, sonra (varsa) komşu gün
        var result: NudgeResult = NudgeResult.FAILED
        // Denenecek günler
        val days = listOfNotNull(today, neighbor)
        // Her gün için
        for ((index, day) in days.withIndex()) {
            // Dene
            result = try {
                // En fazla belirli bir süre bekle
                val sent = withTimeout(TIMEOUT_MILLIS) { write(day) }
                // Gönderildiyse SENT, hak dolduysa DAILY_LIMIT
                if (sent) NudgeResult.SENT else NudgeResult.DAILY_LIMIT
            } catch (error: Exception) {
                // Kural reddi değilse veya son günse yukarı gönder
                if (!FirestoreSocialDataSource.isPermissionDenied(error) || index == days.lastIndex) throw error
                // Komşu günle dene
                continue
            }
            // Sonuç belli
            break
        }
        // Sonuç
        result
    } catch (error: TimeoutCancellationException) {
        // Sunucuya ulaşılamadı
        NudgeResult.FAILED
    } catch (error: CancellationException) {
        // Ekran kapandı: iptali yay
        throw error
    } catch (error: Exception) {
        // Kural reddi zaman sınırı demektir, diğerleri hata
        if (FirestoreSocialDataSource.isPermissionDenied(error)) NudgeResult.TOO_SOON else {
            // Nedeni yaz
            Log.w(TAG, failureLog, error)
            // Başarısız
            NudgeResult.FAILED
        }
    }

    // Son görülen andan sonraki dürtmeleri canlı yayar
    override fun observeUnseen(uid: String): Flow<List<Nudge>> = flow {
        // Son görülen an (ilk kez ise şu an)
        val since = seenStore.lastSeen(uid)
        // O andan sonrakileri dinle
        emitAll(
            // Ham dürtmeler
            dataSource.observeNudgesSince(uid, since)
                // Modele çevir, eskiden yeniye sırala
                .map { documents -> documents.mapNotNull { it.toNudge() }.sortedBy { it.sentAtMillis } }
                // Okunamazsa (ör. çıkış yapıldı) sessizce dur
                .catch { error ->
                    // Nedeni yaz
                    Log.w(TAG, "Dürtmeler dinlenemedi", error)
                    // Boş akışla bitir
                    emitAll(emptyFlow())
                }
        )
    }

    // Son görülen andan sonraki dürtmeleri bir kez okur
    override suspend fun fetchUnseen(uid: String): List<Nudge>? = try {
        // Son görülen an
        val since = seenStore.lastSeen(uid)
        // Sunucudan oku, modele çevir, eskiden yeniye sırala
        withTimeout(TIMEOUT_MILLIS) { dataSource.fetchNudgesSince(uid, since) }.mapNotNull { it.toNudge() }.sortedBy { it.sentAtMillis }
    } catch (error: TimeoutCancellationException) {
        // Sunucuya ulaşılamadı
        null
    } catch (error: CancellationException) {
        // İş iptal edildi: iptali yay
        throw error
    } catch (error: Exception) {
        // Nedeni yaz
        Log.w(TAG, "Dürtmeler okunamadı", error)
        // Okunamadı
        null
    }

    // Görüldü anını ileri al
    override suspend fun markSeen(uid: String, upToMillis: Long) = seenStore.advance(uid, upToMillis)

    // Sınıfa ait sabit değerler
    private companion object {
        // Logcat etiketi
        const val TAG = "NudgeRepository"
        // Bir işlemin en fazla bekleme süresi (milisaniye)
        const val TIMEOUT_MILLIS = 15_000L
        // Gece yarısına bu kadar yakınsa komşu gün de denenir (milisaniye)
        const val MIDNIGHT_MARGIN_MILLIS = 10L * 60_000L
    }
}
