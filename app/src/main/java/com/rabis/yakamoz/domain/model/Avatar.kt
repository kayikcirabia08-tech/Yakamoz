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

// Avatarın aksesuarı
enum class AvatarAccessory {
    // Aksesuar yok
    NONE,
    // Başında küçük yaprak
    LEAF,
    // Fiyonk
    BOW,
    // Başının yanında yıldız
    STAR,
    // Gözlük
    GLASSES,
    // Kulaklık
    HEADPHONES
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
}

// Avatarın o anki hali. Odada nasıl davranacağını belirler.
enum class AvatarMood {
    // Boşta: yavaşça nefes alır, ara sıra göz kırpar
    IDLE,
    // Çalışıyor (Pomodoro gelince kullanılacak): kitaba bakar, daha güçlü parlar
    FOCUSING
}
