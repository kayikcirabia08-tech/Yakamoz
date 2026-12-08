package com.rabis.yakamoz.domain.model

// Avatarın renk tonu. Gövde rengi elementin renginden gelir, ton bu rengi biraz kaydırır.
enum class AvatarTone {
    // Yumuşak, biraz soluk
    SOFT,
    // Parlak, canlı
    BRIGHT,
    // Koyu, derin
    DEEP,
    // Açık pastel
    PASTEL
}

// Avatarın göz stili
enum class AvatarEyes {
    // Yuvarlak gözler
    ROUND,
    // Büyük, ışıltılı gözler
    SPARKLE,
    // Gülen, kapalı kavis gözler (^ ^)
    HAPPY
}

// Avatarın yüz ifadesi (ağız)
enum class AvatarExpression {
    // Küçük gülümseme
    SMILE,
    // Kocaman gülüş
    GRIN,
    // Sakin, düz küçük ağız
    CALM
}

// Avatarın aksesuarı. Aksesuarlar puanla açılır (ton, göz ve ifade baştan açıktır).
enum class AvatarAccessory(override val cost: Long, override val isEmpty: Boolean = false) : Unlockable {
    // Aksesuar yok
    NONE(0L, isEmpty = true),
    // Başında küçük yaprak
    LEAF(400L),
    // Fiyonk
    BOW(1_000L),
    // Başının yanında yıldız
    STAR(2_500L),
    // Gözlük
    GLASSES(40L),
    // Kulaklık
    HEADPHONES(150L)
}

// Kullanıcının avatarı (elementinin küçük ruhu). Firestore'da sadece seçenek adlarıyla tutulur.
data class Avatar(
    // Renk tonu
    val tone: AvatarTone,
    // Göz stili
    val eyes: AvatarEyes,
    // Yüz ifadesi
    val expression: AvatarExpression,
    // Aksesuar
    val accessory: AvatarAccessory
) {
    // Sınıfa ait sabit değerler
    companion object {
        // Avatarı olmayan (eski) profillerde ve bozuk veride kullanılan varsayılan avatar
        val Default = Avatar(
            // Parlak ton
            tone = AvatarTone.BRIGHT,
            // Yuvarlak gözler
            eyes = AvatarEyes.ROUND,
            // Küçük gülümseme
            expression = AvatarExpression.SMILE,
            // Aksesuarsız
            accessory = AvatarAccessory.NONE
        )
    }

    // Kilitli bir aksesuar kayıtlıysa (ör. puan düştüyse veya eski rastgele avatar) aksesuarsız gösterilir
    fun resolve(points: Long): Avatar =
        // Aksesuar açıksa aynen, değilse aksesuarsız
        if (accessory.isUnlocked(points)) this else copy(accessory = AvatarAccessory.NONE)
}

// Avatarın o anki hali. Odada nasıl davranacağını belirler.
enum class AvatarMood {
    // Boşta: yavaşça nefes alır, ara sıra göz kırpar
    IDLE,
    // Çalışıyor (odak sayacı çalışırken): masasına dönüp kitabına bakar, daha güçlü parlar
    FOCUSING,
    // Dinleniyor (mola sayacı çalışırken): gözleri mutlu kapalı, hafifçe sallanır ve ara sıra gerinir
    RESTING
}
