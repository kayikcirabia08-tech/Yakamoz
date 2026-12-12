package com.rabis.yakamoz.domain.model

import java.util.Locale

// Arkadaşlık kodu yardımcıları
object FriendCodes {

    // Kullanıcının yazdığı kodu Firestore'daki biçime getirir: tireler ve boşluklar silinir, harfler büyütülür.
    // Ör. " abc-def " -> "ABCDEF". Büyütme dile göre değil (Locale.ROOT) yapılır, "i" harfi "İ" olmaz.
    fun normalize(input: String): String =
        // Tire ve boşluk dışındaki karakterler, büyük harfle
        input.filterNot { it == '-' || it.isWhitespace() }.uppercase(Locale.ROOT)
}

// Sosyal özelliklerin sınırları (firestore.rules içindeki değerlerle aynı tutulmalı)
object SocialLimits {
    // Bir kullanıcının en fazla arkadaş sayısı (kabul edilmiş ve giden istekler birlikte sayılır, uygulamada kontrol edilir)
    const val MAX_FRIENDS = 50

    // Aynı kişiye iki dürtme arasında en az geçmesi gereken süre (kurallar da 1 saat ister)
    const val NUDGE_COOLDOWN_MILLIS = 60L * 60L * 1000L

    // Bir kişinin bir günde gönderebileceği en fazla dürtme (kurallar da 10 ister)
    const val MAX_NUDGES_PER_DAY = 10

    // Bir dürtmeye teşekkür edilebilecek en uzun süre (kurallar da 24 saat ister)
    const val THANKS_WINDOW_MILLIS = 24L * 60L * 60L * 1000L

    // Uygulama kapalıyken gelen kutusunun kontrol edilme aralığı (dakika)
    const val NUDGE_CHECK_INTERVAL_MINUTES = 30L
}

// Gelen kutusundaki notun türü (kurallardaki listeyle aynı)
enum class InboxKind {
    // Dürtme
    NUDGE,

    // Arkadaşlık isteği
    REQUEST,

    // Dürtmeye teşekkür notu (users/{alıcı}/nudges/{gönderen}_thanks, dürtmeden ayrı dokümanda)
    THANKS,

    // Ortak odaya davet notu (users/{alıcı}/nudges/{gönderen}_invite_{oda}, oda başına ayrı doküman)
    INVITE
}

// Bekleyen arkadaşlık istekleri sayısı
data class PendingCounts(
    // Gelen istekler
    val incoming: Int = 0,
    // Gönderilen istekler
    val outgoing: Int = 0
) {
    // Toplam
    val total: Int
        // İkisinin toplamı
        get() = incoming + outgoing
}

// Bugün gönderilen dürtme sayısı (profildeki nudgeDay ve nudgesToday)
data class NudgeQuota(
    // Sayacın günü (Türkiye günü, hiç dürtülmediyse null)
    val day: Long? = null,
    // O gün gönderilen dürtme sayısı
    val count: Int = 0
) {
    // Verilen günde kaç dürtme gönderildi
    fun usedOn(today: Long): Int = if (day == today) count else 0
}

// Arkadaşlık kaydının durumu
enum class FriendshipStatus {
    // İstek gönderildi, karşı taraf henüz kabul etmedi
    PENDING,

    // Arkadaşlar
    ACCEPTED
}

// Kullanıcının bir başka kişiyle arkadaşlık kaydı (friendships/{a_b}), kullanıcının gözünden
data class Friendship(
    // Karşı tarafın kimliği
    val otherUid: String,
    // Durum
    val status: FriendshipStatus,
    // İsteği karşı taraf mı gönderdi (gelen istek)
    val incoming: Boolean
)

// Bir kişinin şu anki odak seansı (profildeki focusStartedAt ve focusPlannedMinutes).
// Seans kapanınca alanlar silinir. Yarım kalan seans, planlanan süre dolunca kendiliğinden "çalışmıyor" sayılır.
data class FocusPresence(
    // Seansın başladığı an (sunucu saati, milisaniye)
    val startedAtMillis: Long,
    // Planlanan süre (dakika)
    val plannedMinutes: Int
) {
    // Verilen anda çalışıyor mu: başlangıç ile planlanan bitiş arasında
    fun isWorkingAt(nowMillis: Long): Boolean =
        // Başlangıçtan sonra ve planlanan bitişten önce. Başlangıç sunucu saatidir; bakan telefonun saati biraz geride
        // olabileceği için başlangıçtan az önceki anlar da çalışıyor sayılır.
        nowMillis >= startedAtMillis - CLOCK_SKEW_MILLIS && nowMillis < startedAtMillis + plannedMinutes * MINUTE_MILLIS

    // Sınıfa ait sabit değerler
    private companion object {
        // Bir dakika (milisaniye)
        const val MINUTE_MILLIS = 60_000L
        // Telefon saati ile sunucu saati arasında hoş görülen fark (milisaniye)
        const val CLOCK_SKEW_MILLIS = 5 * 60_000L
    }
}

// Dürtme mesajları. Serbest metin yoktur: mesaj alıcının telefonunda kendi dilinde gösterilir.
// Liste firestore.rules içindeki dürtme kuralıyla birebir aynı tutulmalıdır.
enum class NudgeMessage {
    // "Hadi, birlikte çalışalım!"
    STUDY_TOGETHER,

    // "Başarabilirsin, devam et!"
    YOU_GOT_THIS,

    // "Mola bitti, masana dön!"
    BACK_TO_DESK,

    // "Seninle gurur duyuyorum!"
    PROUD_OF_YOU
}

// Gelen kutusundaki bir not (users/{ben}/nudges/{gönderen}): dürtme, arkadaşlık isteği veya teşekkür
// (teşekkür notu users/{ben}/nudges/{gönderen}_thanks dokümanındadır)
data class Nudge(
    // Gönderenin kimliği
    val fromUid: String,
    // Gönderenin takma adı (gönderilirken yazılır, kural profildeki adla aynı olduğunu doğrular)
    val fromNick: String,
    // Türü
    val kind: InboxKind,
    // Mesaj (sadece dürtmede, istekte null)
    val message: NudgeMessage?,
    // Gönderilme anı (sunucu saati, milisaniye)
    val sentAtMillis: Long,
    // Gönderenin elementi (gösterimdeki avatar ve efekt için; eski notlarda yoksa null)
    val fromElement: Element? = null,
    // Gönderenin avatarı (eski notlarda veya avatarı olmayan profillerde null)
    val fromAvatar: Avatar? = null,
    // Davetteki odanın kimliği (sadece davet notunda)
    val roomId: String? = null,
    // Davetteki odanın adı (sadece davet notunda)
    val roomName: String? = null
)

// Kodla arkadaş ekleme sonucu
enum class AddFriendResult {
    // İstek gönderildi
    SENT,

    // Karşı taraf zaten istek göndermişti, istek kabul edildi
    ACCEPTED_INCOMING,

    // Bu kodla bir kullanıcı yok
    NOT_FOUND,

    // Kendi kodu
    SELF,

    // Zaten arkadaşlar
    ALREADY_FRIENDS,

    // İstek zaten gönderilmiş
    ALREADY_REQUESTED,

    // Arkadaş sınırına ulaşıldı
    LIMIT_REACHED,

    // Bu kişiye son bir saatte zaten istek gönderildi
    TOO_SOON,

    // İnternet yok veya başka bir hata
    FAILED
}

// Dürtme gönderme sonucu
enum class NudgeResult {
    // Gönderildi
    SENT,

    // Bu kişiye son bir saatte zaten dürtme gönderildi
    TOO_SOON,

    // Bugünkü 10 dürtme hakkı doldu
    DAILY_LIMIT,

    // İnternet yok veya başka bir hata
    FAILED
}
