package com.rabis.yakamoz.core.room

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Path
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.rabis.yakamoz.domain.model.DayPeriod
import kotlinx.coroutines.delay
import java.time.LocalTime

// Odanın günün saatine göre ışığı
internal enum class RoomLight {
    // Sabah ve öğleden sonra: pencereden gün ışığı girer, lamba sönük
    DAY,
    // Akşam: pencereden turuncu ışık girer, lamba yanar
    EVENING,
    // Gece: oda kararır, lamba yanar ve sıcak ışığı odaya yayılır
    NIGHT;

    // Lamba yanıyor mu
    val lampOn: Boolean
        // Akşam ve gece yanar
        get() = this != DAY

    // Sınıfa ait yardımcılar
    companion object {
        // Saate göre ışığı seçer (selamlamadaki gün dilimleriyle aynı sınırlar)
        fun fromHour(hour: Int): RoomLight = when (DayPeriod.fromHour(hour)) {
            // Sabah
            DayPeriod.MORNING -> DAY
            // Öğleden sonra
            DayPeriod.AFTERNOON -> DAY
            // Akşam
            DayPeriod.EVENING -> EVENING
            // Gece
            DayPeriod.NIGHT -> NIGHT
            // Gece yarısından sonra
            DayPeriod.NIGHT_OWL -> NIGHT
        }
    }
}

// Odanın o anki ışığını verir. Ekran görünürken dakikada bir saate bakar, arka plandayken bakmaz.
// Değer sadece gün dilimi değişince değişir, bu yüzden oda günde birkaç kez yeniden kurulur.
@Composable
internal fun rememberRoomLight(): RoomLight {
    // O anki ışık
    var light by remember { mutableStateOf(RoomLight.fromHour(LocalTime.now().hour)) }
    // Ekranın yaşam döngüsü
    val lifecycleOwner = LocalLifecycleOwner.current
    // Ekran görünürken dakikada bir kontrol et
    LaunchedEffect(lifecycleOwner) {
        // Sadece ekran görünürken çalış
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            // Ekran görünür kaldığı sürece
            while (true) {
                // Saate göre ışığı güncelle (aynıysa ekran değişmez)
                light = RoomLight.fromHour(LocalTime.now().hour)
                // Bir dakika bekle
                delay(CHECK_INTERVAL_MILLIS)
            }
        }
    }
    // Işığı döndür
    return light
}

// Pencereden zemine düşen ışık lekesi (zeminde, masanın önünde)
internal fun buildSunPatch(p: IsoProjection): Path = p.quad(
    // Pencereye yakın sol köşe
    p.point(3.6f, 2.5f, FLOOR_LIGHT_Z),
    // Pencereye yakın sağ köşe
    p.point(7.4f, 2.5f, FLOOR_LIGHT_Z),
    // Uzak sağ köşe
    p.point(8.6f, 7.2f, FLOOR_LIGHT_Z),
    // Uzak sol köşe
    p.point(4.8f, 7.2f, FLOOR_LIGHT_Z)
)

// Odanın ekrandaki dış çizgisi. Gece karartması ve lamba ışığı bu şeklin dışına taşmasın diye kullanılır.
internal fun buildRoomSilhouette(p: IsoProjection): Path = Path().apply {
    // Duvar kalınlığı
    val t = WALL_THICKNESS
    // Sol duvarın ön üst köşesi
    val a = p.point(-t, ROOM_SIZE, WALL_HEIGHT)
    // Arka köşenin tepesi
    val b = p.point(-t, -t, WALL_HEIGHT)
    // Sağ duvarın ön üst köşesi
    val c = p.point(ROOM_SIZE, -t, WALL_HEIGHT)
    // Sağ duvarın ön alt köşesi
    val d = p.point(ROOM_SIZE, -t, -t)
    // Zeminin bize en yakın alt köşesi
    val e = p.point(ROOM_SIZE, ROOM_SIZE, -t)
    // Sol duvarın ön alt köşesi
    val g = p.point(-t, ROOM_SIZE, -t)
    // Başla
    moveTo(a.x, a.y)
    // Arka tepeye
    lineTo(b.x, b.y)
    // Sağ duvarın ucuna
    lineTo(c.x, c.y)
    // Aşağı
    lineTo(d.x, d.y)
    // Ön köşeye
    lineTo(e.x, e.y)
    // Sol alta
    lineTo(g.x, g.y)
    // Kapat
    close()
}

// Gün ışığının en parlak yerdeki saydamlığı
internal const val DAYLIGHT_ALPHA = 0.42f

// Akşam ışığının en parlak yerdeki saydamlığı
internal const val EVENING_LIGHT_ALPHA = 0.22f

// Gece odanın kararma miktarı
internal const val NIGHT_DIM_ALPHA = 0.22f

// Akşam odanın kararma miktarı
internal const val EVENING_DIM_ALPHA = 0.08f

// Lamba ışığının en parlak yerdeki saydamlığı (gece)
internal const val NIGHT_GLOW_ALPHA = 0.42f

// Lamba ışığının en parlak yerdeki saydamlığı (akşam)
internal const val EVENING_GLOW_ALPHA = 0.26f

// Gündüz odakta yanan lambanın ışık parlaklığı (gün ışığında daha az belirgin)
internal const val DAY_GLOW_ALPHA = 0.16f

// Lamba ışığının yayıldığı yarıçap (dünya birimi)
internal const val LAMP_GLOW_RADIUS = 6.5f

// Işık lekesinin zeminden yüksekliği (zemin çizgilerinin üstünde kalsın)
private const val FLOOR_LIGHT_Z = 0.01f

// Saat kontrolünün aralığı (milisaniye)
private const val CHECK_INTERVAL_MILLIS = 60_000L
