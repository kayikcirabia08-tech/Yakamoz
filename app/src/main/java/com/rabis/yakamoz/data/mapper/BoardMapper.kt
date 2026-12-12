package com.rabis.yakamoz.data.mapper

import com.google.firebase.firestore.DocumentSnapshot
import com.rabis.yakamoz.data.remote.FirestoreBoardDataSource as Remote
import com.rabis.yakamoz.domain.model.BoardEvent
import com.rabis.yakamoz.domain.model.BoardReminder
import com.rabis.yakamoz.domain.model.BoardTodo
import com.rabis.yakamoz.domain.model.Rsvp
import java.time.LocalDate

// Pano görevi dokümanını modele çevirir (bozuksa null)
fun DocumentSnapshot.toBoardTodo(): BoardTodo? {
    // Ekleyen yoksa bozuk
    val createdBy = getString(Remote.FIELD_CREATED_BY) ?: return null
    // Model
    return BoardTodo(
        // Kimlik
        id = id,
        // Başlık
        title = getString(Remote.FIELD_TITLE).orEmpty(),
        // Ekleyen
        createdBy = createdBy,
        // Eklenme anı (sunucu saati henüz gelmediyse tahmini değer)
        createdAtMillis = millis(Remote.FIELD_CREATED_AT),
        // Yapıldı mı
        done = getBoolean(Remote.FIELD_DONE) == true,
        // Tamamlayan
        doneBy = getString(Remote.FIELD_DONE_BY),
        // Tamamlanma anı
        doneAtMillis = millis(Remote.FIELD_DONE_AT),
        // Puan verdi mi
        pointsAwarded = getBoolean(Remote.FIELD_POINTS_AWARDED) == true
    )
}

// Etkinlik dokümanını modele çevirir (bozuksa null)
fun DocumentSnapshot.toBoardEvent(): BoardEvent? {
    // Ekleyen yoksa bozuk
    val createdBy = getString(Remote.FIELD_CREATED_BY) ?: return null
    // Başlangıç yoksa bozuk
    val startsAt = millis(Remote.FIELD_STARTS_AT) ?: return null
    // Katılım cevapları: tanınmayan değerler atlanır
    val rsvp = (get(Remote.FIELD_RSVP) as? Map<*, *>).orEmpty().mapNotNull { (key, value) ->
        // Kimlik ve cevap
        val uid = key as? String ?: return@mapNotNull null
        // Cevap
        val answer = Rsvp.entries.firstOrNull { it.name == value } ?: return@mapNotNull null
        // Çift
        uid to answer
    }.toMap()
    // Model
    return BoardEvent(
        // Kimlik
        id = id,
        // Konu
        title = getString(Remote.FIELD_TITLE).orEmpty(),
        // Yer
        place = getString(Remote.FIELD_PLACE).orEmpty(),
        // Açıklama
        note = getString(Remote.FIELD_NOTE).orEmpty(),
        // Başlangıç
        startsAtMillis = startsAt,
        // Ekleyen
        createdBy = createdBy,
        // Cevaplar
        rsvp = rsvp
    )
}

// Hatırlatma dokümanını modele çevirir (bozuksa null)
fun DocumentSnapshot.toBoardReminder(): BoardReminder? {
    // Ekleyen yoksa bozuk
    val createdBy = getString(Remote.FIELD_CREATED_BY) ?: return null
    // Model
    return BoardReminder(
        // Kimlik
        id = id,
        // Metin
        text = getString(Remote.FIELD_TEXT).orEmpty(),
        // Tarih (okunamazsa yok sayılır)
        date = getString(Remote.FIELD_DATE)?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        // Ekleyen
        createdBy = createdBy,
        // Eklenme anı
        createdAtMillis = millis(Remote.FIELD_CREATED_AT)
    )
}

// Zaman damgası alanını milisaniyeye çevirir. Telefonda bekleyen yazmada sunucu saati henüz yoksa tahmini değer kullanılır.
private fun DocumentSnapshot.millis(field: String): Long? =
    // Tahmini değerle oku
    getTimestamp(field, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
