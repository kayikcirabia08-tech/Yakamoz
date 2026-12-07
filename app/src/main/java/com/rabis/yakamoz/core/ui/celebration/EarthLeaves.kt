package com.rabis.yakamoz.core.ui.celebration

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import com.rabis.yakamoz.core.scene.TWO_PI
import com.rabis.yakamoz.core.scene.hash01
import com.rabis.yakamoz.core.theme.CelebrationPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// TOPRAK kutlaması: yapraklar yukarı ve yanlara savrulur, dönerek ve sallanarak yavaşça düşer.

// Yaprakların değerlerini doldurur
internal fun seedEarthLeaves(
    // Doldurulacak dizi
    particles: Array<CelebrationParticle>,
    // Kaçıncı oynatma olduğu
    play: Int
) {
    // Her yaprak için
    for (index in 0 until LEAF_COUNT) {
        // Sıradaki yaprak
        val leaf = particles[index]
        // Yön: yukarı doğru geniş bir koni
        leaf.angle = (-PI / 2).toFloat() + (hash01(play, index * 11) - 0.5f) * CONE_WIDTH
        // İlk hız (dp/saniye)
        leaf.speed = 140f + 140f * hash01(play, index * 11 + 1)
        // Boy oranı
        leaf.size = 0.8f + 0.5f * hash01(play, index * 11 + 2)
        // Dönme hızı (derece/saniye), iki yöne de olabilir
        leaf.spin = (hash01(play, index * 11 + 3) - 0.5f) * MAX_SPIN * 2f
        // Başlangıç açısı (derece)
        leaf.rotation = hash01(play, index * 11 + 4) * 360f
        // Sallanma başlangıcı
        leaf.phase = hash01(play, index * 11 + 5) * TWO_PI
        // Renk sırası: üç renk sırayla
        leaf.colorIndex = index % 3
    }
}

// Yaprak savrulmasını çizer
internal fun DrawScope.drawEarthLeaves(
    // Yapraklar
    particles: Array<CelebrationParticle>,
    // Çıkış noktası
    origin: Offset,
    // İlerleme (0..1)
    progress: Float,
    // Elementin kutlama renkleri
    palette: CelebrationPalette,
    // Yaprak şekli (önceden oluşturulmuş)
    leafPath: Path
) {
    // 1 dp kaç piksel
    val dpPx = 1.dp.toPx()
    // Geçen süre (saniye)
    val seconds = progress * EARTH_LEAVES_SECONDS
    // Sonda yumuşakça sönme
    val alpha = fadeOutTail(progress)
    // Her yaprağı çiz
    for (index in 0 until LEAF_COUNT) {
        // Sıradaki yaprak
        val leaf = particles[index]
        // Sallanma: düştükçe sağa sola salınır
        val sway = sin(seconds * SWAY_SPEED + leaf.phase) * SWAY_DP * seconds
        // Yatay konum
        val x = origin.x + (cos(leaf.angle) * leaf.speed * seconds + sway) * dpPx
        // Dikey konum: savrulur, sonra hafif yerçekimiyle yavaşça düşer
        val y = origin.y + (sin(leaf.angle) * leaf.speed * seconds + 0.5f * GRAVITY_DP * seconds * seconds) * dpPx
        // Dönme açısı
        val rotation = leaf.rotation + leaf.spin * seconds
        // Yaprağı taşı, döndür, boyutlandır ve çiz (withTransform nesne oluşturmaz)
        withTransform({
            // Yaprağın konumuna taşı
            translate(left = x, top = y)
            // Kendi merkezi etrafında döndür
            rotate(degrees = rotation, pivot = Offset.Zero)
            // Kendi boyuna getir
            scale(scaleX = leaf.size, scaleY = leaf.size, pivot = Offset.Zero)
        }) {
            // Yaprak
            drawPath(path = leafPath, color = palette.colorAt(leaf.colorIndex), alpha = alpha)
        }
    }
}

// Toprak kutlamasının süresi (saniye)
internal const val EARTH_LEAVES_SECONDS = 1.4f
// Yaprak sayısı
private const val LEAF_COUNT = 9
// Savrulma konisinin genişliği (radyan, yaklaşık 160 derece)
private const val CONE_WIDTH = 2.8f
// En yüksek dönme hızı (derece/saniye)
private const val MAX_SPIN = 360f
// Yerçekimi (dp/saniye²), yapraklar hafif olduğu için düşük
private const val GRAVITY_DP = 380f
// Sallanma hızı (radyan/saniye)
private const val SWAY_SPEED = 7f
// Sallanma genişliği (dp/saniye)
private const val SWAY_DP = 14f
