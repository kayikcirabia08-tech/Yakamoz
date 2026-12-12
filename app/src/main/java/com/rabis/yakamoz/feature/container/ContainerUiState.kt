package com.rabis.yakamoz.feature.container

import com.rabis.yakamoz.domain.model.ContainerError
import com.rabis.yakamoz.domain.model.ContainerItem
import com.rabis.yakamoz.domain.model.ItemType
import com.rabis.yakamoz.domain.model.ItemVisibility
import com.rabis.yakamoz.domain.model.TaskBoard
import java.time.LocalDate

// Konteyner ekranının listesinin durumu
sealed interface ContainerContent {

    // Görevler okunuyor
    data object Loading : ContainerContent

    // Görevler okunamadı
    data class Failed(
        // Hatanın türü
        val error: ContainerError
    ) : ContainerContent

    // Görevler hazır, bölümlere ayrılmış halde
    data class Ready(
        // Bölümlere ayrılmış liste
        val board: TaskBoard
    ) : ContainerContent
}

// Görev veya not panelinde gösterilecek hata
enum class EditorError {
    // Başlık çok uzun
    TITLE_TOO_LONG,

    // Not metni çok uzun
    CONTENT_TOO_LONG
}

// Açık olan görev veya not panelinin durumu
data class EditorState(
    // Panelin her açılışında değişen numara. Paneldeki yazı alanları bu numara değişince başlangıç değerlerine döner.
    val session: Long,
    // Düzenlenen ögenin kimliği (yeni öge ekleniyorsa null)
    val itemId: String?,
    // Görev mi not mu
    val type: ItemType,
    // Başlık alanının başlangıç değeri
    val initialTitle: String = "",
    // Not alanının başlangıç değeri
    val initialContent: String = "",
    // Seçili son tarih (yoksa null)
    val initialDueDate: LocalDate? = null,
    // Yeni ögenin görünürlüğü (sadece ortak odada yeni ögede; kişiselde ve düzenlemede null)
    val visibility: ItemVisibility? = null,
    // Gösterilecek hata (yoksa null)
    val error: EditorError? = null
) {
    // Yeni öge mi ekleniyor
    val isNew: Boolean
        // Kimlik yoksa yeni
        get() = itemId == null
}

// Konteyner ekranının tüm durumu
data class ContainerUiState(
    // Kişisel konteyner mi (ekranda strings.xml'deki "Kişisel Alanım" adı gösterilir)
    val isPersonal: Boolean,
    // Liste durumu
    val content: ContainerContent = ContainerContent.Loading,
    // Açık panel (kapalıysa null)
    val editor: EditorState? = null,
    // Silinmek üzere onay bekleyen öge (onay penceresi kapalıysa null)
    val pendingDelete: ContainerItem? = null,
    // Oturumdaki kullanıcının kimliği (ortak odada başkalarının ögeleri sadece okunur)
    val myUid: String? = null
)

// Ekranda bir kez gösterilecek olaylar (alt bilgi mesajları)
sealed interface ContainerEvent {

    // Görev tamamlandı: "Geri al" seçeneği gösterilir
    data class TaskCompleted(
        // Tamamlanan görevin kimliği
        val itemId: String
    ) : ContainerEvent

    // Bir değişiklik kaydedilemedi
    data class WriteFailed(
        // Hatanın türü
        val error: ContainerError
    ) : ContainerEvent
}
