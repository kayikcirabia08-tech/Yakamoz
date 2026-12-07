package com.rabis.yakamoz.domain.model

// Arşivde bir sonraki sayfanın nereden başlayacağı: önceki sayfanın son ögesi.
// Zaman saniye ve nanosaniye olarak tam hassasiyetle tutulur, böylece sayfa sınırında görev atlanmaz veya iki kez gelmez.
data class ArchiveCursor(
    // Tamamlanma zamanının saniye kısmı
    val doneAtSeconds: Long,
    // Tamamlanma zamanının nanosaniye kısmı
    val doneAtNanos: Int,
    // Ögenin kimliği
    val itemId: String
)

// Arşivin bir sayfası
data class ArchivePage(
    // Bu sayfadaki görevler (en yeni tamamlanan önce)
    val items: List<ContainerItem>,
    // Sonraki sayfanın başlangıcı (başka sayfa yoksa null)
    val next: ArchiveCursor?
)

// Arşiv sayfası okumanın sonucu
sealed interface ArchiveResult {

    // Sayfa okundu
    data class Success(
        // Okunan sayfa
        val page: ArchivePage
    ) : ArchiveResult

    // Okunamadı
    data class Failure(
        // Hatanın türü
        val error: ContainerError
    ) : ArchiveResult
}
