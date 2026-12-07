package com.rabis.yakamoz.data.mapper

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.FirebaseNetworkException
import com.rabis.yakamoz.data.remote.FirestoreContainerDataSource as Remote
import com.rabis.yakamoz.domain.model.ContainerError
import com.rabis.yakamoz.domain.model.ContainerItem
import com.rabis.yakamoz.domain.model.ItemType
import com.rabis.yakamoz.domain.model.ItemVisibility
import java.time.LocalDate
import java.time.format.DateTimeParseException

// Firestore'daki öge dokümanını ContainerItem modeline çevirir.
// Zorunlu bir alan eksik veya bozuksa null döner (o öge listede gösterilmez).
fun DocumentSnapshot.toContainerItem(): ContainerItem? {
    // Tür adını oku ve çevir, tanınmıyorsa çevirme
    val type = ItemType.entries.firstOrNull { it.name == getString(Remote.FIELD_TYPE) } ?: return null
    // Başlığı oku, yoksa çevirme
    val title = getString(Remote.FIELD_TITLE) ?: return null
    // Sahibi oku, yoksa çevirme
    val ownerId = getString(Remote.FIELD_OWNER_ID) ?: return null
    // Görünürlüğü oku, tanınmıyorsa en güvenli değer olan "özel" say
    val visibility = ItemVisibility.entries.firstOrNull { it.name == getString(Remote.FIELD_VISIBILITY) }
        // Tanınmadıysa
        ?: ItemVisibility.PRIVATE
    // Tüm alanlardan modeli oluştur
    return ContainerItem(
        // Doküman adı ögenin kimliğidir
        id = id,
        // Tür
        type = type,
        // Başlık
        title = title,
        // İçerik (yoksa boş)
        content = getString(Remote.FIELD_CONTENT).orEmpty(),
        // Tamamlandı mı (yoksa false)
        done = getBoolean(Remote.FIELD_DONE) ?: false,
        // Tamamlanma zamanı. Sunucu saati henüz gelmediyse telefonun tahmini kullanılır (sıralama bozulmasın).
        doneAtMillis = getTimestamp(Remote.FIELD_DONE_AT, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            // Milisaniyeye çevir
            ?.toDate()?.time,
        // Son tarih metnini güne çevir (yoksa veya bozuksa null)
        dueDate = getString(Remote.FIELD_DUE_DATE)?.toLocalDateOrNull(),
        // Sahibi
        ownerId = ownerId,
        // Görünürlük
        visibility = visibility,
        // Oluşturma zamanı. Sunucu saati henüz gelmediyse telefonun tahmini kullanılır.
        createdAtMillis = getTimestamp(Remote.FIELD_CREATED_AT, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            // Milisaniyeye çevir
            ?.toDate()?.time
    )
}

// "2026-12-07" biçimindeki metni güne çevirir, bozuksa null döner
private fun String.toLocalDateOrNull(): LocalDate? = try {
    // ISO biçiminde oku
    LocalDate.parse(this)
} catch (e: DateTimeParseException) {
    // Biçim bozuk
    null
}

// Firestore'dan gelen hatayı uygulamanın ContainerError türüne çevirir
fun Throwable.toContainerError(): ContainerError = when (this) {
    // İnternet yok
    is FirebaseNetworkException -> ContainerError.NETWORK
    // Firestore'a özel hatalar koda göre ayrılır
    is FirebaseFirestoreException -> when (code) {
        // Güvenlik kuralları reddetti
        FirebaseFirestoreException.Code.PERMISSION_DENIED -> ContainerError.PERMISSION_DENIED
        // Sunucuya ulaşılamadı (çevrimdışı)
        FirebaseFirestoreException.Code.UNAVAILABLE -> ContainerError.NETWORK
        // Sunucu zamanında cevap vermedi
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> ContainerError.NETWORK
        // Diğer Firestore hataları (eksik index dahil)
        else -> ContainerError.UNKNOWN
    }
    // Tanımadığımız başka bir hata
    else -> ContainerError.UNKNOWN
}
