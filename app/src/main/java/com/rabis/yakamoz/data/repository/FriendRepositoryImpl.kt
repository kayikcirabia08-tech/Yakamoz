package com.rabis.yakamoz.data.repository

import android.util.Log
import com.google.firebase.firestore.DocumentSnapshot
import com.rabis.yakamoz.data.remote.FirestoreProfileDataSource
import com.rabis.yakamoz.data.local.SocialPreferencesStore
import com.rabis.yakamoz.data.mapper.readStreak
import com.rabis.yakamoz.data.mapper.readTitleCounters
import com.rabis.yakamoz.data.mapper.readTitles
import com.rabis.yakamoz.domain.usecase.TitleRules
import com.rabis.yakamoz.data.mapper.toFriendship
import com.rabis.yakamoz.data.mapper.toUserProfile
import com.rabis.yakamoz.data.remote.FirestoreSocialDataSource
import com.rabis.yakamoz.domain.model.AddFriendResult
import com.rabis.yakamoz.domain.model.FriendCodes
import com.rabis.yakamoz.domain.model.Friendship
import com.rabis.yakamoz.domain.model.UserProfile
import com.rabis.yakamoz.domain.repository.FriendRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import javax.inject.Singleton

// FriendRepository'nin Firestore ile çalışan gerçek uygulaması
@Singleton
class FriendRepositoryImpl @Inject constructor(
    // Arkadaşlık ve dürtme işlemleri
    private val dataSource: FirestoreSocialDataSource,
    // Örümcek sayacına eklenmiş arkadaşların telefondaki listesi
    private val preferences: SocialPreferencesStore
) : FriendRepository {

    // Kayıtları modele çevirerek yayar (bozuk kayıtlar atlanır)
    override fun observeFriendships(uid: String): Flow<List<Friendship>> =
        // Ham kayıtlar
        dataSource.observeFriendships(uid).map { documents -> documents.mapNotNull { it.toFriendship(uid) } }

    // Bekleyen istekleri modele çevirerek yayar
    override fun observePendingRequests(uid: String): Flow<List<Friendship>> =
        // Ham kayıtlar
        dataSource.observePendingFriendships(uid).map { documents -> documents.mapNotNull { it.toFriendship(uid) } }

    // Profilleri modele çevirerek yayar
    override fun observeProfiles(uids: List<String>): Flow<Map<String, UserProfile>> =
        // Ham profiller
        dataSource.observeProfiles(uids).map { documents ->
            // Okunabilen profiller, kimliğe göre
            documents.mapNotNull { it.toUserProfile() }.associateBy { it.uid }
        }

    // Kodu temizleyip isteği gönderir
    override suspend fun addByCode(uid: String, myNick: String, rawCode: String): AddFriendResult {
        // Tire ve boşlukları sil, harfleri büyüt
        val code = FriendCodes.normalize(rawCode)
        // Boş kod hiçbir kullanıcıya ait değildir
        if (code.isEmpty()) return AddFriendResult.NOT_FOUND
        // Dene, hata olursa başarısız say
        return try {
            // En fazla belirli bir süre bekle
            withTimeout(TIMEOUT_MILLIS) { dataSource.addByCode(uid, myNick, code) }
        } catch (error: TimeoutCancellationException) {
            // Sunucuya ulaşılamadı
            AddFriendResult.FAILED
        } catch (error: CancellationException) {
            // Ekran kapandı: iptali yay
            throw error
        } catch (error: Exception) {
            // Kural reddi: bu kişiye son bir saatte zaten istek gönderilmiş (istek geri alınıp yeniden gönderildi)
            if (FirestoreSocialDataSource.isPermissionDenied(error)) return AddFriendResult.TOO_SOON
            // Nedeni yaz
            Log.w(TAG, "Arkadaş isteği gönderilemedi", error)
            // Başarısız
            AddFriendResult.FAILED
        }
    }

    // Sayılmamış arkadaşları sırayla Örümcek sayacına ekler; biri olmazsa (ör. internet yok) sonrakileri bir dahaki sefere bırakır
    override suspend fun syncFriendCount(uid: String, friendUids: List<String>) {
        // Bu telefonda sayılmış olanlar
        val logged = preferences.loggedFriends(uid)
        // Sayılmamış her arkadaş için
        for (otherUid in friendUids.filterNot { it in logged }) {
            // Dene
            val ok = try {
                // Süre sınırıyla
                withTimeout(TIMEOUT_MILLIS) { dataSource.logFriend(uid, otherUid, ::spiderTitles) }
            } catch (error: CancellationException) {
                // Ekran kapandı veya zaman aşımı: dur
                if (error is TimeoutCancellationException) false else throw error
            } catch (error: Exception) {
                // Nedeni yaz
                Log.w(TAG, "Arkadaş sayacı güncellenemedi", error)
                // Başarısız
                false
            }
            // Olmadıysa dur
            if (!ok) return
            // Sayıldı olarak işaretle
            preferences.markFriendLogged(uid, otherUid)
        }
    }

    // Arkadaş sayısı artınca yazılacak unvan listesi (yeni unvan yoksa null). Telefon saatine bağlı unvanlar eklenmez.
    private fun spiderTitles(profile: DocumentSnapshot, newCount: Int): List<String>? {
        // Kazanılmış unvanlar
        val earned = profile.readTitles().earned
        // Yeni sayıyla sayaçlar
        val counters = profile.readTitleCounters().copy(friendCount = newCount)
        // Şartı tutan yeni unvanlar
        val added = TitleRules.counterTitles(counters, profile.readStreak().days, null, 0L) +
            // Başlangıç unvanları (Yol Arkadaşı)
            TitleRules.starterTitles(counters, profile.readStreak(), ((profile.get(FirestoreProfileDataSource.FIELD_TOTAL_POINTS) as? Number)?.toLong() ?: 0L)) -
            // Saate bağlı olanlar ve zaten kazanılanlar hariç
            TitleRules.CLOCK_SENSITIVE - earned.toSet()
        // Yeni yoksa yazma
        return if (added.isEmpty()) null else TitleRules.merge(earned, added).map { it.name }
    }

    // Gelen isteği kabul eder
    override suspend fun accept(uid: String, otherUid: String): Boolean = safely { dataSource.accept(uid, otherUid) }

    // Kaydı siler
    override suspend fun remove(uid: String, otherUid: String): Boolean = safely { dataSource.delete(uid, otherUid) }

    // Arkadaş mı (okunamazsa false)
    override suspend fun isFriend(uid: String, otherUid: String): Boolean = try {
        // Süre sınırıyla oku
        withTimeout(TIMEOUT_MILLIS) { dataSource.isAccepted(uid, otherUid) }
    } catch (error: TimeoutCancellationException) {
        // Zaman aşımı
        false
    } catch (error: CancellationException) {
        // Ekran kapandı: iptali yay
        throw error
    } catch (error: Exception) {
        // Okunamadı
        false
    }

    // Bir yazmayı süre sınırıyla dener; başarılıysa true
    private suspend fun safely(block: suspend () -> Unit): Boolean = try {
        // En fazla belirli bir süre bekle (internet yoksa yazma sıraya alınır, sonra yine gönderilir)
        withTimeout(TIMEOUT_MILLIS) { block() }
        // Başarılı
        true
    } catch (error: TimeoutCancellationException) {
        // Zaman aşımı: yazma telefonda sırada, internet gelince gönderilir; şimdilik başarısız göster
        false
    } catch (error: CancellationException) {
        // Ekran kapandı: iptali yay
        throw error
    } catch (error: Exception) {
        // Nedeni yaz
        Log.w(TAG, "Arkadaşlık kaydı yazılamadı", error)
        // Başarısız
        false
    }

    // Sınıfa ait sabit değerler
    private companion object {
        // Logcat etiketi
        const val TAG = "FriendRepository"
        // Bir işlemin en fazla bekleme süresi (milisaniye)
        const val TIMEOUT_MILLIS = 15_000L
    }
}
