package com.rabis.yakamoz.domain.usecase

import com.rabis.yakamoz.domain.model.ContainerItem
import com.rabis.yakamoz.domain.model.ItemType
import com.rabis.yakamoz.domain.model.NextTask
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject

// Yapılacak görevler arasından sıradakini seçer.
// Sıra: en eski gecikmiş görev, sonra bugün son tarihli olan, sonra en yakın tarihli, en son tarihsiz görevler.
// Son tarihi aynı olanlarda önce eklenen öne geçer. Gecikmiş görevler tarih sırasında zaten en öndedir.
class FindNextTaskUseCase @Inject constructor() {

    // Sınıf bir fonksiyon gibi çağrılabilsin diye "invoke" kullanılır
    operator fun invoke(
        // Kullanıcının ögeleri
        items: List<ContainerItem>,
        // Bugünün tarihi
        today: LocalDate
    ): NextTask? {
        // Yapılmamış görevler arasından seç
        val next = items
            // Sadece yapılmamış görevler
            .filter { it.type == ItemType.TASK && !it.done }
            // Tarihsizler sona, tarihliler tarih sırasıyla, eşitlikte önce eklenen
            .minWithOrNull(
                // Önce: tarihi var mı (tarihliler önce)
                compareBy<ContainerItem> { it.dueDate == null }
                    // Sonra: son tarih (erken olan önce)
                    .thenBy { it.dueDate }
                    // Sonra: eklenme zamanı (önce eklenen önce)
                    .thenBy { it.createdAtMillis ?: Long.MAX_VALUE }
            )
            // Görev yoksa null
            ?: return null
        // Son tarihe kalan gün (eksiyse gecikmiş, tarih yoksa null)
        val daysUntilDue = next.dueDate?.let { ChronoUnit.DAYS.between(today, it) }
        // Sıradaki görevi oluştur
        return NextTask(title = next.title, dueDate = next.dueDate, daysUntilDue = daysUntilDue)
    }
}
