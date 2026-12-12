package com.rabis.yakamoz.domain.model

// Arkadaşlarla birlikte çalışılan ortak oda (Firestore'da type PRIVATE olan konteyner)
data class SharedRoom(
    // Odanın (konteynerin) kimliği
    val id: String,
    // Odanın adı (1-50 karakter)
    val name: String,
    // Odayı kuran kişi
    val ownerId: String,
    // Üyeler (ilki kurucu, sonra katılma sırası)
    val memberIds: List<String>,
    // Daveti henüz cevaplamamış kişiler
    val invitedIds: List<String>,
    // Koltuk sayısı (2-8)
    val capacity: Int,
    // Odanın duvar rengi
    val wall: RoomWall,
    // Kurucu odayı sildi mi (silinmiş oda üyelere gösterilmez, her üye kendi ögelerini silip çıkar)
    val deleted: Boolean,
    // Panodaki etkinlik ve hatırlatmaların son değiştiği an (hiç değişmediyse null). Telefon alarmları bu değişince yeniden okur.
    val alarmsChangedAtMillis: Long? = null
) {
    // Boş koltuk sayısı (davet edilenler de koltuk ayırır)
    val freeSeats: Int
        get() = (capacity - memberIds.size - invitedIds.size).coerceAtLeast(0)

    // Kullanıcı bu odanın kurucusu mu
    fun isOwner(uid: String): Boolean = ownerId == uid
}

// Ortak oda sınırları (firestore.rules içindeki oda kurallarıyla aynı tutulmalı)
object SharedRoomLimits {
    // En az koltuk
    const val MIN_SEATS = 2

    // En fazla koltuk
    const val MAX_SEATS = 8

    // Oda adının en fazla uzunluğu
    const val MAX_NAME_LENGTH = 50

    // Ateşböceği için iki odağın en az üst üste gelmesi gereken süre (dakika)
    const val FIREFLY_OVERLAP_MINUTES = 15

    // Uygulamanın kendi hesabında kullandığı pay: kuraldaki 15 dakikayı saat farkına rağmen kesin geçsin diye 16
    const val FIREFLY_OVERLAP_SAFE_MINUTES = 16
}

// Ortak oda işlemlerinin sonucu
enum class RoomActionResult {
    // Başarılı
    SUCCESS,

    // Oda dolu
    FULL,

    // Aynı kişiye kısa süre önce davet gönderildi (davet notları arasında en az bir saat olmalı)
    TOO_SOON,

    // Oda artık yok veya silinmiş
    GONE,

    // İnternet yok
    NETWORK,

    // Başka bir hata (kuralların reddetmesi dahil)
    FAILED
}

// Konteynerlar sekmesindeki ortak oda listesinin durumu
sealed interface RoomsState {

    // İlk liste henüz gelmedi
    data object Loading : RoomsState

    // Liste hazır
    data class Ready(
        // Kullanıcının üye olduğu odalar (silinmişler dahil, ekran onları gizler)
        val rooms: List<SharedRoom>,
        // Liste sunucudan mı geldi (önbellekten gelen liste eksik olabilir; temizlik sadece sunucu listesiyle yapılır)
        val fromServer: Boolean
    ) : RoomsState

    // Liste okunamadı
    data object Failed : RoomsState
}

// Bir odağın zaman aralığı (sunucu saati, milisaniye)
data class FocusSpan(
    // Başlangıç
    val startMillis: Long,
    // Bitiş
    val endMillis: Long
)
