package com.rabis.yakamoz.domain.repository

import com.rabis.yakamoz.domain.model.ArchiveCursor
import com.rabis.yakamoz.domain.model.ArchiveResult
import com.rabis.yakamoz.domain.model.ContainerError
import com.rabis.yakamoz.domain.model.ContainerItem
import com.rabis.yakamoz.domain.model.ContainerResult
import com.rabis.yakamoz.domain.model.ItemDraft
import com.rabis.yakamoz.domain.model.ItemVisibility
import kotlinx.coroutines.flow.Flow

// Konteyner ögelerinin (görev ve not) okunma durumu
sealed interface ItemsState {

    // İlk liste henüz gelmedi
    data object Loading : ItemsState

    // Liste hazır
    data class Ready(
        // Kullanıcının görebildiği ögeler
        val items: List<ContainerItem>
    ) : ItemsState

    // Liste okunamadı
    data class Failed(
        // Hatanın türü
        val error: ContainerError
    ) : ItemsState
}

// Konteyner ve öge işlemlerinin arayüzü. Firestore'u bilmez.
interface ContainerRepository {

    // Kullanıcının kişisel konteyneri yoksa oluşturur. Bu telefonda daha önce hazırlandıysa hiç okuma yapmaz.
    suspend fun ensurePersonalContainer(uid: String): ContainerResult

    // Konteynerdeki ögeleri dinler: açık görevler, notlar ve verilen zamandan sonra tamamlanan görevler.
    // Sorgular "benim ögelerim" ve (includeOthersShared true ise) "başkalarının gruba açık ögeleri" diye ayrıdır,
    // böylece güvenlik kuralları hiçbir sorguyu reddetmez.
    fun observeItems(
        // Konteynerin kimliği
        containerId: String,
        // Oturumdaki kullanıcının kimliği
        uid: String,
        // Başka üyelerin gruba açık ögeleri de okunsun mu (tek üyeli konteynerde gereksiz)
        includeOthersShared: Boolean,
        // Bu zamandan (milisaniye) önce tamamlanan görevler okunmaz
        doneSinceMillis: Long
    ): Flow<ItemsState>

    // Arşivin bir sayfasını bir kez okur: verilen zamandan önce tamamlanan kendi görevleri, en yeni önce.
    // Dinleyici açmaz. Okuma maliyeti: dönen görev sayısı kadar (en fazla pageSize).
    suspend fun loadArchivePage(
        // Konteynerin kimliği
        containerId: String,
        // Oturumdaki kullanıcının kimliği
        uid: String,
        // Bu zamandan (milisaniye) önce tamamlananlar okunur
        doneBeforeMillis: Long,
        // Önceki sayfanın son ögesi (ilk sayfada null)
        after: ArchiveCursor?,
        // Sayfa boyu
        pageSize: Int
    ): ArchiveResult

    // Kullanıcının bu konteynerdeki görevlerini sadece telefondaki önbellekten dinler (okuma maliyeti yok).
    // Önbellek okunamazsa boş liste yayar.
    fun observeOwnTasksFromCache(containerId: String, uid: String): Flow<List<ContainerItem>>

    // Yeni öge ekler
    suspend fun addItem(containerId: String, uid: String, draft: ItemDraft): ContainerResult

    // Ögenin başlığını, içeriğini ve son tarihini değiştirir
    suspend fun updateItem(containerId: String, itemId: String, draft: ItemDraft): ContainerResult

    // Görevi tamamlandı veya yapılacak olarak işaretler
    suspend fun setTaskDone(containerId: String, itemId: String, done: Boolean): ContainerResult

    // Ögeyi siler
    suspend fun deleteItem(containerId: String, itemId: String): ContainerResult

    // Ögenin görünürlüğünü değiştirir (bana özel veya gruba açık)
    suspend fun setVisibility(containerId: String, itemId: String, visibility: ItemVisibility): ContainerResult
}
