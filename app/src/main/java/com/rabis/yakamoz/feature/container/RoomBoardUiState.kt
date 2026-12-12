package com.rabis.yakamoz.feature.container

import com.rabis.yakamoz.R
import com.rabis.yakamoz.domain.model.BoardEvent
import com.rabis.yakamoz.domain.model.BoardReminder
import com.rabis.yakamoz.domain.model.BoardResult
import com.rabis.yakamoz.domain.model.BoardState
import com.rabis.yakamoz.domain.model.BoardTodo
import com.rabis.yakamoz.domain.model.SharedRoom
import com.rabis.yakamoz.domain.model.UserProfile
import java.time.LocalDate
import java.time.LocalTime

// Panonun üç bölümü
enum class BoardTab {
    // Ortak yapılacaklar
    TODOS,

    // Etkinlikler
    EVENTS,

    // Hatırlatmalar
    REMINDERS
}

// Açık düzenleme paneli
sealed interface BoardEditor {
    // Görev ekleme veya düzenleme (todo null ise yeni)
    data class Todo(val todo: BoardTodo?) : BoardEditor

    // Etkinlik ekleme veya düzenleme (event null ise yeni)
    data class Event(val event: BoardEvent?) : BoardEditor

    // Hatırlatma ekleme veya düzenleme (reminder null ise yeni)
    data class Reminder(val reminder: BoardReminder?) : BoardEditor
}

// Silme onayı bekleyen pano ögesi
sealed interface BoardDeletion {
    // Görev
    data class Todo(val todo: BoardTodo) : BoardDeletion

    // Etkinlik
    data class Event(val event: BoardEvent) : BoardDeletion

    // Hatırlatma
    data class Reminder(val reminder: BoardReminder) : BoardDeletion
}

// Etkinlik panelinden gelen taslak
data class EventDraft(
    // Konu
    val title: String,
    // Yer
    val place: String,
    // Açıklama
    val note: String,
    // Gün
    val date: LocalDate,
    // Saat
    val time: LocalTime
)

// Pano ekranının durumu
data class RoomBoardUiState(
    // Oturumdaki kullanıcı
    val myUid: String? = null,
    // Oda (gelmediyse null)
    val room: SharedRoom? = null,
    // Üyelerin profilleri (avatarlar için)
    val members: Map<String, UserProfile> = emptyMap(),
    // Panonun okunma durumu
    val board: BoardState = BoardState.Loading,
    // Seçili bölüm
    val tab: BoardTab = BoardTab.TODOS,
    // Açık düzenleme paneli
    val editor: BoardEditor? = null,
    // Silme onayı
    val deletion: BoardDeletion? = null
) {
    // Odanın kurucusu (gelmediyse boş)
    val ownerId: String
        get() = room?.ownerId.orEmpty()
}

// Pano ekranının tek seferlik olayları
sealed interface BoardScreenEvent {
    // Bir işlemin sonucu (başarılıysa mesaj yok)
    data class Result(val result: BoardResult) : BoardScreenEvent

    // Görev tamamlandı ve 5 puan kazanıldı
    data object Rewarded : BoardScreenEvent

    // Oda artık açılamıyor (silindi veya kullanıcı çıkarıldı): ekran kapanır
    data object Closed : BoardScreenEvent
}

// İşlem sonucunun mesajı (başarılıysa null)
fun BoardResult.messageRes(): Int? = when (this) {
    // Başarılı
    BoardResult.SUCCESS -> null
    // Sınır
    BoardResult.LIMIT -> R.string.board_error_limit
    // İnternet
    BoardResult.NETWORK -> R.string.board_error_network
    // Diğer
    BoardResult.FAILED -> R.string.board_error_failed
}
