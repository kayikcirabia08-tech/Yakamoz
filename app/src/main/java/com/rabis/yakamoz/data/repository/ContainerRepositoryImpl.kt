package com.rabis.yakamoz.data.repository

import com.google.firebase.Timestamp
import com.rabis.yakamoz.data.local.SettingsDataStore
import com.rabis.yakamoz.data.mapper.toContainerError
import com.rabis.yakamoz.data.mapper.toContainerItem
import com.rabis.yakamoz.data.remote.ArchiveCursorValues
import com.rabis.yakamoz.data.remote.FirestoreContainerDataSource
import com.rabis.yakamoz.domain.model.ArchiveCursor
import com.rabis.yakamoz.domain.model.ArchivePage
import com.rabis.yakamoz.domain.model.ArchiveResult
import com.rabis.yakamoz.domain.model.ContainerIds
import com.rabis.yakamoz.domain.model.ContainerItem
import com.rabis.yakamoz.domain.model.ContainerResult
import com.rabis.yakamoz.domain.model.ItemDraft
import com.rabis.yakamoz.domain.model.ItemVisibility
import com.rabis.yakamoz.domain.repository.ContainerRepository
import com.rabis.yakamoz.domain.repository.ItemsState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import java.util.Date
import javax.inject.Inject

// ContainerRepository arayüzünün Firestore ve DataStore ile çalışan gerçek uygulaması
class ContainerRepositoryImpl @Inject constructor(
    // Firestore ile konuşan veri kaynağı
    private val dataSource: FirestoreContainerDataSource,
    // Kişisel konteynerin hazır olduğu bilgisini telefonda tutan yerel kayıt
    private val settingsDataStore: SettingsDataStore
) : ContainerRepository {

    // Kişisel konteyneri hazırla. Telefonda "hazır" kaydı varsa Firestore'a hiç gitme.
    override suspend fun ensurePersonalContainer(uid: String): ContainerResult = runWrite {
        // Bu kullanıcı için daha önce hazırlandı mı
        val alreadyReady = uid in settingsDataStore.personalContainerReadyUids.first()
        // Hazırlanmadıysa
        if (!alreadyReady) {
            // Firestore'da yoksa oluştur
            dataSource.createPersonalContainerIfMissing(ContainerIds.personal(uid), uid)
            // Bir daha sorulmasın diye kaydet
            settingsDataStore.markPersonalContainerReady(uid)
        }
    }

    // Konteynerin ögelerini birden fazla sorguyu birleştirerek dinle
    override fun observeItems(
        // Konteynerin kimliği
        containerId: String,
        // Oturumdaki kullanıcı
        uid: String,
        // Başkalarının gruba açık ögeleri de okunsun mu
        includeOthersShared: Boolean,
        // Bu zamandan önce tamamlananlar okunmaz
        doneSinceMillis: Long
    ): Flow<ItemsState> {
        // Tamamlanma sınırını Firestore'un anladığı tarihe çevir
        val doneSince = Date(doneSinceMillis)
        // Önce "benim ögelerim" sorguları
        val queries = dataSource.ownItemQueries(containerId, uid, doneSince) +
            // Gerekirse "başkalarının gruba açık ögeleri" sorguları
            if (includeOthersShared) dataSource.othersSharedItemQueries(containerId, uid, doneSince) else emptyList()
        // Her sorguyu dinle ve sonuçları birleştir (combine her sorgudan en az bir sonuç gelince yayar)
        return combine(queries.map(dataSource::listen)) { results ->
            // Hata veren ilk sorgu
            val failure = results.firstNotNullOfOrNull { it.exceptionOrNull() }
            // Hata varsa
            if (failure != null) {
                // Hata durumunu yay
                ItemsState.Failed(failure.toContainerError())
            } else {
                // Tüm sorguların dokümanlarını modele çevir ve tek listede topla
                val items = results.flatMap { result -> result.getOrThrow().documents.mapNotNull { it.toContainerItem() } }
                    // Sorgular örtüşmez ama yine de aynı öge iki kez görünmesin
                    .distinctBy { it.id }
                // Hazır durumunu yay
                ItemsState.Ready(items)
            }
        }
            // Dinleme başlarken önce "okunuyor" durumunu yay
            .onStart { emit(ItemsState.Loading) }
            // Aynı sonuç art arda gelirse tekrar yayma
            .distinctUntilChanged()
    }

    // Arşivin bir sayfasını oku
    override suspend fun loadArchivePage(
        // Konteynerin kimliği
        containerId: String,
        // Oturumdaki kullanıcı
        uid: String,
        // Bu zamandan önce tamamlananlar
        doneBeforeMillis: Long,
        // Önceki sayfanın son ögesi
        after: ArchiveCursor?,
        // Sayfa boyu
        pageSize: Int
    ): ArchiveResult = try {
        // Sayfayı oku
        val snapshot = dataSource.loadArchivePage(
            // Konteyner
            containerId = containerId,
            // Kullanıcı
            uid = uid,
            // Sınır zamanı
            doneBefore = Date(doneBeforeMillis),
            // Devam noktası Firestore'un anladığı biçime çevrilir
            after = after?.let { ArchiveCursorValues(Timestamp(it.doneAtSeconds, it.doneAtNanos), it.itemId) },
            // Sayfa boyu
            pageSize = pageSize.toLong()
        )
        // Son doküman (sonraki sayfanın devam noktası)
        val last = snapshot.documents.lastOrNull()
        // Son dokümanın tam hassasiyetli tamamlanma zamanı
        val lastDoneAt = last?.getTimestamp(FirestoreContainerDataSource.FIELD_DONE_AT)
        // Sayfa tam doluysa devamı olabilir, değilse son sayfadır
        val next = if (snapshot.size() >= pageSize && last != null && lastDoneAt != null) {
            // Devam noktası
            ArchiveCursor(doneAtSeconds = lastDoneAt.seconds, doneAtNanos = lastDoneAt.nanoseconds, itemId = last.id)
        } else {
            // Devamı yok
            null
        }
        // Sayfayı döndür
        ArchiveResult.Success(ArchivePage(items = snapshot.documents.mapNotNull { it.toContainerItem() }, next = next))
    } catch (e: CancellationException) {
        // İşlem iptal edildiyse iptali yukarı ilet
        throw e
    } catch (e: Exception) {
        // Firestore hatasını uygulamanın hata türüne çevir
        ArchiveResult.Failure(e.toContainerError())
    }

    // Kendi görevlerini sadece önbellekten dinle
    override fun observeOwnTasksFromCache(containerId: String, uid: String): Flow<List<ContainerItem>> =
        // Önbellek dinleyicisi
        dataSource.listenOwnItemsFromCache(containerId, uid)
            // Sonucu modele çevir, hata olursa boş liste
            .map { result -> result.getOrNull()?.documents?.mapNotNull { it.toContainerItem() }.orEmpty() }
            // Aynı liste art arda gelirse tekrar yayma
            .distinctUntilChanged()

    // Yeni öge ekle
    override suspend fun addItem(containerId: String, uid: String, draft: ItemDraft): ContainerResult = runWrite {
        // Alanları Firestore'un anladığı biçime çevirerek yaz
        dataSource.addItem(
            // Konteyner
            containerId = containerId,
            // Sahibi
            uid = uid,
            // Tür adı
            type = draft.type.name,
            // Başlık
            title = draft.title,
            // İçerik
            content = draft.content,
            // Son tarih "2026-12-07" biçiminde
            dueDate = draft.dueDate?.toString(),
            // Kişisel konteynerde her öge bana özeldir
            visibility = if (ContainerIds.isPersonal(containerId)) ItemVisibility.PRIVATE.name else draft.visibility.name
        )
    }

    // Ögeyi düzenle
    override suspend fun updateItem(containerId: String, itemId: String, draft: ItemDraft): ContainerResult = runWrite {
        // Değişen alanları yaz
        dataSource.updateItem(containerId, itemId, draft.title, draft.content, draft.dueDate?.toString())
    }

    // Görevin tamamlanma durumunu değiştir
    override suspend fun setTaskDone(containerId: String, itemId: String, done: Boolean): ContainerResult = runWrite {
        // Yeni durumu yaz
        dataSource.setTaskDone(containerId, itemId, done)
    }

    // Ögeyi sil
    override suspend fun deleteItem(containerId: String, itemId: String): ContainerResult = runWrite {
        // Dokümanı sil
        dataSource.deleteItem(containerId, itemId)
    }

    // Görünürlüğü yazar
    override suspend fun setVisibility(containerId: String, itemId: String, visibility: ItemVisibility): ContainerResult = runWrite {
        // Görünürlük adı
        dataSource.setVisibility(containerId, itemId, visibility.name)
    }

    // Bir yazma işlemini çalıştırır ve sonucunu ContainerResult'a çevirir
    private suspend fun runWrite(block: suspend () -> Unit): ContainerResult = try {
        // İşlemi çalıştır
        block()
        // Hata çıkmadıysa başarılı
        ContainerResult.Success
    } catch (e: CancellationException) {
        // İşlem iptal edildiyse iptali yukarı ilet
        throw e
    } catch (e: Exception) {
        // Firestore hatasını uygulamanın hata türüne çevir
        ContainerResult.Failure(e.toContainerError())
    }
}
