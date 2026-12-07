package com.rabis.yakamoz.feature.container

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.rabis.yakamoz.core.navigation.ArchiveRoute
import com.rabis.yakamoz.domain.model.ArchiveCursor
import com.rabis.yakamoz.domain.model.ArchiveResult
import com.rabis.yakamoz.domain.model.ContainerItem
import com.rabis.yakamoz.domain.model.ContainerResult
import com.rabis.yakamoz.domain.repository.AuthRepository
import com.rabis.yakamoz.domain.repository.ContainerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import javax.inject.Inject

// Arşiv ekranının ViewModel'i: 7 günden eski tamamlanan görevleri sayfa sayfa yükler ve ay ay gruplar.
// Dinleyici açmaz, her sayfa bir kez okunur. Okuma maliyeti: sayfa başına en fazla PAGE_SIZE.
// Yüklenen sayfalar ViewModel'de durur, ekran döndürülünce tekrar okunmaz.
@HiltViewModel
class ArchiveViewModel @Inject constructor(
    // Rotadaki bilgileri (konteyner kimliği) okumak için
    savedStateHandle: SavedStateHandle,
    // Oturumdaki kullanıcının kimliği için
    private val authRepository: AuthRepository,
    // Arşiv okuma ve görev yazma işlemleri
    private val containerRepository: ContainerRepository
) : ViewModel() {

    // Konteynerin kimliği (rotadan okunur)
    private val containerId: String = savedStateHandle.toRoute<ArchiveRoute>().containerId

    // Arşivin sınırı: ekran açıldığı andan 7 gün önce. "Yaptıklarım" bölümü bu tarihten sonrasını gösterir.
    private val doneBeforeMillis: Long = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(ARCHIVE_AFTER_DAYS)

    // Şimdiye kadar yüklenen görevler (yükleme sırasıyla, en yeni önce)
    private val loadedItems = mutableListOf<ContainerItem>()

    // Sonraki sayfanın başlangıcı (ilk sayfadan önce null)
    private var nextCursor: ArchiveCursor? = null

    // Ekranın durumu (değiştirilebilir, sadece bu sınıf içinde)
    private val _uiState = MutableStateFlow(ArchiveUiState())

    // Ekranın dinlediği durum
    val uiState: StateFlow<ArchiveUiState> = _uiState.asStateFlow()

    // ViewModel oluşunca ilk sayfayı yükle
    init {
        // İlk sayfa
        loadNextPage()
    }

    // Sonraki sayfayı yükler. Liste sonuna yaklaşınca ve "Tekrar dene"de çağrılır.
    fun loadNextPage() {
        // O anki durum
        val state = _uiState.value
        // Zaten yükleniyorsa veya sayfa kalmadıysa bir şey yapma
        if (state.isLoading || state.endReached) return
        // Yükleniyor olarak işaretle
        _uiState.update { it.copy(isLoading = true, loadFailed = false) }
        // Arka planda oku
        viewModelScope.launch {
            // Oturumdaki kullanıcı
            val uid = authRepository.currentUser.filterNotNull().first().uid
            // Sayfayı oku
            when (val result = containerRepository.loadArchivePage(containerId, uid, doneBeforeMillis, nextCursor, PAGE_SIZE)) {
                // Okundu
                is ArchiveResult.Success -> {
                    // Yeni görevleri listeye ekle
                    loadedItems += result.page.items
                    // Devam noktasını sakla
                    nextCursor = result.page.next
                    // Durumu güncelle
                    _uiState.update {
                        // Gruplanmış liste ve sayfa durumu
                        it.copy(months = groupByMonth(loadedItems), isLoading = false, endReached = result.page.next == null)
                    }
                }
                // Okunamadı
                is ArchiveResult.Failure -> _uiState.update { it.copy(isLoading = false, loadFailed = true) }
            }
        }
    }

    // Onay kutusunun işareti kaldırılınca görev yapılacaklara döner ve arşivden çıkar
    fun onMarkNotDone(item: ContainerItem) {
        // Listeden hemen çıkar
        removeLocally(item.id)
        // Sunucuya yaz (Firestore önce telefondaki önbelleğe yazar, görev konteyner ekranında hemen görünür)
        viewModelScope.launch { containerRepository.setTaskDone(containerId, item.id, done = false) }
    }

    // Menüden "Sil" seçilince onay penceresini aç
    fun onDeleteRequest(item: ContainerItem) {
        // Onay bekleyen görev
        _uiState.update { it.copy(pendingDelete = item) }
    }

    // Onay penceresinde "Vazgeç"e basılınca
    fun onDeleteDismiss() {
        // Pencereyi kapat
        _uiState.update { it.copy(pendingDelete = null) }
    }

    // Onay penceresinde "Sil"e basılınca
    fun onDeleteConfirmed() {
        // Silinecek görev
        val item = _uiState.value.pendingDelete ?: return
        // Pencereyi kapat
        _uiState.update { it.copy(pendingDelete = null) }
        // Listeden hemen çıkar
        removeLocally(item.id)
        // Sunucudan sil
        viewModelScope.launch {
            // Silme sonucu
            val result = containerRepository.deleteItem(containerId, item.id)
            // Başarısızsa görevi listeye geri koy
            if (result is ContainerResult.Failure) {
                // Yükleme sırasına göre doğru yere ekle
                loadedItems += item
                // Tamamlanma zamanına göre yeniden sırala (en yeni önce)
                loadedItems.sortByDescending { it.doneAtMillis ?: 0L }
                // Durumu güncelle
                _uiState.update { it.copy(months = groupByMonth(loadedItems)) }
            }
        }
    }

    // Görevi yüklenenler listesinden çıkarır ve ekranı günceller
    private fun removeLocally(itemId: String) {
        // Listeden çıkar
        loadedItems.removeAll { it.id == itemId }
        // Durumu güncelle
        _uiState.update { it.copy(months = groupByMonth(loadedItems)) }
    }

    // Görevleri tamamlandıkları aya göre gruplar (sıra korunur: en yeni ay ve en yeni görev önce)
    private fun groupByMonth(items: List<ContainerItem>): List<ArchiveMonth> =
        // Telefonun saat dilimine göre ay
        items.groupBy { item -> YearMonth.from(Instant.ofEpochMilli(item.doneAtMillis ?: 0L).atZone(ZoneId.systemDefault())) }
            // Her grup bir ay
            .map { (month, monthItems) -> ArchiveMonth(month = month, items = monthItems) }

    // Sınıfa ait sabit değerler
    private companion object {
        // Bir sayfadaki en fazla görev sayısı (okuma maliyeti sayfa başına en fazla bu kadar)
        const val PAGE_SIZE = 20

        // Kaç günden eski tamamlananlar arşive düşer ("Yaptıklarım" ile aynı sınır)
        const val ARCHIVE_AFTER_DAYS = 7L
    }
}
