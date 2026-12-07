package com.rabis.yakamoz.core.avatar

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

// Avatara dokununca oynayan tepki: avatar zıplar, başının üstünden küçük bir kalp çıkıp söner.
// Değerler 0'dan 1'e ilerler, 1 "bitti" demektir. Sadece çizim aşamasında okunur.
@Stable
internal class SpiritTapState {

    // Zıplamanın ilerlemesi (1: zıplamıyor)
    private val hop = Animatable(DONE)

    // Kalbin ilerlemesi (1: kalp görünmüyor)
    private val heart = Animatable(DONE)

    // Tepkiyi baştan oynatır
    fun play(
        // Animasyonların çalışacağı kapsam
        scope: CoroutineScope,
        // Animasyonlar açık mı (kapalıysa zıplama yok, kalp sadece belirip söner)
        animated: Boolean
    ) {
        // Animasyonlar açıksa zıpla
        if (animated) scope.launch {
            // Baştan başla
            hop.snapTo(0f)
            // Sona kadar ilerle
            hop.animateTo(DONE, tween(HOP_MILLIS, easing = LinearEasing))
        }
        // Kalbi göster
        scope.launch {
            // Baştan başla
            heart.snapTo(0f)
            // Sona kadar ilerle
            heart.animateTo(DONE, tween(HEART_MILLIS, easing = LinearEasing))
        }
    }

    // Zıplamanın o anki yüksekliği (0-1): yukarı çıkıp iner
    fun hopHeight(): Float {
        // İlerleme
        val p = hop.value
        // Bittiyse yerde
        if (p >= DONE) return 0f
        // Yarım sinüs: önce yükselir, sonra iner
        return sin(p * PI).toFloat()
    }

    // Kalbin ilerlemesi (0-1, 1 ise görünmez)
    fun heartProgress(): Float = heart.value
}

// Dokunma tepkisinin durumunu hatırlar
@Composable
internal fun rememberSpiritTapState(): SpiritTapState = remember { SpiritTapState() }

// Bitmiş animasyon değeri
private const val DONE = 1f

// Zıplamanın süresi (milisaniye)
private const val HOP_MILLIS = 520

// Kalbin görünme süresi (milisaniye)
private const val HEART_MILLIS = 1_200
