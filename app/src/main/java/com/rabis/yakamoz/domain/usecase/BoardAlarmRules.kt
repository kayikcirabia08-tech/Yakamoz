package com.rabis.yakamoz.domain.usecase

import com.rabis.yakamoz.domain.model.BoardEvent
import com.rabis.yakamoz.domain.model.BoardReminder
import com.rabis.yakamoz.domain.model.Rsvp
import kotlinx.serialization.Serializable
import java.time.LocalTime
import java.time.ZoneId

// Pano alarmının türü: hangi an için kurulduğu
@Serializable
enum class BoardAlarmKind {
    // Etkinlikten 1 gün önce
    EVENT_DAY_BEFORE,

    // Etkinlikten 1 saat önce
    EVENT_HOUR_BEFORE,

    // Etkinliğin tam saatinde
    EVENT_START,

    // Hatırlatmanın tarihinden bir gün önce saat 20:00
    REMINDER_EVE,

    // Hatırlatmanın günü sabah 09:00
    REMINDER_MORNING
}

// Telefonda kurulan tek bir pano alarmı. Telefon yeniden başlayınca tekrar kurulabilsin diye telefonda saklanır.
@Serializable
data class BoardAlarm(
    // Alarmın benzersiz anahtarı (oda, doküman ve tür)
    val key: String,
    // Odanın kimliği
    val roomId: String,
    // Odanın adı (bildirimde gösterilir)
    val roomName: String,
    // Tür
    val kind: BoardAlarmKind,
    // Etkinliğin konusu veya hatırlatmanın metni
    val title: String,
    // Etkinliğin yeri (hatırlatmada boş)
    val place: String,
    // Alarmın çalacağı an (milisaniye)
    val triggerAtMillis: Long,
    // Etkinliğin başlangıcı (hatırlatmada null; bildirimde saat yazmak için)
    val eventStartsAtMillis: Long? = null
)

// Pano alarmlarının kuralları: hangi etkinlik ve hatırlatma için hangi anlarda alarm kurulacağı. Sunucu kullanılmaz,
// her üyenin telefonu kendi alarmlarını bu kurallarla hesaplar.
object BoardAlarmRules {

    // Bir saat (milisaniye)
    private const val HOUR_MILLIS = 3_600_000L

    // Bir gün (milisaniye)
    private const val DAY_MILLIS = 24 * HOUR_MILLIS

    // Hatırlatmadan bir gün önceki bildirimin saati
    private val EVE_TIME: LocalTime = LocalTime.of(20, 0)

    // Hatırlatmanın günündeki bildirimin saati
    private val MORNING_TIME: LocalTime = LocalTime.of(9, 0)

    // Bir odanın etkinlik ve hatırlatmalarından gelecekteki alarmları hesaplar.
    // Etkinlik: 1 gün önce, 1 saat önce ve tam saatinde; "Katılmıyorum" diyene sadece tam saatinde.
    // Tarihli hatırlatma: bir gün önce 20:00 ve günün sabahı 09:00. Geçmişte kalan anlar atlanır.
    fun plan(
        // Odanın kimliği
        roomId: String,
        // Odanın adı
        roomName: String,
        // Bu telefondaki kullanıcı (katılım cevabı için)
        uid: String,
        // Etkinlikler
        events: List<BoardEvent>,
        // Hatırlatmalar
        reminders: List<BoardReminder>,
        // Şu an
        nowMillis: Long,
        // Telefonun saat dilimi (hatırlatma saatleri için)
        zone: ZoneId
    ): List<BoardAlarm> {
        // Sonuç listesi
        val alarms = mutableListOf<BoardAlarm>()
        // Her etkinlik
        events.forEach { event ->
            // Katılmıyorum dediyse sadece tam saat
            val declined = event.rsvp[uid] == Rsvp.NO
            // Kurulacak anlar
            val moments = buildList {
                // 1 gün önce
                if (!declined) add(BoardAlarmKind.EVENT_DAY_BEFORE to event.startsAtMillis - DAY_MILLIS)
                // 1 saat önce
                if (!declined) add(BoardAlarmKind.EVENT_HOUR_BEFORE to event.startsAtMillis - HOUR_MILLIS)
                // Tam saatinde
                add(BoardAlarmKind.EVENT_START to event.startsAtMillis)
            }
            // Gelecekteki anlar için alarm
            moments.filter { (_, at) -> at > nowMillis }.forEach { (kind, at) ->
                // Alarm
                alarms += BoardAlarm(
                    // Anahtar
                    key = key(roomId, event.id, kind),
                    // Oda
                    roomId = roomId,
                    // Oda adı
                    roomName = roomName,
                    // Tür
                    kind = kind,
                    // Konu
                    title = event.title,
                    // Yer
                    place = event.place,
                    // Çalma anı
                    triggerAtMillis = at,
                    // Başlangıç
                    eventStartsAtMillis = event.startsAtMillis
                )
            }
        }
        // Her tarihli hatırlatma
        reminders.forEach { reminder ->
            // Tarih yoksa alarm yok
            val date = reminder.date ?: return@forEach
            // Kurulacak anlar (telefonun saat dilimine göre)
            val moments = listOf(
                // Bir gün önce akşam
                BoardAlarmKind.REMINDER_EVE to date.minusDays(1).atTime(EVE_TIME).atZone(zone).toInstant().toEpochMilli(),
                // Günün sabahı
                BoardAlarmKind.REMINDER_MORNING to date.atTime(MORNING_TIME).atZone(zone).toInstant().toEpochMilli()
            )
            // Gelecekteki anlar için alarm
            moments.filter { (_, at) -> at > nowMillis }.forEach { (kind, at) ->
                // Alarm
                alarms += BoardAlarm(
                    // Anahtar
                    key = key(roomId, reminder.id, kind),
                    // Oda
                    roomId = roomId,
                    // Oda adı
                    roomName = roomName,
                    // Tür
                    kind = kind,
                    // Metin
                    title = reminder.text,
                    // Yer yok
                    place = "",
                    // Çalma anı
                    triggerAtMillis = at
                )
            }
        }
        // Hesaplanan alarmlar
        return alarms
    }

    // Alarmın anahtarı: aynı doküman ve tür için hep aynı (yeniden hesaplanınca eskisinin yerine geçer)
    fun key(roomId: String, documentId: String, kind: BoardAlarmKind): String = "${roomId}_${documentId}_${kind.name}"
}
