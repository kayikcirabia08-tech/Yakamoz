package com.rabis.yakamoz.domain.model

import java.time.LocalDate

// Konteynerdeki ögenin türü
enum class ItemType {
    // Tamamlanabilen görev
    TASK,

    // Yazılı not
    NOTE
}

// Ögeyi kimlerin görebileceği
enum class ItemVisibility {
    // Sadece sahibi görür
    PRIVATE,

    // Konteynerin tüm üyeleri görür
    GROUP
}

// Konteynerdeki bir görev veya not
data class ContainerItem(
    // Ögenin kimliği
    val id: String,
    // Görev mi not mu
    val type: ItemType,
    // Başlık (1-200 karakter)
    val title: String,
    // Ayrıntı metni (notun gövdesi, görevde boş olabilir)
    val content: String,
    // Görev tamamlandı mı (notlarda hep false)
    val done: Boolean,
    // Tamamlanma zamanı, milisaniye (tamamlanmadıysa veya sunucu saati henüz gelmediyse null)
    val doneAtMillis: Long?,
    // Son tarih, sadece gün (yoksa null)
    val dueDate: LocalDate?,
    // Sahibinin kimliği
    val ownerId: String,
    // Görünürlük
    val visibility: ItemVisibility,
    // Oluşturma zamanı, milisaniye (sunucu saati henüz gelmediyse null)
    val createdAtMillis: Long?
)

// Yeni öge eklerken veya düzenlerken girilen bilgiler
data class ItemDraft(
    // Görev mi not mu
    val type: ItemType,
    // Başlık
    val title: String,
    // Ayrıntı metni
    val content: String,
    // Son tarih (yoksa null)
    val dueDate: LocalDate?,
    // Görünürlük (sadece yeni ögede kullanılır; kişisel konteynerde hep bana özel)
    val visibility: ItemVisibility = ItemVisibility.PRIVATE
)

// Konteyner işlemlerinde oluşabilecek hata türleri
enum class ContainerError {
    // İnternet yok veya sunucuya ulaşılamadı
    NETWORK,

    // Güvenlik kuralları işlemi reddetti
    PERMISSION_DENIED,

    // Beklenmeyen başka bir hata
    UNKNOWN
}

// Konteyner yazma işlemlerinin sonucu
sealed interface ContainerResult {

    // İşlem başarılı
    data object Success : ContainerResult

    // İşlem başarısız, sebebi error alanında
    data class Failure(
        // Hatanın türü
        val error: ContainerError
    ) : ContainerResult
}
