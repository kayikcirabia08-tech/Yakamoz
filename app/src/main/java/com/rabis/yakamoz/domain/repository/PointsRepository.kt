package com.rabis.yakamoz.domain.repository

import com.rabis.yakamoz.domain.model.SessionOutcome

// Puan kazandıran yazmalar: odak seansının açılıp kapatılması ve görev tamamlama puanı.
// Hepsi sunucuya ulaşmak zorundadır (transaction); internet yoksa puan verilmez, sıraya alınıp sonra da gönderilmez.
// Asıl doğrulamayı Firestore Security Rules yapar.
interface PointsRepository {

    // Seansı Firestore'da açar. Açılırsa seansın kimliğini, açılamazsa (internet yok, hata) null döner.
    // Önceden kapatılamamış bir seans varsa önce onu puansız kapatır.
    suspend fun openSession(uid: String, plannedMinutes: Int, taskId: String?): String?

    // Açık seansı kapatır ve puanı aynı işlemde toplam puana ekler.
    suspend fun closeSession(
        // Kullanıcı
        uid: String,
        // Seansın kimliği
        sessionId: String,
        // Nasıl bitti
        outcome: SessionOutcome,
        // Hak edilen puan (günlük tavandan önce)
        earnedPoints: Int,
        // Seansın açıldığı onaylandığından bu yana geçen süre (milisaniye)
        sinceOpenMillis: Long
    ): SessionCloseResult

    // Görevi tamamlar ve ilk kez tamamlanıyorsa (günlük tavan dolmadıysa) aynı işlemde 5 puan verir.
    // REWARDED dışındaki sonuçlarda görev tamamlanmamıştır, çağıran normal tamamlama yazmasını yapmalıdır.
    suspend fun completeTaskWithReward(uid: String, containerId: String, itemId: String): TaskRewardResult

    // Ortak pano görevini puanla tamamlamayı dener: başkasının eklediği, en az 30 dakika önce eklenmiş görevin ilk
    // tamamlanması 5 puan verir (günlük görev tavanının içinde). NOT_ELIGIBLE ise görev puansız tamamlanmalıdır.
    suspend fun completeBoardTodoWithReward(uid: String, roomId: String, todoId: String): TaskRewardResult
}

// Seans kapatmanın sonucu
sealed interface SessionCloseResult {
    // Kapandı. points: verilen puan, cappedByDay: günlük tavan yüzünden daha az verildi.
    data class Closed(val points: Int, val cappedByDay: Boolean) : SessionCloseResult

    // Seans zaten kapalıydı (ör. başka bir yerden kapatıldı), puan verilmedi
    data object AlreadyClosed : SessionCloseResult

    // İnternet yok veya hata: seans açık kaldı, puan verilmedi
    data object Failed : SessionCloseResult
}

// Görev puanı denemesinin sonucu
enum class TaskRewardResult {
    // Görev tamamlandı ve 5 puan verildi
    REWARDED,

    // Görev puan alamaz (daha önce almış, tavan dolu veya görev değil); hiçbir şey yazılmadı
    NOT_ELIGIBLE,

    // İnternet yok veya hata; hiçbir şey yazılmadı
    FAILED
}
