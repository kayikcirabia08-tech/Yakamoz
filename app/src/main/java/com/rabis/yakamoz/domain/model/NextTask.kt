package com.rabis.yakamoz.domain.model

import java.time.LocalDate

// Kişisel Alanım kartında gösterilen sıradaki görev
data class NextTask(
    // Görevin başlığı
    val title: String,
    // Son tarihi (yoksa null)
    val dueDate: LocalDate?,
    // Son tarihe kaç gün kaldığı: 0 bugün, 1 yarın, eksi değer gecikme (ör. -2: 2 gün gecikti). Tarih yoksa null.
    val daysUntilDue: Long?
) {
    // Kaç gün geciktiği (gecikmediyse 0)
    val overdueDays: Long
        // Eksi değer gecikmedir
        get() = (-(daysUntilDue ?: 0L)).coerceAtLeast(0L)
}

// Kişisel Alanım kartının özeti: bugünkü ilerleme ve sıradaki görev
data class PersonalSpaceSummary(
    // Bugünkü ilerleme ("Bugün 2/5")
    val progress: TodayProgress,
    // Sıradaki görev (yapılacak görev yoksa null)
    val nextTask: NextTask?
)
