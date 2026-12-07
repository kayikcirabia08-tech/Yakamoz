package com.rabis.yakamoz.domain.usecase

import com.rabis.yakamoz.domain.model.ContainerItem
import com.rabis.yakamoz.domain.model.ItemType
import com.rabis.yakamoz.domain.model.TaskBoard
import java.time.LocalDate
import javax.inject.Inject

// Konteynerdeki ögeleri ekranın bölümlerine ayırır: gecikmiş, bugün, yaklaşan, tarihsiz, son 7 günde yapılanlar ve notlar.
// Saf bir hesaplamadır: tarihleri dışarıdan alır, Firestore'u veya telefonun saatini bilmez.
class BuildTaskBoardUseCase @Inject constructor() {

    // Sınıf bir fonksiyon gibi çağrılabilsin diye "invoke" kullanılır
    operator fun invoke(
        // Kullanıcının görebildiği tüm ögeler
        items: List<ContainerItem>,
        // Bugünün tarihi
        today: LocalDate,
        // Bu zamandan (milisaniye) önce tamamlananlar "Yaptıklarım"da gösterilmez
        doneSinceMillis: Long
    ): TaskBoard {
        // Görevleri ve notları ayır
        val (tasks, notes) = items.partition { it.type == ItemType.TASK }
        // Görevleri yapılmış ve yapılacak diye ayır
        val (doneTasks, openTasks) = tasks.partition { it.done }
        // Panoyu oluştur
        return TaskBoard(
            // Son tarihi bugünden önce olanlar, en eski tarih önce
            overdue = openTasks.filter { task -> task.dueDate?.isBefore(today) == true }
                // Tarihe göre sırala
                .sortedWith(byDueDateThenNewest),
            // Son tarihi bugün olanlar, en yeni eklenen önce
            today = openTasks.filter { task -> task.dueDate == today }.sortedWith(newestFirst),
            // Son tarihi ileride olanlar, en yakın tarih önce
            upcoming = openTasks.filter { task -> task.dueDate?.isAfter(today) == true }
                // Tarihe göre sırala
                .sortedWith(byDueDateThenNewest),
            // Son tarihi olmayanlar, en yeni eklenen önce
            undated = openTasks.filter { task -> task.dueDate == null }.sortedWith(newestFirst),
            // Son 7 günde tamamlananlar, en son tamamlanan önce.
            // Dinleyici uzun süre açık kalırsa süresi dolan görevler burada da elenir.
            doneRecently = doneTasks.filter { task -> (task.doneAtMillis ?: Long.MAX_VALUE) >= doneSinceMillis }
                // Tamamlanma zamanına göre, en yeni önce
                .sortedByDescending { task -> task.doneAtMillis ?: Long.MAX_VALUE },
            // Notlar, en yeni önce
            notes = notes.sortedWith(newestFirst),
            // Gecikme hesabı için bugünün tarihi
            referenceDate = today
        )
    }

    // Sıralama kuralları
    private companion object {
        // En yeni eklenen önce (sunucu saati henüz gelmemiş yeni ögeler en üstte)
        val newestFirst: Comparator<ContainerItem> =
            // Oluşturma zamanına göre, büyükten küçüğe
            compareByDescending { item -> item.createdAtMillis ?: Long.MAX_VALUE }

        // Önce son tarihe göre (en eski önce), aynı tarihte en yeni eklenen önce
        val byDueDateThenNewest: Comparator<ContainerItem> =
            // Son tarihe göre
            compareBy<ContainerItem> { item -> item.dueDate }
                // Eşitse en yeni önce
                .then(newestFirst)
    }
}
