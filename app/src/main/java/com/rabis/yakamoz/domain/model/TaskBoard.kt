package com.rabis.yakamoz.domain.model

import java.time.LocalDate

// Konteyner ekranında gösterilen, bölümlere ayrılmış görev ve not listesi
data class TaskBoard(
    // Son tarihi geçmiş, henüz yapılmamış görevler (en eski tarih önce)
    val overdue: List<ContainerItem>,
    // Son tarihi bugün olan görevler
    val today: List<ContainerItem>,
    // Son tarihi ileride olan görevler (en yakın tarih önce)
    val upcoming: List<ContainerItem>,
    // Son tarihi olmayan görevler (en yeni önce)
    val undated: List<ContainerItem>,
    // Son 7 günde tamamlanan görevler (en son tamamlanan önce)
    val doneRecently: List<ContainerItem>,
    // Notlar (en yeni önce)
    val notes: List<ContainerItem>,
    // Panonun hesaplandığı gün (gecikme gün sayısı buna göre hesaplanır)
    val referenceDate: LocalDate
) {
    // Yapılacak hiç görev yok mu
    val hasNoOpenTasks: Boolean
        // Dört grup da boşsa
        get() = overdue.isEmpty() && today.isEmpty() && upcoming.isEmpty() && undated.isEmpty()

    // Konteynerde hiçbir şey yok mu (ne görev ne not)
    val isCompletelyEmpty: Boolean
        // Yapılacak, yapılan ve not yoksa
        get() = hasNoOpenTasks && doneRecently.isEmpty() && notes.isEmpty()
}
