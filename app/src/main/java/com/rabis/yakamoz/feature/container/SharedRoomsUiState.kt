package com.rabis.yakamoz.feature.container

import androidx.annotation.StringRes
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.room.SharedSeat
import com.rabis.yakamoz.domain.model.RoomActionResult
import com.rabis.yakamoz.domain.model.SharedRoom
import com.rabis.yakamoz.domain.model.UserProfile

// Konteynerlar sekmesindeki ortak odalar bölümünün durumu
data class SharedRoomsUiState(
    // Oda listesi henüz gelmedi
    val loading: Boolean = true,
    // Oda listesi okunamadı
    val failed: Boolean = false,
    // Üye olunan, silinmemiş odalar
    val rooms: List<SharedRoom> = emptyList(),
    // Bekleyen davetler
    val invites: List<SharedRoom> = emptyList(),
    // Üyelerin ve davet edenlerin profilleri (kimliğe göre)
    val profiles: Map<String, UserProfile> = emptyMap(),
    // Davet işlemi süren odalar
    val busyRoomIds: Set<String> = emptySet()
)

// Oda ekranlarının tek seferlik olayları
sealed interface RoomEvent {
    // Bir oda işlemi bitti
    data class Result(
        // Sonuç
        val result: RoomActionResult
    ) : RoomEvent
}

// Odanın koltuklarındaki üyeler: üye sırasıyla, profili gelmiş olanlar (gelmemiş üyenin koltuğu şimdilik boş görünür)
fun SharedRoom.seats(profiles: Map<String, UserProfile>, nowMillis: Long): List<SharedSeat> = memberIds.mapNotNull { uid ->
    // Üyenin profili
    val profile = profiles[uid] ?: return@mapNotNull null
    // Koltuk
    SharedSeat(
        // Kimlik
        uid = uid,
        // Element
        element = profile.element,
        // Avatar
        avatar = profile.avatar,
        // Masa eşyaları
        desk = profile.desk,
        // Şu an çalışıyor mu
        working = profile.focusPresence?.isWorkingAt(nowMillis) == true,
        // Ekran okuyucu için ad
        label = profile.nick
    )
}

// Odada şu an çalışan üye sayısı
fun SharedRoom.workingCount(profiles: Map<String, UserProfile>, nowMillis: Long): Int =
    // Profili gelmiş ve çalışan üyeler
    memberIds.count { uid -> profiles[uid]?.focusPresence?.isWorkingAt(nowMillis) == true }

// Oda işleminin sonucunun mesajı (başarılıysa null, mesaj gösterilmez)
@StringRes
fun RoomActionResult.messageRes(): Int? = when (this) {
    // Başarılı
    RoomActionResult.SUCCESS -> null
    // Dolu
    RoomActionResult.FULL -> R.string.room_error_full
    // Kısa süre önce davet edildi
    RoomActionResult.TOO_SOON -> R.string.room_error_too_soon
    // Oda yok
    RoomActionResult.GONE -> R.string.room_error_gone
    // İnternet
    RoomActionResult.NETWORK -> R.string.room_error_network
    // Diğer
    RoomActionResult.FAILED -> R.string.room_error_failed
}
