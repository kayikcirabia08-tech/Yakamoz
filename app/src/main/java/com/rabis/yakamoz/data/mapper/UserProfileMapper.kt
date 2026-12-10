package com.rabis.yakamoz.data.mapper

import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.rabis.yakamoz.data.remote.FirestoreProfileDataSource
import com.rabis.yakamoz.domain.model.Avatar
import com.rabis.yakamoz.domain.model.DeskSetup
import com.rabis.yakamoz.domain.model.Element
import com.rabis.yakamoz.domain.model.RoomSetup
import com.rabis.yakamoz.domain.model.Streak
import com.rabis.yakamoz.domain.model.UserProfile
import java.util.Locale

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
        ?.let(::normalizeFriendCode)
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
        streak = readStreak()
    )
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
private fun DocumentSnapshot.readAvatar(): Avatar {
    // Avatar haritası (yoksa varsayılan)
    val map = readMap(FirestoreProfileDataSource.FIELD_AVATAR) ?: return Avatar.Default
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
        lights = enumByNameOrNull(map[FirestoreProfileDataSource.ROOM_LIGHTS], "room." + FirestoreProfileDataSource.ROOM_LIGHTS)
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

// Arkadaşlık kodunu Firestore'daki biçime getirir: tireler ve boşluklar silinir, harfler büyütülür.
// Ör. " abc-def " -> "ABCDEF". Büyütme dile göre değil (Locale.ROOT) yapılır, "i" harfi "İ" olmaz.
private fun normalizeFriendCode(code: String): String =
    // Tire ve boşluk dışındaki karakterler, büyük harfle
    code.filterNot { it == '-' || it.isWhitespace() }.uppercase(Locale.ROOT)
