package com.rabis.yakamoz.feature.focus

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.domain.model.AppTheme
import com.rabis.yakamoz.feature.home.TabEmptyState
import com.rabis.yakamoz.feature.home.UpcomingFeature
import com.rabis.yakamoz.feature.home.loopWave
import com.rabis.yakamoz.feature.home.rememberLoopProgress
import kotlin.math.cos
import kotlin.math.sin

// Odak sekmesi. Şimdilik ileride gelecek özellikleri anlatan boş durum ekranı.
@Composable
fun FocusScreen(
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Ortak boş durum ekranı
    TabEmptyState(
        // "Odak alanın hazırlanıyor"
        titleRes = R.string.focus_empty_title,
        // Açıklama
        bodyRes = R.string.focus_empty_body,
        // Gelecek özellikler
        upcoming = FocusUpcoming,
        // Nefes alan zamanlayıcı halkası
        illustration = { illustrationModifier -> BreathingTimerIllustration(modifier = illustrationModifier) },
        // Görünüm ayarları
        modifier = modifier
    )
}

// Odak sekmesinde "yakında" gösterilen özellikler
private val FocusUpcoming = listOf(
    // Pomodoro
    UpcomingFeature(R.string.focus_upcoming_pomodoro_title, R.string.focus_upcoming_pomodoro_body),
    // Puan ve seri
    UpcomingFeature(R.string.focus_upcoming_points_title, R.string.focus_upcoming_points_body),
    // Odak sesleri
    UpcomingFeature(R.string.focus_upcoming_sounds_title, R.string.focus_upcoming_sounds_body)
)

// Zamanlayıcı halkası çizimi. Halka nefes alır gibi yavaşça büyüyüp küçülür,
// ilerleme yayı da hafifçe uzayıp kısalır. Yayın ucunda vurgu renginde bir nokta vardır.
@Composable
private fun BreathingTimerIllustration(
    // Görünüm ayarları (boyut dışarıdan verilir)
    modifier: Modifier = Modifier
) {
    // Nefes döngüsünün ilerlemesi
    val progress = rememberLoopProgress(durationMillis = BREATH_LOOP_MILLIS)
    // Halkanın boş kısmının rengi
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    // İlerleme yayının ve üstteki düğmenin rengi
    val arcColor = MaterialTheme.colorScheme.primary
    // Halkanın içindeki dolgu rengi
    val innerColor = MaterialTheme.colorScheme.primaryContainer
    // Yayın ucundaki noktanın rengi
    val accentColor = YakamozTheme.extendedColors.accent
    // Çizim alanı
    Canvas(modifier = modifier) {
        // Döngünün o anki değeri (sadece çizim sırasında okunur)
        val t = progress.value
        // Nefes: boy %4 büyüyüp küçülür
        val breath = 1f + 0.04f * loopWave(t)
        // Halkanın yarıçapı (üstteki düğmeye yer kalsın diye alanın biraz altında)
        val radius = size.minDimension * 0.36f * breath
        // Halka kalınlığı
        val strokeWidth = radius * 0.16f
        // Halkanın merkezi, düğmeye yer açmak için biraz aşağıda
        val ringCenter = Offset(size.width / 2f, size.height / 2f + strokeWidth * 0.6f)
        // Halkanın içi
        drawCircle(color = innerColor, radius = radius * 0.62f, center = ringCenter)
        // Halkanın boş kısmı
        drawCircle(color = trackColor, radius = radius, center = ringCenter, style = Stroke(width = strokeWidth))
        // Yayın uzunluğu (derece): yavaşça 230 ile 290 arasında gidip gelir
        val sweep = 260f + 30f * loopWave(t, 0.25f)
        // İlerleme yayı, saatin 12 yönünden başlar
        drawArc(
            // Yay rengi
            color = arcColor,
            // Başlangıç açısı (en üst)
            startAngle = -90f,
            // Yay uzunluğu
            sweepAngle = sweep,
            // Merkeze çizgi çekme, sadece yay
            useCenter = false,
            // Yayı çevreleyen karenin sol üst köşesi
            topLeft = Offset(ringCenter.x - radius, ringCenter.y - radius),
            // Yayı çevreleyen karenin boyutu
            size = Size(radius * 2f, radius * 2f),
            // Yuvarlak uçlu kalın çizgi
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )
        // Yayın bittiği açı (radyan)
        val endAngle = Math.toRadians((-90f + sweep).toDouble())
        // Yayın ucundaki noktanın konumu
        val endPoint = Offset(
            // Yatay konum
            ringCenter.x + radius * cos(endAngle).toFloat(),
            // Dikey konum
            ringCenter.y + radius * sin(endAngle).toFloat()
        )
        // Uçtaki vurgu noktası
        drawCircle(color = accentColor, radius = strokeWidth * 0.75f, center = endPoint)
        // Kronometrenin üstündeki küçük düğme
        drawRoundRect(
            // Düğme rengi
            color = arcColor,
            // Düğmenin sol üst köşesi
            topLeft = Offset(ringCenter.x - strokeWidth * 0.7f, ringCenter.y - radius - strokeWidth * 2.1f),
            // Düğmenin boyutu
            size = Size(strokeWidth * 1.4f, strokeWidth * 1.1f),
            // Yuvarlak köşeler
            cornerRadius = CornerRadius(strokeWidth * 0.35f)
        )
    }
}

// Nefes döngüsünün süresi (milisaniye), sakin bir nefes temposu
private const val BREATH_LOOP_MILLIS = 6_000

// Android Studio önizlemesi
@Preview(showBackground = true)
@Composable
private fun FocusScreenPreview() {
    // Su temasıyla göster
    YakamozTheme(appTheme = AppTheme.WATER) {
        // Ekranı çiz
        FocusScreen()
    }
}
