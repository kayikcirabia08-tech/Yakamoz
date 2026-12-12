package com.rabis.yakamoz.domain.model

import java.time.LocalDate

// Ortak panodaki bir yapılacak. Odanın her üyesi ekler ve tamamlayabilir; düzenleme ve silme ekleyene ve kurucuya açıktır.
data class BoardTodo(
    // Dokümanın kimliği
    val id: String,
    // Başlık
    val title: String,
    // Ekleyenin kimliği
    val createdBy: String,
    // Eklenme anı (sunucu saati; henüz yazılmadıysa null)
    val createdAtMillis: Long?,
    // Yapıldı mı
    val done: Boolean,
    // Tamamlayanın kimliği (yapılmadıysa null)
    val doneBy: String?,
    // Tamamlanma anı (yapılmadıysa null)
    val doneAtMillis: Long?,
    // Bu görev daha önce puan verdi mi (bir kez verir)
    val pointsAwarded: Boolean
)

// Bir etkinliğe katılım cevabı
enum class Rsvp {
    // Katılıyorum
    YES,

    // Katılmıyorum
    NO
}

// Ortak panodaki bir etkinlik (fiziksel buluşma): konu, yer, tarih ve saat, açıklama ve üyelerin katılım cevapları
data class BoardEvent(
    // Dokümanın kimliği
    val id: String,
    // Konu
    val title: String,
    // Yer (boş olabilir)
    val place: String,
    // Açıklama (boş olabilir)
    val note: String,
    // Başlangıç anı (milisaniye)
    val startsAtMillis: Long,
    // Ekleyenin kimliği
    val createdBy: String,
    // Üyelerin cevapları (kimlik -> cevap)
    val rsvp: Map<String, Rsvp>
)

// Ortak panodaki kısa bir hatırlatma (ör. sınav tarihi). Tarih saatsizdir, saat dilimi kaymasın diye metin olarak tutulur.
data class BoardReminder(
    // Dokümanın kimliği
    val id: String,
    // Metin
    val text: String,
    // Tarih (yoksa null)
    val date: LocalDate?,
    // Ekleyenin kimliği
    val createdBy: String,
    // Eklenme anı (sıralama için; henüz yazılmadıysa null)
    val createdAtMillis: Long?
)

// Panonun okunan içeriği
data class BoardContent(
    // Yapılmamış görevler
    val openTodos: List<BoardTodo>,
    // Son günlerde tamamlanan görevler
    val doneTodos: List<BoardTodo>,
    // Yaklaşan (ve son bir günde geçmiş) etkinlikler
    val events: List<BoardEvent>,
    // Hatırlatmalar
    val reminders: List<BoardReminder>
)

// Panonun okunma durumu
sealed interface BoardState {
    // Okunuyor
    data object Loading : BoardState

    // Okundu
    data class Ready(val content: BoardContent) : BoardState

    // Okunamadı
    data object Failed : BoardState
}

// Pano işlemlerinin sonucu
enum class BoardResult {
    // Yapıldı
    SUCCESS,

    // Sınır doldu (ör. en fazla 50 açık görev)
    LIMIT,

    // İnternet yok (yazma telefonda sırada, internet gelince gönderilir)
    NETWORK,

    // Kural reddetti veya başka bir hata
    FAILED
}

// Pano sınırları. Metin uzunlukları firestore.rules içindeki pano kurallarıyla birebir aynı tutulmalıdır.
object BoardLimits {
    // Görev başlığının en fazla uzunluğu
    const val TODO_TITLE_MAX = 100

    // Etkinlik konusunun en fazla uzunluğu
    const val EVENT_TITLE_MAX = 80

    // Etkinlik yerinin en fazla uzunluğu
    const val EVENT_PLACE_MAX = 100

    // Etkinlik açıklamasının en fazla uzunluğu
    const val EVENT_NOTE_MAX = 300

    // Hatırlatma metninin en fazla uzunluğu
    const val REMINDER_TEXT_MAX = 200

    // En fazla açık görev (kurallar sayamaz, uygulama kontrol eder)
    const val MAX_OPEN_TODOS = 50

    // En fazla yaklaşan etkinlik (uygulama kontrol eder)
    const val MAX_EVENTS = 20

    // En fazla hatırlatma (uygulama kontrol eder)
    const val MAX_REMINDERS = 30

    // Tamamlanan görevler kaç gün gösterilir
    const val DONE_WINDOW_DAYS = 7L

    // Geçmiş etkinlikler kaç saat daha gösterilir
    const val EVENT_PAST_HOURS = 24L

    // Etkinlik en fazla kaç gün sonrasına kurulabilir
    const val EVENT_MAX_AHEAD_DAYS = 366L

    // Puan için görevin en az kaç dakika önce eklenmiş olması gerekir (kural 30 dakika ister, uygulama 1 dakika pay bırakır)
    const val TODO_REWARD_MIN_AGE_MINUTES = 30L

    // Uygulamanın saat farkı için bıraktığı pay (dakika)
    const val TODO_REWARD_SAFETY_MINUTES = 1L
}

// Pano görevini tamamlamanın sonucu
data class TodoCompletion(
    // İşlemin sonucu
    val result: BoardResult,
    // Tamamlayan 5 puan aldı mı
    val rewarded: Boolean
)
