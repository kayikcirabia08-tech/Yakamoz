package com.rabis.yakamoz.core.ui.celebration

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.rabis.yakamoz.core.scene.hash01
import com.rabis.yakamoz.core.theme.CelebrationPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// SU kutlaması: damlalar yukarı doğru yay çizerek sıçrar ve yerçekimiyle düşer,
// çıkış noktasında su yüzeyi gibi genişleyen iki halka dalgası belirir.

// Damlaların değerlerini doldurur
internal fun seedWaterSplash(
    // Doldurulacak dizi
    particles: Array<CelebrationParticle>,
    // Kaçıncı oynatma olduğu
    play: Int
) {
    // Her damla için
    for (index in 0 until DROP_COUNT) {
        // Sıradaki damla
        val drop = particles[index]
        // Yön: yukarı doğru, iki yana açılan bir koni (dik yukarı -90 derecedir)
        drop.angle = (-PI / 2).toFloat() + (hash01(play, index * 5) - 0.5f) * CONE_WIDTH
        // İlk hız (dp/saniye)
        drop.speed = 170f + 160f * hash01(play, index * 5 + 1)
        // Yarıçap (dp)
        drop.size = 2.5f + 2.5f * hash01(play, index * 5 + 2)
        // Renk sırası: çoğu ana renk, bazıları ikinci renk
        drop.colorIndex = if (index % 3 == 0) 1 else 0
    }
}

// Damla sıçramasını çizer
internal fun DrawScope.drawWaterSplash(
    // Damlalar
    particles: Array<CelebrationParticle>,
    // Çıkış noktası
    origin: Offset,
    // İlerleme (0..1)
    progress: Float,
    // Elementin kutlama renkleri
    palette: CelebrationPalette,
    // Halka çizgisi (önceden oluşturulmuş)
    ringStroke: Stroke
) {
    // 1 dp kaç piksel
    val dpPx = 1.dp.toPx()
    // Geçen süre (saniye)
    val seconds = progress * WATER_SPLASH_SECONDS
    // Sonda yumuşakça sönme
    val alpha = fadeOutTail(progress)
    // İki halka dalgası, ikincisi biraz gecikmeli
    for (ring in 0 until RING_COUNT) {
        // Bu halkanın kendi ilerlemesi
        val local = (progress - ring * RING_DELAY) / (1f - RING_DELAY)
        // Henüz başlamadıysa veya bittiyse atla
        if (local < 0f || local > 1f) continue
        // Halkanın yarıçapı
        val radius = (RING_START_DP + RING_GROWTH_DP * easeOut(local)) * dpPx
        // Yatay genişliği tam, dikey yüksekliği yarı (su yüzeyindeki elips gibi)
        drawOval(
            // Renk
            color = palette.primary,
            // Elipsin sol üst köşesi
            topLeft = Offset(origin.x - radius, origin.y - radius * RING_FLATNESS / 2f),
            // Elipsin boyutu
            size = Size(radius * 2f, radius * RING_FLATNESS),
            // Genişledikçe söner
            alpha = (1f - local) * 0.8f,
            // Sadece çerçeve
            style = ringStroke
        )
    }
    // Her damlayı çiz
    for (index in 0 until DROP_COUNT) {
        // Sıradaki damla
        val drop = particles[index]
        // Yatay konum: sabit hızla yana gider
        val x = origin.x + cos(drop.angle) * drop.speed * seconds * dpPx
        // Dikey konum: yukarı fırlar, yerçekimiyle yavaşlayıp düşer
        val y = origin.y + (sin(drop.angle) * drop.speed * seconds + 0.5f * GRAVITY_DP * seconds * seconds) * dpPx
        // Damlanın merkezi
        val center = Offset(x, y)
        // Yarıçap (piksel)
        val radius = drop.size * dpPx
        // Damla
        drawCircle(color = palette.colorAt(drop.colorIndex), radius = radius, center = center, alpha = alpha)
        // Damladaki küçük parıltı (sol üstte)
        drawCircle(color = palette.highlight, radius = radius * 0.35f, center = Offset(x - radius * 0.3f, y - radius * 0.3f), alpha = alpha)
    }
}

// Su kutlamasının süresi (saniye)
internal const val WATER_SPLASH_SECONDS = 1.2f
// Damla sayısı
private const val DROP_COUNT = 14
// Sıçrama konisinin genişliği (radyan, yaklaşık 150 derece)
private const val CONE_WIDTH = 2.6f
// Yerçekimi (dp/saniye²)
private const val GRAVITY_DP = 900f
// Halka sayısı
private const val RING_COUNT = 2
// İkinci halkanın gecikmesi (ilerleme cinsinden)
private const val RING_DELAY = 0.15f
// Halkanın başlangıç yarıçapı (dp)
private const val RING_START_DP = 8f
// Halkanın büyüme miktarı (dp)
private const val RING_GROWTH_DP = 70f
// Halkanın yüksekliğinin genişliğine oranı
private const val RING_FLATNESS = 0.9f
