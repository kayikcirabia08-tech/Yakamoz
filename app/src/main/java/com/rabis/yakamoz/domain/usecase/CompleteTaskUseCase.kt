package com.rabis.yakamoz.domain.usecase

import com.rabis.yakamoz.domain.model.ContainerResult
import com.rabis.yakamoz.domain.repository.ContainerRepository
import com.rabis.yakamoz.domain.repository.PointsRepository
import com.rabis.yakamoz.domain.repository.TaskRewardResult
import javax.inject.Inject

// Görevi tamamlar. Önce puanlı tamamlama denenir (görev ilk kez tamamlanıyorsa ve günlük 50 dolmadıysa 5 puan).
// Görev puan alamıyorsa veya internet yoksa görev her zamanki gibi puansız tamamlanır; böylece görev hiçbir durumda
// tamamlanmadan kalmaz. Puan hakkı yanmaz: internetsiz tamamlanan görev geri alınıp internetle tekrar tamamlanırsa puan alır.
class CompleteTaskUseCase @Inject constructor(
    // Puanlı tamamlama
    private val pointsRepository: PointsRepository,
    // Normal tamamlama
    private val containerRepository: ContainerRepository
) {

    // Sınıf bir fonksiyon gibi çağrılabilsin diye "invoke" kullanılır
    suspend operator fun invoke(uid: String, containerId: String, itemId: String): ContainerResult =
        // Puanlı tamamlamayı dene
        when (pointsRepository.completeTaskWithReward(uid, containerId, itemId)) {
            // Tamamlandı ve puan verildi
            TaskRewardResult.REWARDED -> ContainerResult.Success
            // Puan alamadı veya internet yok: normal tamamlama (internet yoksa sıraya alınır, sonra gönderilir)
            TaskRewardResult.NOT_ELIGIBLE, TaskRewardResult.FAILED -> containerRepository.setTaskDone(containerId, itemId, done = true)
        }
}
