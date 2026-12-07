package com.rabis.yakamoz.core.ui.celebration

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.rabis.yakamoz.core.scene.TWO_PI
import com.rabis.yakamoz.core.scene.hash01
import com.rabis.yakamoz.core.theme.CelebrationPalette
import kotlin.math.cos
import kotlin.math.sin

// ATEŞ kutlaması: merkezde kısa bir parlama, ardından her yöne fırlayan, yavaşlayarak sönen kıvılcımlar.
// Kıvılcımlar hareket yönünde kısa çizgiler (iz) olarak çizilir, sonda hafifçe aşağı düşer.

// Kıvılcımların değerlerini doldurur
internal fun seedFireBurst(
    // Doldurulacak dizi
    particles: Array<CelebrationParticle>,
    // Kaçıncı oynatma olduğu
    play: Int
) {
    // Her kıvılcım için
    for (index in 0 until SPARK_COUNT) {
        // Sıradaki kıvılcım
        val spark = particles[index]
        // Yön: çember boyunca eşit dağılmış, biraz rastgele sapmalı
        spark.angle = TWO_PI * index / SPARK_COUNT + (hash01(play, index * 7) - 0.5f) * 0.5f
        // Hız (dp/saniye)
        spark.speed = 160f + 240f * hash01(play, index * 7 + 1)
        // Kalınlık (dp)
        spark.size = 1.5f + 1.5f * hash01(play, index * 7 + 2)
        // Renk sırası
        spark.colorIndex = index % 3
    }
}

// Kıvılcım patlamasını çizer
internal fun DrawScope.drawFireBurst(
    // Kıvılcımlar
    particles: Array<CelebrationParticle>,
    // Çıkış noktası
    origin: Offset,
    // İlerleme (0..1)
    progress: Float,
    // Elementin kutlama renkleri
    palette: CelebrationPalette
) {
    // 1 dp kaç piksel
    val dpPx = 1.dp.toPx()
    // Yavaşlayan hareket eğrisi
    val eased = easeOut(progress)
    // Kıvılcımlar sona doğru hızla söner
    val alpha = 1f - progress * progress
    // Başlangıçtaki parlama (ilk %35'te)
    if (progress < FLASH_END) {
        // Parlamanın kendi ilerlemesi
        val flash = progress / FLASH_END
        // Büyüyüp sönen parlak daire
        drawCircle(color = palette.highlight, radius = FLASH_RADIUS_DP * dpPx * flash, center = origin, alpha = (1f - flash) * 0.7f)
    }
    // Merkezden yayılan sıcak hale
    drawCircle(color = palette.primary, radius = HALO_RADIUS_DP * dpPx * eased, center = origin, alpha = (1f - progress) * 0.25f)
    // Her kıvılcımı çiz
    for (index in 0 until SPARK_COUNT) {
        // Sıradaki kıvılcım
        val spark = particles[index]
        // Yön (yatay)
        val dirX = cos(spark.angle)
        // Yön (dikey)
        val dirY = sin(spark.angle)
        // Merkezden uzaklık (piksel)
        val distance = spark.speed * FIRE_BURST_SECONDS * TRAVEL_SHARE * eased * dpPx
        // Sona doğru hafifçe aşağı düşme
        val drop = DROP_DP * progress * progress * dpPx
        // Kıvılcımın başı
        val head = Offset(origin.x + dirX * distance, origin.y + dirY * distance + drop)
        // İzin uzunluğu: başta uzun, yavaşladıkça kısalır
        val trail = spark.size * dpPx * (1f + TRAIL_SCALE * (1f - progress))
        // Kıvılcım izi
        drawLine(
            // Renk
            color = palette.colorAt(spark.colorIndex),
            // Baş
            start = head,
            // İzin ucu (geldiği yöne doğru)
            end = Offset(head.x - dirX * trail, head.y - dirY * trail),
            // Kalınlık
            strokeWidth = spark.size * dpPx,
            // Yuvarlak uçlar
            cap = StrokeCap.Round,
            // Saydamlık
            alpha = alpha
        )
    }
}

// Ateş kutlamasının süresi (saniye)
internal const val FIRE_BURST_SECONDS = 1f
// Kıvılcım sayısı
private const val SPARK_COUNT = 22
// Hızın ne kadarının yola dönüştüğü (kıvılcımlar ekrandan taşmasın)
private const val TRAVEL_SHARE = 0.55f
// Sondaki düşme miktarı (dp)
private const val DROP_DP = 50f
// İz uzunluğunun kalınlığa oranı (başlangıçta)
private const val TRAIL_SCALE = 5f
// Parlamanın bittiği ilerleme
private const val FLASH_END = 0.35f
// Parlamanın en büyük yarıçapı (dp)
private const val FLASH_RADIUS_DP = 28f
// Sıcak halenin en büyük yarıçapı (dp)
private const val HALO_RADIUS_DP = 44f
