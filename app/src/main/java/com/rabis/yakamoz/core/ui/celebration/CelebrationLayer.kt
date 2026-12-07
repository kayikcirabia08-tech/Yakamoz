package com.rabis.yakamoz.core.ui.celebration

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.rabis.yakamoz.core.scene.buildLeafPath
import com.rabis.yakamoz.core.theme.CelebrationPalette
import com.rabis.yakamoz.core.theme.celebrationColors
import com.rabis.yakamoz.core.util.rememberAnimationsEnabled
import com.rabis.yakamoz.domain.model.Element

// Görev tamamlama kutlamasını çizen katman. Ekranın en üstüne, kutlamanın taşabileceği alanı kaplayacak şekilde konur.
// Dokunmaları engellemez, altındaki butonlar çalışmaya devam eder.
// Efekt kullanıcının elementine göre değişir: Ateş kıvılcım patlaması, Su damla sıçraması,
// Toprak yaprak savrulması, Hava rüzgâr girdabı.
// Pil için: sadece oynarken (1-1.5 saniye) kare kare çizilir, bitince hiçbir döngü kalmaz.
// Parçacıklar önceden ayrılmış bir dizide tutulur, her oynatmada sadece değerleri güncellenir.
// Kutlamada hafif bir titreşim olur. Titreşim telefonun "dokunma titreşimi" ayarına uyar,
// ayar kapalıysa titremez. Telefonda animasyonlar kapalıysa sadece titreşim olur, efekt çizilmez.
@Composable
fun CelebrationLayer(
    // Kutlamanın kumandası (play() çağrıldığında efekt oynar)
    state: CelebrationState,
    // Kullanıcının elementi (hangi efektin oynayacağını belirler)
    element: Element,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Elementin kutlama renkleri
    val palette = element.celebrationColors
    // Telefonda animasyonlar açık mı
    val animationsEnabled = rememberAnimationsEnabled()
    // Titreşim (telefonun dokunma titreşimi ayarına uyar)
    val haptic = LocalHapticFeedback.current
    // Parçacık dizisi bir kez ayrılır, her oynatmada yeniden doldurulur
    val particles = remember { Array(MAX_PARTICLES) { CelebrationParticle() } }
    // Efektin ilerlemesi (0..1). Oynamıyorken IDLE (negatif) değerdedir.
    val progress = remember { mutableFloatStateOf(IDLE) }
    // Oynatma sırasında element değişirse en güncelini kullan
    val currentElement by rememberUpdatedState(element)
    // Her yeni play() çağrısında efekti baştan oynat
    LaunchedEffect(state.playCount) {
        // Henüz hiç oynatılmadıysa bir şey yapma
        if (state.playCount == 0) return@LaunchedEffect
        // Hafif onay titreşimi
        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
        // Animasyonlar kapalıysa efekt çizilmez
        if (!animationsEnabled) return@LaunchedEffect
        // Oynatılacak element
        val playElement = currentElement
        // Parçacıkları bu oynatmaya özel değerlerle doldur (her seferinde biraz farklı görünür)
        seedParticles(particles, playElement, state.playCount)
        // Efektin süresi (nanosaniye)
        val durationNanos = (playElement.durationSeconds * NANOS_PER_SECOND).toLong()
        // İlk karenin zamanı
        val startNanos = withFrameNanos { it }
        // Süre dolana kadar her karede ilerlemeyi güncelle
        do {
            // Bu karenin zamanı
            val now = withFrameNanos { it }
            // İlerleme (0..1), sadece yeniden çizimi tetikler
            progress.floatValue = ((now - startNanos).toFloat() / durationNanos).coerceAtMost(1f)
        } while (progress.floatValue < 1f)
        // Efekt bitti, katman boş kalsın
        progress.floatValue = IDLE
    }
    // Efekti çizen boş alan
    Spacer(
        // Çizim ayarları
        modifier = modifier
            // Verilen alanı kapla
            .fillMaxSize()
            // Şekiller sadece boyut değişince oluşturulur
            .drawWithCache {
                // Yaprak şekli (Toprak efekti için)
                val leafPath = Path().also { path -> buildLeafPath(path, LEAF_LENGTH.toPx()) }
                // Rüzgâr yayları için kalın çizgi (Hava efekti için)
                val arcStroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                // Su halkası için ince çizgi (Su efekti için)
                val ringStroke = Stroke(width = 2.dp.toPx())
                // Her karede çalışan çizim
                onDrawBehind {
                    // Güncel ilerleme (sadece burada okunur)
                    val p = progress.floatValue
                    // Oynamıyorsa hiçbir şey çizme
                    if (p < 0f) return@onDrawBehind
                    // Efektin çıkış noktası
                    val origin = state.origin
                    // Elemente göre efekti çiz
                    when (currentElement) {
                        // Ateş: kıvılcım patlaması
                        Element.FIRE -> drawFireBurst(particles, origin, p, palette)
                        // Su: damla sıçraması
                        Element.WATER -> drawWaterSplash(particles, origin, p, palette, ringStroke)
                        // Toprak: yaprak savrulması
                        Element.EARTH -> drawEarthLeaves(particles, origin, p, palette, leafPath)
                        // Hava: rüzgâr girdabı
                        Element.AIR -> drawAirSwirl(particles, origin, p, palette, arcStroke)
                    }
                }
            }
    )
}

// Tek bir kutlama parçacığı. Değerleri her oynatmada yeniden yazılır (yeni nesne oluşmaz).
// Hız ve boyutlar dp cinsindendir, çizerken piksele çevrilir.
internal class CelebrationParticle {
    // Çıkış yönü (radyan)
    var angle = 0f
    // Hızı (dp/saniye) veya yayılma miktarı (dp)
    var speed = 0f
    // Boyutu (dp veya boy oranı)
    var size = 0f
    // Dönme hızı (derece/saniye veya radyan/saniye)
    var spin = 0f
    // Başlangıç dönme açısı (derece) veya başlangıç uzaklığı (dp)
    var rotation = 0f
    // Salınma için başlangıç açısı
    var phase = 0f
    // Hangi renkte çizileceği (0 ana, 1 ikinci, 2 vurgu)
    var colorIndex = 0
}

// Parçacıkları elemente uygun değerlerle doldurur
private fun seedParticles(
    // Doldurulacak dizi
    particles: Array<CelebrationParticle>,
    // Oynatılan element
    element: Element,
    // Kaçıncı oynatma olduğu (her oynatmada biraz farklı desen için)
    play: Int
) {
    // Elemente göre doldur
    when (element) {
        // Ateş
        Element.FIRE -> seedFireBurst(particles, play)
        // Su
        Element.WATER -> seedWaterSplash(particles, play)
        // Toprak
        Element.EARTH -> seedEarthLeaves(particles, play)
        // Hava
        Element.AIR -> seedAirSwirl(particles, play)
    }
}

// Elementin efekt süresi (saniye)
private val Element.durationSeconds: Float
    // Elemente göre süre
    get() = when (this) {
        // Kıvılcımlar hızlı söner
        Element.FIRE -> FIRE_BURST_SECONDS
        // Damlalar düşene kadar
        Element.WATER -> WATER_SPLASH_SECONDS
        // Yapraklar yavaş düşer
        Element.EARTH -> EARTH_LEAVES_SECONDS
        // Girdap
        Element.AIR -> AIR_SWIRL_SECONDS
    }

// Parçacığın renk sırasına göre kutlama rengini verir
internal fun CelebrationPalette.colorAt(index: Int): Color =
    // Sıraya göre renk seç
    when (index) {
        // Ana renk
        0 -> primary
        // İkinci renk
        1 -> secondary
        // Vurgu rengi
        else -> highlight
    }

// Hızlı başlayıp yavaşlayarak duran hareket eğrisi (0..1 girer, 0..1 çıkar)
internal fun easeOut(progress: Float): Float {
    // Kalan yol
    val remaining = 1f - progress
    // Kalan yolun küpünü 1'den çıkar
    return 1f - remaining * remaining * remaining
}

// Efektin son bölümünde yumuşakça sönme (son %30'da 1'den 0'a iner)
internal fun fadeOutTail(progress: Float): Float =
    // Son bölüme girene kadar tam görünür
    if (progress < FADE_START) 1f else (1f - progress) / (1f - FADE_START)

// Sönmenin başladığı ilerleme
private const val FADE_START = 0.7f

// Dizideki en fazla parçacık sayısı (tüm efektlerin en kalabalığına yeter)
internal const val MAX_PARTICLES = 24

// Efekt oynamıyorken ilerlemenin değeri
private const val IDLE = -1f

// Saniyedeki nanosaniye
private const val NANOS_PER_SECOND = 1_000_000_000f

// Toprak efektindeki yaprağın uzunluğu
private val LEAF_LENGTH = 14.dp
