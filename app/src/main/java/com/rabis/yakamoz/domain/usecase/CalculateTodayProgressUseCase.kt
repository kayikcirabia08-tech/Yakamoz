package com.rabis.yakamoz.domain.usecase

import com.rabis.yakamoz.domain.model.ContainerItem
import com.rabis.yakamoz.domain.model.ItemType
import com.rabis.yakamoz.domain.model.TodayProgress
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

// Bugünkü görev ilerlemesini hesaplar.
// Pay: bugün tamamlanan görevler. Payda: bugün tamamlananlar + son tarihi bugün veya daha önce olan yapılmamış görevler.
// Saf bir hesaplamadır: tarihi ve saat dilimini dışarıdan alır.
class CalculateTodayProgressUseCase @Inject constructor() {

    // Sınıf bir fonksiyon gibi çağrılabilsin diye "invoke" kullanılır
    operator fun invoke(
        // Kullanıcının görevleri
        items: List<ContainerItem>,
        // Bugünün tarihi
        today: LocalDate,
        // Telefonun saat dilimi (tamamlanma zamanını güne çevirmek için)
        zone: ZoneId
    ): TodayProgress {
        // Sadece görevler (notlar sayılmaz)
        val tasks = items.filter { it.type == ItemType.TASK }
        // Bugün tamamlananlar
        val doneToday = tasks.count { task ->
            // Tamamlanmış ve tamamlanma günü bugün
            task.done && task.doneAtMillis?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() } == today
        }
        // Bugün yapılması gereken ama henüz yapılmamışlar (gecikmişler dahil)
        val openForToday = tasks.count { task ->
            // Yapılmamış ve son tarihi bugün veya daha önce
            !task.done && task.dueDate?.let { !it.isAfter(today) } == true
        }
        // İlerlemeyi oluştur
        return TodayProgress(done = doneToday, total = doneToday + openForToday)
    }
}
