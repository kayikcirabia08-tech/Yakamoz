package com.rabis.yakamoz.core.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// Uygulamanın köşe yuvarlaklıkları.
// Material bileşenleri bunları otomatik kullanır. Örneğin Card varsayılan olarak "medium" şeklini alır.
// Ekranlarda MaterialTheme.shapes.large şeklinde erişilir.
val YakamozShapes = Shapes(
    // Çok küçük ögeler (etiket, küçük rozet)
    extraSmall = RoundedCornerShape(8.dp),
    // Küçük ögeler (çip, küçük buton)
    small = RoundedCornerShape(12.dp),
    // Standart bento kart
    medium = RoundedCornerShape(16.dp),
    // Büyük bento kart
    large = RoundedCornerShape(20.dp),
    // Alt sayfa (bottom sheet) ve diyalog gibi geniş yüzeyler
    extraLarge = RoundedCornerShape(28.dp)
)
