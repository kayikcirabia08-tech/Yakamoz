package com.rabis.yakamoz.feature.container

import com.rabis.yakamoz.domain.model.ContainerItem
import java.time.YearMonth

// Arşivde bir ayın görevleri
data class ArchiveMonth(
    // Ay (ör. Kasım 2026)
    val month: YearMonth,
    // O ay tamamlanan görevler (en yeni önce)
    val items: List<ContainerItem>
)

// Arşiv ekranının durumu
data class ArchiveUiState(
    // Şimdiye kadar yüklenen görevler, ay ay gruplanmış (en yeni ay önce)
    val months: List<ArchiveMonth> = emptyList(),
    // Bir sayfa yükleniyor mu
    val isLoading: Boolean = false,
    // Son sayfa da yüklendi mi (daha fazla görev yok)
    val endReached: Boolean = false,
    // Son yükleme başarısız oldu mu
    val loadFailed: Boolean = false,
    // Silinmek üzere onay bekleyen görev (pencere kapalıysa null)
    val pendingDelete: ContainerItem? = null
) {
    // Arşiv tamamen boş mu (her şey yüklendi ve hiç görev yok)
    val isEmpty: Boolean
        // Yükleme bitti ve liste boş
        get() = endReached && months.isEmpty()
}
