package com.rabis.yakamoz.core.ui.celebration

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.rabis.yakamoz.core.scene.TWO_PI
import com.rabis.yakamoz.core.scene.hash01
import com.rabis.yakamoz.core.theme.CelebrationPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// HAVA kutlaması: rüzgâr yayları merkez etrafında dönerek dışa doğru genişleyen bir girdap çizer,
// her yayın ucunda küçük parlak bir esinti noktası vardır.

// Rüzgâr yaylarının değerlerini doldurur
internal fun seedAirSwirl(
    // Doldurulacak dizi
    particles: Array<CelebrationParticle>,
    // Kaçıncı oynatma olduğu
    play: Int
) {
    // Her yay için
    for (index in 0 until GUST_COUNT) {
        // Sıradaki yay
        val gust = particles[index]
        // Başlangıç açısı: çember boyunca eşit dağılmış
        gust.angle = TWO_PI * index / GUST_COUNT + hash01(play, index * 13) * 0.4f
        // Başlangıç uzaklığı (dp)
        gust.rotation = 6f + 10f * hash01(play, index * 13 + 1)
        // Dönme hızı (radyan/saniye)
        gust.spin = 5f + 3f * hash01(play, index * 13 + 2)
        // Dışa doğru genişleme miktarı (dp)
        gust.speed = 60f + 50f * hash01(play, index * 13 + 3)
        // Yay uzunluğu (derece)
        gust.size = 20f + 20f * hash01(play, index * 13 + 4)
        // Renk sırası: ana ve ikinci renk sırayla
        gust.colorIndex = index % 2
    }
}

// Rüzgâr girdabını çizer
internal fun DrawScope.drawAirSwirl(
    // Rüzgâr yayları
    particles: Array<CelebrationParticle>,
    // Çıkış noktası
    origin: Offset,
    // İlerleme (0..1)
    progress: Float,
    // Elementin kutlama renkleri
    palette: CelebrationPalette,
    // Yay çizgisi (önceden oluşturulmuş)
    arcStroke: Stroke
) {
    // 1 dp kaç piksel
    val dpPx = 1.dp.toPx()
    // Geçen süre (saniye)
    val seconds = progress * AIR_SWIRL_SECONDS
    // Genişleme eğrisi
    val eased = easeOut(progress)
    // Yaylar giderek söner
    val alpha = 1f - progress * progress
    // Her yayı çiz
    for (index in 0 until GUST_COUNT) {
        // Sıradaki yay
        val gust = particles[index]
        // Şu anki açı (radyan): merkez etrafında döner
        val angle = gust.angle + gust.spin * seconds
        // Şu anki uzaklık (piksel): dışa doğru genişler
        val radius = (gust.rotation + gust.speed * eased) * dpPx
        // Açıyı dereceye çevir
        val angleDegrees = (angle * 180f / PI).toFloat()
        // Rüzgâr yayı: başı şu anki açıda, kuyruğu geride
        drawArc(
            // Renk
            color = palette.colorAt(gust.colorIndex),
            // Kuyruğun açısı
            startAngle = angleDegrees - gust.size,
            // Yayın uzunluğu
            sweepAngle = gust.size,
            // Merkeze çizgi çekme, sadece yay
            useCenter = false,
            // Yayı çevreleyen karenin sol üst köşesi
            topLeft = Offset(origin.x - radius, origin.y - radius),
            // Yayı çevreleyen karenin boyutu
            size = Size(radius * 2f, radius * 2f),
            // Saydamlık
            alpha = alpha,
            // Kalın, yuvarlak uçlu çizgi
            style = arcStroke
        )
        // Yayın başındaki parlak esinti noktası
        drawCircle(
            // Vurgu rengi
            color = palette.highlight,
            // Küçük nokta
            radius = HEAD_RADIUS_DP * dpPx,
            // Yayın başı
            center = Offset(origin.x + cos(angle) * radius, origin.y + sin(angle) * radius),
            // Saydamlık
            alpha = alpha
        )
    }
}

// Hava kutlamasının süresi (saniye)
internal const val AIR_SWIRL_SECONDS = 1.3f
// Rüzgâr yayı sayısı
private const val GUST_COUNT = 18
// Esinti noktasının yarıçapı (dp)
private const val HEAD_RADIUS_DP = 2f
