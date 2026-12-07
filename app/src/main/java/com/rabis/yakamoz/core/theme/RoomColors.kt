package com.rabis.yakamoz.core.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.rabis.yakamoz.domain.model.AppTheme

// Odadaki ışıkların renkleri. Odanın geri kalanı temanın Material renklerinden türetilir,
// ama lamba ışığı her temada sıcak olmalı, bu yüzden ayrı tutulur.
// Süsleme amaçlıdır, üzerinde yazı durmaz, kontrast kontrolü yapılmaz.
@Immutable
data class RoomLightPalette(
    // Gece yanan masa lambasının sıcak ışığı
    val lamp: Color,
    // Gündüz pencereden giren ışık
    val daylight: Color
)

// Ateş odası: kehribar lamba, akkor gün ışığı
internal val FireRoomLights = RoomLightPalette(
    lamp = Color(0xFFFFC46B), // kehribar lamba ışığı
    daylight = Color(0xFFFFE6B0) // akkor gün ışığı
)

// Toprak odası: bal rengi lamba, kağıt beyazı gün ışığı
internal val EarthRoomLights = RoomLightPalette(
    lamp = Color(0xFFFFC877), // bal rengi lamba ışığı
    daylight = Color(0xFFFFF1D6) // kağıt beyazı gün ışığı
)

// Su odası: yumuşak altın lamba, ay ışığı gibi soluk lavanta gün ışığı
internal val WaterRoomLights = RoomLightPalette(
    lamp = Color(0xFFFFD08A), // yumuşak altın lamba ışığı
    daylight = Color(0xFFE9E1FF) // soluk lavanta gün ışığı
)

// Hava Alacakaranlık odası: şeftali lamba, pembe gün ışığı
internal val AirDuskRoomLights = RoomLightPalette(
    lamp = Color(0xFFFFC58F), // şeftali lamba ışığı
    daylight = Color(0xFFFFD9C2) // pembe gün ışığı
)

// Hava Gökyüzü odası: güneş sarısı lamba, parlak gün ışığı
internal val AirSkyRoomLights = RoomLightPalette(
    lamp = Color(0xFFFFC14D), // güneş sarısı lamba ışığı
    daylight = Color(0xFFFFF6DA) // parlak gün ışığı
)

// Temanın oda ışık renklerini döndürür
val AppTheme.roomLights: RoomLightPalette
    // Temaya göre doğru renkleri seç
    get() = when (this) {
        // Ateş
        AppTheme.FIRE -> FireRoomLights
        // Toprak
        AppTheme.EARTH -> EarthRoomLights
        // Su
        AppTheme.WATER -> WaterRoomLights
        // Hava Alacakaranlık
        AppTheme.AIR_DUSK -> AirDuskRoomLights
        // Hava Gökyüzü
        AppTheme.AIR_SKY -> AirSkyRoomLights
    }
