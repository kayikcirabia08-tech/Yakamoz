package com.rabis.yakamoz.core.ui.celebration

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset

// Kutlama efektinin kumandası. Ekran bu nesneyi tutar, kutlama zamanı gelince play() çağırır,
// CelebrationLayer da bu çağrıyı görüp efekti oynatır.
// Örnek: görev tamamlanınca celebration.play(origin = kutucuğunMerkezi)
@Stable
class CelebrationState {

    // Efektin çıkacağı nokta (CelebrationLayer'ın sol üst köşesine göre, piksel)
    var origin by mutableStateOf(Offset.Zero)
        // Sadece play() ile değişir
        private set

    // Kaç kez oynatıldığı. Her play() çağrısında artar, katman bu değişikliği izler.
    var playCount by mutableIntStateOf(0)
        // Sadece play() ile değişir
        private set

    // Kutlamayı verilen noktadan başlatır. Önceki kutlama sürüyorsa yarıda kesilip yenisi başlar.
    fun play(origin: Offset) {
        // Çıkış noktasını kaydet
        this.origin = origin
        // Sayacı artır, katman yeni bir oynatma olduğunu anlar
        playCount += 1
    }
}

// Ekran yeniden çizilse de aynı kalan bir kutlama kumandası oluşturur
@Composable
fun rememberCelebrationState(): CelebrationState =
    // Bir kez oluştur ve hatırla
    remember { CelebrationState() }
