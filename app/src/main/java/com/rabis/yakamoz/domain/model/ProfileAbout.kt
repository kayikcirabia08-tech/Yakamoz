package com.rabis.yakamoz.domain.model

// Ne için çalıştığını gösteren hazır etiketler. Firestore'a adıyla yazılır,
// liste firestore.rules içindeki studyTagIds() ile birebir aynı tutulmalıdır.
enum class StudyTag {
    // YKS
    YKS,
    // LGS
    LGS,
    // KPSS
    KPSS,
    // ALES
    ALES,
    // YDS
    YDS,
    // Üniversite
    UNIVERSITY,
    // Lise
    HIGH_SCHOOL,
    // Dil öğrenimi
    LANGUAGE,
    // Kişisel gelişim
    SELF_DEVELOPMENT
}

// Tercih edilen çalışma zamanı (kurallardaki listeyle aynı)
enum class StudyTime {
    // Sabahçı
    MORNING,
    // Öğlenci
    AFTERNOON,
    // Akşamcı
    EVENING,
    // Gece kuşu
    NIGHT
}

// Kendini tanıtma alanı. Kişiyi bulmaya yarayan bilgiler (okul, şehir, yaş) bilerek yoktur.
data class ProfileAbout(
    // "Hakkımda" yazısı (en fazla 150 karakter, link yok)
    val text: String = "",
    // Etiketler
    val tags: List<StudyTag> = emptyList(),
    // Çalışma zamanı (seçilmediyse null)
    val studyTime: StudyTime? = null
) {
    // Hiçbir şey doldurulmamış mı
    val isEmpty: Boolean
        // Üçü de boş
        get() = text.isBlank() && tags.isEmpty() && studyTime == null

    // Sınıfa ait yardımcılar
    companion object {
        // Boş alan
        val Empty = ProfileAbout()
    }
}

// "Hakkımda" yazısının kuralları (firestore.rules içindeki isValidAbout ile aynı)
object AboutRules {
    // En fazla karakter
    const val MAX_LENGTH = 150

    // Link sayılan kalıplar: http(s), www. ve yaygın alan adı uzantıları. Kurallardaki düzenli ifadeyle aynıdır.
    private val LINK = Regex(
        // Kalıp
        "(https?:|www[.]|[a-z0-9-]+[.](com|net|org|io|me|tr|co|app|xyz|gg|ly|info|biz|link|site)([^a-z0-9]|$))",
        // Büyük-küçük harf önemsiz, satır sonları da taranır
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )

    // Yazıda link var mı
    fun containsLink(text: String): Boolean = LINK.containsMatchIn(text)

    // Yazı kaydedilebilir mi
    fun isValid(text: String): Boolean = text.length <= MAX_LENGTH && !containsLink(text)
}
