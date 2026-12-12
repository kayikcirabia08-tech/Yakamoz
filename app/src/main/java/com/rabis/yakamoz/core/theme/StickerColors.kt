package com.rabis.yakamoz.core.theme

import androidx.compose.ui.graphics.Color

// Unvan çıkartmalarının renkleri. Çıkartmalar temadan bağımsızdır: her temada aynı görünür,
// çünkü kalın beyaz kenarları onları her zeminden ayırır.
// Süsleme amaçlıdır, üzerinde yazı durmaz, bu yüzden kontrast betiği bu dosyayı kontrol etmez.
internal object StickerColors {
    // Çıkartmanın kalın kenarı
    val border = Color(0xFFFFFFFF)
    // Gözlerin beyazı
    val eyeWhite = Color(0xFFFFFFFF)
    // Göz bebeği ve ağız
    val ink = Color(0xFF2B2233)
    // Yanak pembesi
    val blush = Color(0xFFFF9EB1)

    // Sıradan çerçevenin zemini ve kenarı
    val commonDisc = Color(0xFFE6F2E8)
    val commonEdge = Color(0xFFB7D3BE)
    // Nadir çerçevenin zemini ve kenarı
    val rareDisc = Color(0xFFE3E9FF)
    val rareEdge = Color(0xFF9DAEF0)
    // Nadir çerçevedeki parıltı
    val rareShine = Color(0xFFFFFFFF)
    // Efsanevi çerçevenin zemini ve kenarı
    val legendaryDisc = Color(0xFFFFF1CF)
    val legendaryEdge = Color(0xFFF2C14E)
    // Efsanevi halenin ışınları ve ışıltıları
    val legendaryHalo = Color(0xFFFFD66B)
    val legendarySparkle = Color(0xFFFFF7DD)

    // Gizli ve kazanılmamış unvanın silueti
    val silhouetteDisc = Color(0xFFDADADF)
    val silhouetteEdge = Color(0xFFB9B9C2)
    val silhouetteFill = Color(0xFF9C9CA8)
    val silhouetteBorder = Color(0xFFF1F1F4)

    // Kahverengiler (karınca, baykuş, ayı, çınar gövdesi)
    val brownDark = Color(0xFF5A3A2A)
    val brown = Color(0xFF8B5A3C)
    val brownLight = Color(0xFFC99A6E)
    val cream = Color(0xFFF6E3C1)
    // Yeşiller (kaplumbağa, çınar)
    val greenDark = Color(0xFF3F8A4E)
    val green = Color(0xFF63B36B)
    val greenLight = Color(0xFFA6DB8C)
    // Ateş tonları (anka, ateşböceği)
    val flameRed = Color(0xFFF2553D)
    val flameOrange = Color(0xFFFF9A3C)
    val flameYellow = Color(0xFFFFD34E)
    val glow = Color(0xFFFFF29A)
    // Gökyüzü ve su tonları (dalgıç, tan kuşu, yılbaşı kuşu)
    val blue = Color(0xFF4A8FE7)
    val blueLight = Color(0xFFA9D8FF)
    val teal = Color(0xFF3CB8B0)
    val skin = Color(0xFFFFD2B0)
    // Mor ve pembe tonları (örümcek, yılbaşı şapkası, tan kuşu)
    val purple = Color(0xFF7B5EC6)
    val purpleDark = Color(0xFF4E3A8C)
    val pink = Color(0xFFFF7FAF)
    val web = Color(0xFFB7B3C9)
    // Kitap kapakları
    val bookRed = Color(0xFFE5534B)
    val bookBlue = Color(0xFF4D7CE8)
    val bookYellow = Color(0xFFF3B93A)
    val paper = Color(0xFFFFF8EA)
    // Taş ve kum saati (sabır taşı)
    val stone = Color(0xFFA9A3B8)
    val stoneLight = Color(0xFFC9C3D6)
    val glass = Color(0xFFDDF3FF)
    val sand = Color(0xFFF0C267)
    // Turta (pi)
    val crust = Color(0xFFE2A85E)
    val filling = Color(0xFFC8434E)
    // Konfeti
    val confettiA = Color(0xFF55C2FF)
    val confettiB = Color(0xFFFFC93C)
    val confettiC = Color(0xFF7ED957)
}
