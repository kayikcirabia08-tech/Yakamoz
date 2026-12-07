package com.rabis.yakamoz.feature.coach

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.tooling.preview.Preview
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.domain.model.AppTheme
import com.rabis.yakamoz.feature.home.TabEmptyState
import com.rabis.yakamoz.feature.home.UpcomingFeature
import com.rabis.yakamoz.feature.home.loopWave
import com.rabis.yakamoz.feature.home.rememberLoopProgress

// Koç sekmesi. Şimdilik ileride gelecek özellikleri anlatan boş durum ekranı.
@Composable
fun CoachScreen(
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Ortak boş durum ekranı
    TabEmptyState(
        // "Zaman koçun yolda"
        titleRes = R.string.coach_empty_title,
        // Açıklama
        bodyRes = R.string.coach_empty_body,
        // Gelecek özellikler
        upcoming = CoachUpcoming,
        // Yanıp sönen takımyıldız
        illustration = { illustrationModifier -> ConstellationIllustration(modifier = illustrationModifier) },
        // Görünüm ayarları
        modifier = modifier
    )
}

// Koç sekmesinde "yakında" gösterilen özellikler
private val CoachUpcoming = listOf(
    // Haftalık özet
    UpcomingFeature(R.string.coach_upcoming_summary_title, R.string.coach_upcoming_summary_body),
    // İstatistikler
    UpcomingFeature(R.string.coach_upcoming_stats_title, R.string.coach_upcoming_stats_body),
    // Akıllı öneriler
    UpcomingFeature(R.string.coach_upcoming_tips_title, R.string.coach_upcoming_tips_body)
)

// Takımyıldızdaki yıldızların konumu (alanın genişliğine ve yüksekliğine oranla, 0-1 arası)
private val StarPositions = listOf(
    // Sol alt
    Offset(0.12f, 0.68f),
    // Sol üst
    Offset(0.28f, 0.28f),
    // Orta (büyük parıltı)
    Offset(0.5f, 0.52f),
    // Sağ üst
    Offset(0.7f, 0.18f),
    // Sağ
    Offset(0.88f, 0.42f),
    // Sağ alt
    Offset(0.72f, 0.84f)
)

// Hangi yıldızların birbirine çizgiyle bağlanacağı (StarPositions içindeki sıralar)
private val StarLinks = listOf(0 to 1, 1 to 2, 2 to 3, 3 to 4, 2 to 5)

// Takımyıldız çizimi: ince çizgilerle bağlı yıldızlar sırayla yanıp söner,
// ortada vurgu renginde büyük bir parıltı yavaşça büyüyüp küçülür (yakamoz ışıklarına bir gönderme).
@Composable
private fun ConstellationIllustration(
    // Görünüm ayarları (boyut dışarıdan verilir)
    modifier: Modifier = Modifier
) {
    // Parıltı döngüsünün ilerlemesi
    val progress = rememberLoopProgress(durationMillis = TWINKLE_LOOP_MILLIS)
    // Bağlantı çizgilerinin rengi
    val linkColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
    // Küçük yıldızların rengi
    val starColor = MaterialTheme.colorScheme.primary
    // Ortadaki büyük parıltının rengi
    val sparkleColor = YakamozTheme.extendedColors.accent
    // Sağdaki küçük parıltının rengi
    val smallSparkleColor = MaterialTheme.colorScheme.tertiary
    // Çizim alanı
    Canvas(modifier = modifier) {
        // Döngünün o anki değeri (sadece çizim sırasında okunur)
        val t = progress.value
        // Takımyıldızın kaplayacağı genişlik (geniş ekranlarda fazla yayılmasın)
        val boxWidth = minOf(size.width, size.height * 1.7f)
        // Takımyıldızın sol kenarı (yatayda ortalamak için)
        val left = (size.width - boxWidth) / 2f
        // Oranlı konumları gerçek piksel konumlarına çevir
        val points = StarPositions.map { position -> Offset(left + position.x * boxWidth, position.y * size.height) }
        // Küçük ölçü birimi (çizgi kalınlığı ve yıldız boyu buna göre)
        val unit = size.minDimension * 0.02f
        // Yıldızları bağlayan ince çizgiler
        StarLinks.forEach { (from, to) ->
            // Çizgiyi çiz
            drawLine(color = linkColor, start = points[from], end = points[to], strokeWidth = unit * 0.5f, cap = StrokeCap.Round)
        }
        // Küçük yıldızlar (ortadaki ve sağdaki hariç, onlar parıltı olarak çizilir)
        points.forEachIndexed { index, point ->
            // Parıltı olarak çizilecek yıldızları atla
            if (index == CENTER_STAR || index == SIDE_STAR) return@forEachIndexed
            // Her yıldız farklı anda parlar: 0 ile 1 arası parlaklık
            val twinkle = (loopWave(t, index * 0.17f) + 1f) / 2f
            // Yıldızın etrafındaki hafif hale
            drawCircle(color = starColor.copy(alpha = 0.18f * twinkle), radius = unit * 3f, center = point)
            // Yıldızın kendisi
            drawCircle(color = starColor.copy(alpha = 0.55f + 0.45f * twinkle), radius = unit * (1f + 0.4f * twinkle), center = point)
        }
        // Ortadaki büyük parıltı yavaşça büyüyüp küçülür
        val centerScale = 1f + 0.12f * loopWave(t, 0.1f)
        // Büyük parıltıyı çiz
        drawSparkle(center = points[CENTER_STAR], radius = size.minDimension * 0.17f * centerScale, color = sparkleColor)
        // Sağdaki küçük parıltı, büyükle ters zamanda
        val sideScale = 1f + 0.15f * loopWave(t, 0.6f)
        // Küçük parıltıyı çiz
        drawSparkle(center = points[SIDE_STAR], radius = size.minDimension * 0.08f * sideScale, color = smallSparkleColor)
    }
}

// Dört köşeli parıltı (yıldız) şekli çizer. Kenarlar merkeze doğru içe kıvrılır.
private fun DrawScope.drawSparkle(
    // Parıltının merkezi
    center: Offset,
    // Merkezden uçlara uzaklık
    radius: Float,
    // Rengi
    color: Color
) {
    // Şeklin yolu
    val path = Path().apply {
        // Üst uç
        moveTo(center.x, center.y - radius)
        // Merkeze doğru kıvrılarak sağ uca
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        // Merkeze doğru kıvrılarak alt uca
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        // Merkeze doğru kıvrılarak sol uca
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        // Merkeze doğru kıvrılarak üst uca geri dön
        quadraticTo(center.x, center.y, center.x, center.y - radius)
        // Şekli kapat
        close()
    }
    // Şekli doldurarak çiz
    drawPath(path = path, color = color)
}

// Büyük parıltının StarPositions içindeki sırası
private const val CENTER_STAR = 2

// Küçük parıltının StarPositions içindeki sırası
private const val SIDE_STAR = 4

// Parıltı döngüsünün süresi (milisaniye)
private const val TWINKLE_LOOP_MILLIS = 5_000

// Android Studio önizlemesi
@Preview(showBackground = true)
@Composable
private fun CoachScreenPreview() {
    // Hava Alacakaranlık temasıyla göster
    YakamozTheme(appTheme = AppTheme.AIR_DUSK) {
        // Ekranı çiz
        CoachScreen()
    }
}
