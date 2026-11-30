package com.rabis.yakamoz.core.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Uygulamanın yazı stilleri. Burada tanımlanmayan stiller Material'ın varsayılanlarını kullanır.
val Typography = Typography(
    // Uzun gövde metinleri için kullanılan yazı stili
    bodyLarge = TextStyle(
        // Telefonun varsayılan yazı tipi
        fontFamily = FontFamily.Default,
        // Normal kalınlık
        fontWeight = FontWeight.Normal,
        // Yazı boyutu
        fontSize = 16.sp,
        // Satırlar arası yükseklik
        lineHeight = 24.sp,
        // Harfler arası boşluk
        letterSpacing = 0.5.sp
    )
)
