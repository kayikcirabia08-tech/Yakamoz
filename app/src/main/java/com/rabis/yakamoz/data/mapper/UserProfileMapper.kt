package com.rabis.yakamoz.data.mapper

import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.rabis.yakamoz.data.remote.FirestoreProfileDataSource
import com.rabis.yakamoz.domain.model.Avatar
import com.rabis.yakamoz.domain.model.DeskSetup
import com.rabis.yakamoz.domain.model.Element
import com.rabis.yakamoz.domain.model.FocusPresence
import com.rabis.yakamoz.domain.model.FocusSpan
import com.rabis.yakamoz.domain.model.FriendCodes
import com.rabis.yakamoz.domain.model.RoomSetup
import com.rabis.yakamoz.domain.model.Streak
import com.rabis.yakamoz.domain.model.UserProfile
import com.rabis.yakamoz.domain.model.NudgeQuota
import com.rabis.yakamoz.domain.model.ProfileAbout
import com.rabis.yakamoz.domain.model.StudyTag
import com.rabis.yakamoz.domain.model.StudyTime
import com.rabis.yakamoz.domain.model.Title
import com.rabis.yakamoz.domain.model.TitleCounters
import com.rabis.yakamoz.domain.model.TitleLimits
import com.rabis.yakamoz.domain.model.TitleState

// Logcat'te uyarıları bu etiketle bulmak için
private const val TAG = "UserProfileMapper"

// Element alanı tanınmazsa kullanılacak element. Kullanıcıyı dışarıda bırakmamak için profil yine açılır.
private val FALLBACK_ELEMENT = Element.FIRE

// Firestore'daki profil dokümanını UserProfile modeline çevirir.
// Konsoldan elle yapılan hatalar (fazla boşluk, küçük harf, yanlış tür, tanınmayan değer) profili kilitlemez:
// değer temizlenip okunur, olmazsa varsayılan kullanılır ve Logcat'e uyarı yazılır.
// Sadece takma ad veya arkadaşlık kodu yoksa null döner, çünkü bunların anlamlı bir varsayılanı yoktur.
fun DocumentSnapshot.toUserProfile(): UserProfile? {
    // Takma adı oku (kenar boşlukları temizlenmiş), yoksa veya boşsa çevirme
    val nick = readText(FirestoreProfileDataSource.FIELD_NICK)?.takeIf { it.isNotEmpty() } ?: run {
        // Neden okunamadığını yaz
        Log.w(TAG, "Profil okunamadı: '${FirestoreProfileDataSource.FIELD_NICK}' alanı yok veya boş")
        // Profil okunamadı say
        return null
    }
    // Arkadaşlık kodunu oku ve Firestore biçimine getir (tiresiz, boşluksuz, büyük harf)
    val friendCode = readText(FirestoreProfileDataSource.FIELD_FRIEND_CODE)
        // Tire ve boşlukları sil, harfleri büyüt
        ?.let(FriendCodes::normalize)
        // Boş kaldıysa yok say
        ?.takeIf { it.isNotEmpty() }
        // Kod yoksa
        ?: run {
            // Neden okunamadığını yaz
            Log.w(TAG, "Profil okunamadı: '${FirestoreProfileDataSource.FIELD_FRIEND_CODE}' alanı yok veya boş")
            // Profil okunamadı say
            return null
        }
    // Elementi oku, tanınmazsa varsayılan element
    val element = enumByName(
        // Ham değer
        value = get(FirestoreProfileDataSource.FIELD_ELEMENT),
        // Tanınmazsa
        fallback = FALLBACK_ELEMENT,
        // Uyarıda görünecek alan adı
        field = FirestoreProfileDataSource.FIELD_ELEMENT,
        // Alan hiç yoksa da uyar, çünkü element zorunlu bir alandır
        warnIfMissing = true
    )
    // Toplam puan (yoksa veya sayı değilse 0). Açık eşyalar buna göre çözülür.
    val totalPoints = readPoints(FirestoreProfileDataSource.FIELD_TOTAL_POINTS)
    // Tüm alanlardan modeli oluştur
    return UserProfile(
        // Doküman adı kullanıcı kimliğidir
        uid = id,
        // Takma ad
        nick = nick,
        // Arkadaşlık kodu
        friendCode = friendCode,
        // Element
        element = element,
        // Element değiştirme hakkı kullanıldı mı (yoksa veya doğru/yanlış değilse false)
        elementChanged = readFlag(FirestoreProfileDataSource.FIELD_ELEMENT_CHANGED),
        // Toplam puan
        totalPoints = totalPoints,
        // Aktif puan (yoksa veya sayı değilse 0)
        activePoints = readPoints(FirestoreProfileDataSource.FIELD_ACTIVE_POINTS),
        // Avatar (alan yoksa veya bozuksa varsayılan, kilitli aksesuar aksesuarsız)
        avatar = readAvatar().resolve(totalPoints),
        // Masa eşyaları (alan yoksa açık eşyalar kendiliğinden)
        desk = readDesk(totalPoints),
        // Oda eşyaları (alan yoksa açık eşyalar kendiliğinden)
        room = readRoom(totalPoints),
        // Profil fotoğrafı sürümü (yoksa veya sayı değilse 0)
        avatarVersion = readPoints(FirestoreProfileDataSource.FIELD_AVATAR_VERSION),
        // Oluşturma zamanını milisaniyeye çevir (sunucu saati henüz gelmediyse veya tür yanlışsa null)
        createdAtMillis = readTimestamp(FirestoreProfileDataSource.FIELD_CREATED_AT)?.toDate()?.time,
        // Çalışma serisi (alanlar yoksa veya bozuksa seri yok)
        streak = readStreak(),
        // Şu anki odak seansı (alanlar yoksa veya bozuksa yok)
        focusPresence = readFocusPresence(),
        // Kendini tanıtma alanı
        about = readAbout(),
        // Unvanlar
        titles = readTitles(),
        // Unvan sayaçları
        titleCounters = readTitleCounters(),
        // Dürtme sayacı
        nudgeQuota = NudgeQuota(
            // Gün (yoksa null)
            day = (get(FirestoreProfileDataSource.FIELD_NUDGE_DAY) as? Number)?.toLong(),
            // Sayı
            count = readPoints(FirestoreProfileDataSource.FIELD_NUDGES_TODAY).toInt()
        )
    )
}

// Kendini tanıtma alanını okur. Tanınmayan etiketler atlanır.
private fun DocumentSnapshot.readAbout(): ProfileAbout = ProfileAbout(
    // Hakkımda yazısı (yoksa boş)
    text = readText(FirestoreProfileDataSource.FIELD_ABOUT).orEmpty(),
    // Etiketler (tanınmayanlar atlanır)
    tags = readNameList(FirestoreProfileDataSource.FIELD_STUDY_TAGS).mapNotNull { name -> StudyTag.entries.firstOrNull { it.name == name } }.distinct(),
    // Çalışma zamanı (yoksa veya tanınmazsa null)
    studyTime = enumByNameOrNull<StudyTime>(get(FirestoreProfileDataSource.FIELD_STUDY_TIME), FirestoreProfileDataSource.FIELD_STUDY_TIME)
)

// Unvanları okur. Tanınmayan unvanlar (ör. yeni sürümde eklenen) atlanır; aktif unvan ve vitrin kazanılmışlardan seçilir.
fun DocumentSnapshot.readTitles(): TitleState {
    // Kazanılanlar
    val earned = readNameList(FirestoreProfileDataSource.FIELD_TITLES).mapNotNull { name -> Title.entries.firstOrNull { it.name == name } }.distinct()
    // Aktif unvan (kazanılmamışsa yok sayılır)
    val active = enumByNameOrNull<Title>(get(FirestoreProfileDataSource.FIELD_ACTIVE_TITLE), FirestoreProfileDataSource.FIELD_ACTIVE_TITLE)?.takeIf { it in earned }
    // Vitrin (kazanılmışlardan, en fazla 3)
    val showcase = readNameList(FirestoreProfileDataSource.FIELD_SHOWCASE)
        // Tanınanlar
        .mapNotNull { name -> Title.entries.firstOrNull { it.name == name } }
        // Kazanılmış ve tekrarsız
        .filter { it in earned }.distinct().take(TitleLimits.MAX_SHOWCASE)
    // Model
    return TitleState(earned = earned, active = active, showcase = showcase)
}

// Unvan sayaçlarını okur (yoksa sıfır)
fun DocumentSnapshot.readTitleCounters(): TitleCounters = TitleCounters(
    // En uzun seri
    bestStreak = readPoints(FirestoreProfileDataSource.FIELD_BEST_STREAK).toInt(),
    // Anka işareti
    streakComeback = readFlag(FirestoreProfileDataSource.FIELD_STREAK_COMEBACK),
    // Gece dakikaları
    nightMinutes = readPoints(FirestoreProfileDataSource.FIELD_NIGHT_MINUTES),
    // Sabah dakikaları
    dawnMinutes = readPoints(FirestoreProfileDataSource.FIELD_DAWN_MINUTES),
    // Odak zinciri
    focusChain = readPoints(FirestoreProfileDataSource.FIELD_FOCUS_CHAIN).toInt(),
    // Zincirin son bitişi
    focusChainEndedAtMillis = readTimestamp(FirestoreProfileDataSource.FIELD_FOCUS_CHAIN_ENDED_AT)?.toDate()?.time,
    // Uzun odaklar
    longSessions = readPoints(FirestoreProfileDataSource.FIELD_LONG_SESSIONS).toInt(),
    // Aktif günler
    activeDays = readPoints(FirestoreProfileDataSource.FIELD_ACTIVE_DAYS).toInt(),
    // Son aktif gün
    activeLastDay = (get(FirestoreProfileDataSource.FIELD_ACTIVE_LAST_DAY) as? Number)?.toLong(),
    // Arkadaş sayısı
    friendCount = readPoints(FirestoreProfileDataSource.FIELD_FRIEND_COUNT).toInt(),
    // Puan veren bir görev kaydı var mı (İlk Adım)
    hasTaskReward = get(FirestoreProfileDataSource.FIELD_LAST_TASK_REWARD) != null,
    // Aynı anda yapılan odaklar
    fireflySessions = readPoints(FirestoreProfileDataSource.FIELD_FIREFLY_SESSIONS).toInt()
)

// Son puanlı odağın başlangıcını ve bitişini okur (Ateşböceği adayı aranırken kullanılır). Yoksa null.
fun DocumentSnapshot.readLastFocus(): FocusSpan? {
    // Başlangıç (sunucu saati)
    val startedAt = readTimestamp(FirestoreProfileDataSource.FIELD_LAST_FOCUS_STARTED_AT) ?: return null
    // Bitiş (sunucu saati)
    val endedAt = readTimestamp(FirestoreProfileDataSource.FIELD_LAST_FOCUS_ENDED_AT) ?: return null
    // Modeli oluştur
    return FocusSpan(startMillis = startedAt.toDate().time, endMillis = endedAt.toDate().time)
}

// Şu anki odak seansını okur (dışarıdan kullanılabilen hali, Ateşböceği adayı aranırken)
fun DocumentSnapshot.readCurrentFocus(): FocusPresence? = readFocusPresence()

// Metin listesi alanını okur (yoksa veya liste değilse boş)
private fun DocumentSnapshot.readNameList(field: String): List<String> =
    // Listedeki metinler
    (get(field) as? List<*>)?.filterIsInstance<String>().orEmpty()

// Şu anki odak seansını okur (seans başlarken yazılır, kapanınca silinir). Alanlardan biri yoksa veya bozuksa null.
private fun DocumentSnapshot.readFocusPresence(): FocusPresence? {
    // Başlangıç anı (sunucu saati), yoksa seans yok
    val startedAt = readTimestamp(FirestoreProfileDataSource.FIELD_FOCUS_STARTED_AT) ?: return null
    // Planlanan süre, yoksa veya sayı değilse seans yok
    val planned = (get(FirestoreProfileDataSource.FIELD_FOCUS_PLANNED_MINUTES) as? Number)?.toInt() ?: return null
    // Modeli oluştur
    return FocusPresence(startedAtMillis = startedAt.toDate().time, plannedMinutes = planned)
}

// Çalışma serisini okur. Gün alanı yoksa veya sayı değilse seri yok sayılır.
fun DocumentSnapshot.readStreak(): Streak {
    // Son sayılan gün, yoksa veya sayı değilse seri yok
    val lastDay = (get(FirestoreProfileDataSource.FIELD_STREAK_LAST_DAY) as? Number)?.toLong() ?: return Streak.None
    // Serinin uzunluğu (yoksa veya bozuksa 0, eksi değer anlamsız)
    val days = readPoints(FirestoreProfileDataSource.FIELD_STREAK_DAYS).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    // Modeli oluştur
    return Streak(days = days, lastDay = lastDay)
}

// Metin alanını okur ve kenar boşluklarını siler. Alan yoksa null, metin değilse uyarı yazıp null döner.
private fun DocumentSnapshot.readText(field: String): String? {
    // Ham değer
    val raw = get(field) ?: return null
    // Metinse kenar boşluklarını sil
    if (raw is String) return raw.trim()
    // Metin değil: türünü yaz (değerin kendisi kişisel olabilir, yazılmaz)
    Log.w(TAG, "'$field' alanı metin değil (${raw::class.java.simpleName}), yok sayıldı")
    // Okunamadı
    return null
}

// Sayı alanını okur. Alan yoksa 0; sayı değilse veya eksiyse uyarı yazıp 0'a çeker.
private fun DocumentSnapshot.readPoints(field: String): Long {
    // Ham değer, yoksa 0
    val raw = get(field) ?: return 0L
    // Sayı değilse
    if (raw !is Number) {
        // Uyarı yaz. Metin olarak yazılmış sayılar da kabul edilmez, çünkü güvenlik kuralları onları sayı saymaz.
        Log.w(TAG, "'$field' alanı sayı değil ('$raw'), 0 kullanıldı")
        // Varsayılan
        return 0L
    }
    // Tam sayıya çevir
    val value = raw.toLong()
    // Eksi değer anlamsız
    if (value < 0) {
        // Uyarı yaz
        Log.w(TAG, "'$field' alanı eksi ($value), 0 kullanıldı")
        // Varsayılan
        return 0L
    }
    // Geçerli değer
    return value
}

// Doğru/yanlış alanını okur. Alan yoksa false; başka türdeyse uyarı yazıp false döner.
private fun DocumentSnapshot.readFlag(field: String): Boolean {
    // Ham değer, yoksa false
    val raw = get(field) ?: return false
    // Doğru/yanlışsa olduğu gibi
    if (raw is Boolean) return raw
    // Başka tür: uyar
    Log.w(TAG, "'$field' alanı doğru/yanlış değil ('$raw'), false kullanıldı")
    // Varsayılan
    return false
}

// Zaman alanını okur. Alan yoksa null; başka türdeyse uyarı yazıp null döner.
private fun DocumentSnapshot.readTimestamp(field: String): Timestamp? {
    // Ham değer, yoksa null
    val raw = get(field) ?: return null
    // Zaman damgasıysa olduğu gibi
    if (raw is Timestamp) return raw
    // Başka tür: uyar
    Log.w(TAG, "'$field' alanı zaman damgası değil ('$raw'), yok sayıldı")
    // Okunamadı
    return null
}

// Avatar alanını okur. Alan yoksa varsayılan avatar döner. Tanınmayan bir seçenek adı varsa
// sadece o parça varsayılana döner (ör. uygulamanın yeni sürümünde eklenen bir aksesuar eski sürümde).
private fun DocumentSnapshot.readAvatar(): Avatar =
    // Profilin avatar alanı, yoksa varsayılan
    readAvatarField(FirestoreProfileDataSource.FIELD_AVATAR) ?: Avatar.Default

// Verilen alandaki avatar haritasını okur (profilde "avatar", gelen kutusunda "fromAvatar"). Alan yoksa null.
internal fun DocumentSnapshot.readAvatarField(field: String): Avatar? {
    // Avatar haritası (yoksa null)
    val map = readMap(field) ?: return null
    // Varsayılan değerler
    val fallback = Avatar.Default
    // Her parçayı ayrı oku
    return Avatar(
        // Ton
        tone = enumByName(map[FirestoreProfileDataSource.AVATAR_TONE], fallback.tone, "avatar." + FirestoreProfileDataSource.AVATAR_TONE),
        // Göz
        eyes = enumByName(map[FirestoreProfileDataSource.AVATAR_EYES], fallback.eyes, "avatar." + FirestoreProfileDataSource.AVATAR_EYES),
        // İfade
        expression = enumByName(map[FirestoreProfileDataSource.AVATAR_EXPRESSION], fallback.expression, "avatar." + FirestoreProfileDataSource.AVATAR_EXPRESSION),
        // Aksesuar
        accessory = enumByName(map[FirestoreProfileDataSource.AVATAR_ACCESSORY], fallback.accessory, "avatar." + FirestoreProfileDataSource.AVATAR_ACCESSORY)
    )
}

// Masa alanını okur. Alan veya bir yuva yoksa ya da seçim tanınmıyorsa o yuva puana göre kendiliğinden seçilir.
private fun DocumentSnapshot.readDesk(points: Long): DeskSetup {
    // Masa haritası (yoksa boş: tüm yuvalar kendiliğinden)
    val map = readMap(FirestoreProfileDataSource.FIELD_DESK) ?: emptyMap<String, Any>()
    // Her yuvayı ayrı oku ve çöz
    return DeskSetup.resolve(
        // Toplam puan
        points = points,
        // Lamba
        lamp = enumByNameOrNull(map[FirestoreProfileDataSource.DESK_LAMP], "desk." + FirestoreProfileDataSource.DESK_LAMP),
        // Bitki
        plant = enumByNameOrNull(map[FirestoreProfileDataSource.DESK_PLANT], "desk." + FirestoreProfileDataSource.DESK_PLANT),
        // Kitaplar
        books = enumByNameOrNull(map[FirestoreProfileDataSource.DESK_BOOKS], "desk." + FirestoreProfileDataSource.DESK_BOOKS),
        // Kupa
        mug = enumByNameOrNull(map[FirestoreProfileDataSource.DESK_MUG], "desk." + FirestoreProfileDataSource.DESK_MUG),
        // Saat
        clock = enumByNameOrNull(map[FirestoreProfileDataSource.DESK_CLOCK], "desk." + FirestoreProfileDataSource.DESK_CLOCK),
        // Süs
        deco = enumByNameOrNull(map[FirestoreProfileDataSource.DESK_DECO], "desk." + FirestoreProfileDataSource.DESK_DECO)
    )
}

// Oda alanını okur. Alan veya bir yuva yoksa ya da seçim tanınmıyorsa o yuva puana göre kendiliğinden seçilir.
private fun DocumentSnapshot.readRoom(points: Long): RoomSetup {
    // Oda haritası (yoksa boş: tüm yuvalar kendiliğinden)
    val map = readMap(FirestoreProfileDataSource.FIELD_ROOM) ?: emptyMap<String, Any>()
    // Her yuvayı ayrı oku ve çöz
    return RoomSetup.resolve(
        // Toplam puan
        points = points,
        // Duvar rengi
        wall = enumByNameOrNull(map[FirestoreProfileDataSource.ROOM_WALL], "room." + FirestoreProfileDataSource.ROOM_WALL),
        // Halı
        rug = enumByNameOrNull(map[FirestoreProfileDataSource.ROOM_RUG], "room." + FirestoreProfileDataSource.ROOM_RUG),
        // Duvar süsü
        wallArt = enumByNameOrNull(map[FirestoreProfileDataSource.ROOM_WALL_ART], "room." + FirestoreProfileDataSource.ROOM_WALL_ART),
        // Raf
        shelf = enumByNameOrNull(map[FirestoreProfileDataSource.ROOM_SHELF], "room." + FirestoreProfileDataSource.ROOM_SHELF),
        // Köşe bitkisi
        cornerPlant = enumByNameOrNull(map[FirestoreProfileDataSource.ROOM_CORNER_PLANT], "room." + FirestoreProfileDataSource.ROOM_CORNER_PLANT),
        // Işıklar
        lights = enumByNameOrNull(map[FirestoreProfileDataSource.ROOM_LIGHTS], "room." + FirestoreProfileDataSource.ROOM_LIGHTS),
        // Mantar pano
        board = enumByNameOrNull(map[FirestoreProfileDataSource.ROOM_BOARD], "room." + FirestoreProfileDataSource.ROOM_BOARD)
    )
}

// Harita alanını okur. Alan yoksa null; harita değilse uyarı yazıp null döner.
private fun DocumentSnapshot.readMap(field: String): Map<*, *>? {
    // Ham değer, yoksa null
    val raw = get(field) ?: return null
    // Haritaysa olduğu gibi
    if (raw is Map<*, *>) return raw
    // Başka tür: uyar
    Log.w(TAG, "'$field' alanı harita değil ('$raw'), yok sayıldı")
    // Okunamadı
    return null
}

// Ham değeri enum değerine çevirir: kenar boşlukları silinir, büyük-küçük harf farkı önemsenmez.
// Değer yoksa sessizce null, var ama tanınmıyorsa Logcat'e uyarı yazıp null döner.
private inline fun <reified T : Enum<T>> enumByNameOrNull(value: Any?, field: String): T? {
    // Alan yoksa sessizce null (eksik yuvalar normaldir)
    if (value == null) return null
    // Metinse temizle, değilse eşleşme yok
    val cleaned = (value as? String)?.trim()
    // Temizlenmiş adla eşleşen değer (harf büyüklüğü önemsiz)
    val match = cleaned?.let { name -> enumValues<T>().firstOrNull { it.name.equals(name, ignoreCase = true) } }
    // Tanınmadıysa uyar
    if (match == null) Log.w(TAG, "'$field' alanındaki '$value' değeri tanınmadı, varsayılan kullanıldı")
    // Sonuç
    return match
}

// Ham değeri enum değerine çevirir, tanınmazsa verilen varsayılanı döndürür.
// warnIfMissing true ise alanın hiç olmaması da uyarı sayılır (zorunlu alanlar için).
private inline fun <reified T : Enum<T>> enumByName(
    // Ham değer
    value: Any?,
    // Tanınmazsa kullanılacak değer
    fallback: T,
    // Uyarıda görünecek alan adı
    field: String,
    // Alanın yokluğu da uyarı mı
    warnIfMissing: Boolean = false
): T {
    // Alan yoksa
    if (value == null) {
        // Zorunlu alansa uyar
        if (warnIfMissing) Log.w(TAG, "'$field' alanı yok, varsayılan ($fallback) kullanıldı")
        // Varsayılan
        return fallback
    }
    // Temizleyerek eşle, olmazsa varsayılan (uyarıyı enumByNameOrNull yazar)
    return enumByNameOrNull<T>(value, field) ?: fallback
}
