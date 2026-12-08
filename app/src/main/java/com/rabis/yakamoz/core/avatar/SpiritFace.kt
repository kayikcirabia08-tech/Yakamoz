package com.rabis.yakamoz.core.avatar

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import com.rabis.yakamoz.core.theme.SpiritCheekColor
import com.rabis.yakamoz.core.theme.SpiritEyeColor
import com.rabis.yakamoz.core.theme.SpiritEyeHighlight
import com.rabis.yakamoz.domain.model.AvatarExpression
import com.rabis.yakamoz.domain.model.AvatarEyes

// Yüzün çizgi şekilleri. Boyut değişince bir kez oluşturulur, her karede yeniden oluşturulmaz.
internal class FacePaths(f: BodyFrame) {

    // Küçük gülümseme
    val smile = Path().apply {
        // Sol uç
        moveTo(f.x(0.44f), f.y(0.775f))
        // Aşağı kıvrılıp sağ uca
        quadraticTo(f.x(0.50f), f.y(0.835f), f.x(0.56f), f.y(0.775f))
    }

    // Kocaman gülüş (dolu yarım ay)
    val grin = Path().apply {
        // Sol üst köşe
        moveTo(f.x(0.43f), f.y(0.77f))
        // Üst kenar
        lineTo(f.x(0.57f), f.y(0.77f))
        // Sağdan alta kıvrıl
        cubicTo(f.x(0.57f), f.y(0.84f), f.x(0.53f), f.y(0.87f), f.x(0.50f), f.y(0.87f))
        // Alttan sola kıvrıl
        cubicTo(f.x(0.47f), f.y(0.87f), f.x(0.43f), f.y(0.84f), f.x(0.43f), f.y(0.77f))
        // Şekli kapat
        close()
    }

    // Sakin, neredeyse düz küçük ağız
    val calm = Path().apply {
        // Sol uç
        moveTo(f.x(0.465f), f.y(0.80f))
        // Hafifçe kıvrılıp sağ uca
        quadraticTo(f.x(0.50f), f.y(0.815f), f.x(0.535f), f.y(0.80f))
    }

    // Gülen kapalı gözler (^ ^)
    val happyEyes = Path().apply {
        // İki göz için
        for (cx in listOf(EYE_LEFT_X, EYE_RIGHT_X)) {
            // Sol uç
            moveTo(f.x(cx - 0.055f), f.y(EYE_Y + 0.012f))
            // Yukarı kavis ve sağ uç
            quadraticTo(f.x(cx), f.y(EYE_Y - 0.05f), f.x(cx + 0.055f), f.y(EYE_Y + 0.012f))
        }
    }

    // Ağız ve kapalı göz çizgilerinin kalınlığı
    val stroke = Stroke(width = f.len(0.028f), cap = StrokeCap.Round, join = StrokeJoin.Round)
}

// Ruhun yüzünü çizer: yanaklar, gözler ve ağız
internal fun DrawScope.drawSpiritFace(
    // Ruhun karesi
    f: BodyFrame,
    // Hazır yüz şekilleri
    paths: FacePaths,
    // Göz stili
    eyes: AvatarEyes,
    // İfade
    expression: AvatarExpression,
    // Gözlerin açıklığı (1 tam açık, 0'a yakın kapalı; göz kırpma için)
    openness: Float,
    // Gözlerin aşağı bakma miktarı (birim; çalışırken kitaba bakar)
    lookDown: Float,
    // Yüzün yana dönme miktarı (birim; çalışırken masaya döner)
    lookSide: Float = 0f,
    // Gözler mutlu kapalı mı (dinlenirken)
    eyesClosed: Boolean = false
) {
    // Yüzün tamamını yana kaydır (baş dönmüş gibi görünür)
    translate(left = f.len(lookSide)) {
        // Yüzün kendisi
        drawFaceParts(f, paths, eyes, expression, openness, lookDown, eyesClosed)
    }
}

// Yüzün parçaları: yanaklar, gözler ve ağız
private fun DrawScope.drawFaceParts(
    // Ruhun karesi
    f: BodyFrame,
    // Hazır yüz şekilleri
    paths: FacePaths,
    // Göz stili
    eyes: AvatarEyes,
    // İfade
    expression: AvatarExpression,
    // Gözlerin açıklığı
    openness: Float,
    // Aşağı bakma
    lookDown: Float,
    // Gözler mutlu kapalı mı
    eyesClosed: Boolean
) {
    // Sol yanak
    drawOval(SpiritCheekColor, topLeft = f.at(0.195f, 0.73f), size = Size(f.len(0.11f), f.len(0.07f)), alpha = CHEEK_ALPHA)
    // Sağ yanak
    drawOval(SpiritCheekColor, topLeft = f.at(0.695f, 0.73f), size = Size(f.len(0.11f), f.len(0.07f)), alpha = CHEEK_ALPHA)
    // Gözler (kapalıysa stilden bağımsız mutlu kapalı göz)
    when (if (eyesClosed) AvatarEyes.HAPPY else eyes) {
        // Yuvarlak gözler
        AvatarEyes.ROUND -> {
            // Sol göz
            drawOpenEye(f, EYE_LEFT_X, ROUND_EYE_RADIUS, ROUND_EYE_RADIUS, openness, lookDown, sparkle = false)
            // Sağ göz
            drawOpenEye(f, EYE_RIGHT_X, ROUND_EYE_RADIUS, ROUND_EYE_RADIUS, openness, lookDown, sparkle = false)
        }
        // Işıltılı büyük gözler
        AvatarEyes.SPARKLE -> {
            // Sol göz
            drawOpenEye(f, EYE_LEFT_X, SPARKLE_EYE_RX, SPARKLE_EYE_RY, openness, lookDown, sparkle = true)
            // Sağ göz
            drawOpenEye(f, EYE_RIGHT_X, SPARKLE_EYE_RX, SPARKLE_EYE_RY, openness, lookDown, sparkle = true)
        }
        // Gülen kapalı gözler (göz kırpmaya gerek yok)
        AvatarEyes.HAPPY -> drawPath(paths.happyEyes, SpiritEyeColor, style = paths.stroke)
    }
    // Ağız
    when (expression) {
        // Küçük gülümseme
        AvatarExpression.SMILE -> drawPath(paths.smile, SpiritEyeColor, style = paths.stroke)
        // Kocaman gülüş
        AvatarExpression.GRIN -> drawPath(paths.grin, SpiritEyeColor)
        // Sakin ağız
        AvatarExpression.CALM -> drawPath(paths.calm, SpiritEyeColor, style = paths.stroke)
    }
}

// Açık bir göz çizer: koyu göz bebeği ve üstünde parlama noktası
private fun DrawScope.drawOpenEye(
    // Ruhun karesi
    f: BodyFrame,
    // Gözün yatay merkezi (birim)
    centerX: Float,
    // Yatay yarıçap (birim)
    radiusX: Float,
    // Dikey yarıçap (birim)
    radiusY: Float,
    // Göz açıklığı (0-1)
    openness: Float,
    // Aşağı bakma (birim)
    lookDown: Float,
    // İkinci küçük parlama da çizilsin mi
    sparkle: Boolean
) {
    // Piksel cinsinden yatay yarıçap
    val rx = f.len(radiusX)
    // Piksel cinsinden dikey yarıçap (göz kırparken küçülür)
    val ry = f.len(radiusY) * openness.coerceAtLeast(MIN_EYE_OPENNESS)
    // Gözün merkezi
    val center = f.at(centerX, EYE_Y + lookDown)
    // Göz bebeği
    drawOval(SpiritEyeColor, topLeft = Offset(center.x - rx, center.y - ry), size = Size(rx * 2f, ry * 2f))
    // Göz yarı kapalıysa parlama çizme
    if (openness < HIGHLIGHT_MIN_OPENNESS) return
    // Büyük parlama noktası (sol üstte)
    drawCircle(SpiritEyeHighlight, radius = rx * 0.38f, center = Offset(center.x - rx * 0.32f, center.y - ry * 0.38f))
    // Işıltılı gözlerde ikinci küçük parlama (sağ altta)
    if (sparkle) drawCircle(SpiritEyeHighlight, radius = rx * 0.18f, center = Offset(center.x + rx * 0.34f, center.y + ry * 0.32f))
}

// Gözlerin dikey konumu (birim)
internal const val EYE_Y = 0.66f

// Sol gözün yatay konumu (birim)
internal const val EYE_LEFT_X = 0.37f

// Sağ gözün yatay konumu (birim)
internal const val EYE_RIGHT_X = 0.63f

// Yuvarlak gözün yarıçapı (birim)
private const val ROUND_EYE_RADIUS = 0.06f

// Işıltılı gözün yatay yarıçapı (birim)
private const val SPARKLE_EYE_RX = 0.07f

// Işıltılı gözün dikey yarıçapı (birim)
private const val SPARKLE_EYE_RY = 0.085f

// Göz kırparken bile görünen en az açıklık
private const val MIN_EYE_OPENNESS = 0.12f

// Parlama noktasının çizildiği en az göz açıklığı
private const val HIGHLIGHT_MIN_OPENNESS = 0.5f

// Yanak pembeliğinin saydamlığı
private const val CHEEK_ALPHA = 0.55f
