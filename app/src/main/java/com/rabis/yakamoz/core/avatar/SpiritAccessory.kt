package com.rabis.yakamoz.core.avatar

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.rabis.yakamoz.core.theme.SpiritBowColor
import com.rabis.yakamoz.core.theme.SpiritGlassesColor
import com.rabis.yakamoz.core.theme.SpiritHeadphoneBand
import com.rabis.yakamoz.core.theme.SpiritHeadphoneCup
import com.rabis.yakamoz.core.theme.SpiritLeafColor
import com.rabis.yakamoz.core.theme.SpiritLeafShade
import com.rabis.yakamoz.core.theme.SpiritStarColor
import com.rabis.yakamoz.domain.model.AvatarAccessory
import kotlin.math.sin

// Aksesuarın şekilleri. Boyut veya aksesuar değişince bir kez oluşturulur.
// Kulaklık bandı gövdenin arkasında, diğer her şey gövdenin önünde çizilir.
internal class AccessoryPaths(
    // Ruhun karesi
    private val f: BodyFrame,
    // Seçili aksesuar
    private val accessory: AvatarAccessory
) {
    // Yaprak (sadece LEAF seçiliyse)
    private val leaf: Path? = if (accessory == AvatarAccessory.LEAF) {
        // Başın sağ üstünden dışarı uzanan yaprak
        Path().apply { addLeaf(base = f.at(0.70f, 0.36f), tip = f.at(0.90f, 0.14f), halfWidth = f.len(0.07f)) }
    } else {
        // Yaprak yok
        null
    }

    // Fiyonk (sadece BOW seçiliyse): iki üçgen kanat
    private val bow: Path? = if (accessory == AvatarAccessory.BOW) {
        // Fiyonk yolu
        Path().apply {
            // Fiyonkun merkezi
            val c = f.at(BOW_X, BOW_Y)
            // Sol kanat: merkezden başla
            moveTo(c.x, c.y)
            // Sol üst köşe
            lineTo(c.x - f.len(0.12f), c.y - f.len(0.08f))
            // Sol alt köşe
            lineTo(c.x - f.len(0.12f), c.y + f.len(0.07f))
            // Sol kanadı kapat
            close()
            // Sağ kanat: merkezden başla
            moveTo(c.x, c.y)
            // Sağ üst köşe
            lineTo(c.x + f.len(0.12f), c.y - f.len(0.08f))
            // Sağ alt köşe
            lineTo(c.x + f.len(0.12f), c.y + f.len(0.07f))
            // Sağ kanadı kapat
            close()
        }
    } else {
        // Fiyonk yok
        null
    }

    // Yıldız (sadece STAR seçiliyse)
    private val star: Path? = if (accessory == AvatarAccessory.STAR) {
        // Başın sağ üstünde süzülen yıldız
        buildStarPath(center = f.at(STAR_X, STAR_Y), outerRadius = f.len(0.085f), innerRadius = f.len(0.038f))
    } else {
        // Yıldız yok
        null
    }

    // Kulaklık bandı (sadece HEADPHONES seçiliyse): başın üstünden bir yandan öbür yana kavis
    private val headphoneBand: Path? = if (accessory == AvatarAccessory.HEADPHONES) {
        // Bant yolu
        Path().apply {
            // Sol kulaklıktan başla
            moveTo(f.x(0.11f), f.y(0.66f))
            // Başın üstünden sağ kulaklığa
            cubicTo(f.x(0.08f), f.y(0.0f), f.x(0.92f), f.y(0.0f), f.x(0.89f), f.y(0.66f))
        }
    } else {
        // Bant yok
        null
    }

    // Kulaklık bandının çizgi ayarı
    private val bandStroke = Stroke(width = f.len(0.06f), cap = StrokeCap.Round)

    // Gözlük çerçevesinin çizgi ayarı
    private val glassesStroke = Stroke(width = f.len(0.024f))

    // Gövdenin arkasında kalan parçaları çizer (kulaklık bandı)
    fun drawBehind(scope: DrawScope) {
        // Bant varsa çiz
        headphoneBand?.let { scope.drawPath(it, SpiritHeadphoneBand, style = bandStroke) }
    }

    // Gövdenin önündeki parçaları çizer
    fun drawFront(
        // Çizim alanı
        scope: DrawScope,
        // Sahne saati (yıldızın parıldaması için)
        time: Float
    ) = with(scope) {
        // Aksesuara göre
        when (accessory) {
            // Aksesuar yok
            AvatarAccessory.NONE -> Unit
            // Yaprak ve ortasındaki damar
            AvatarAccessory.LEAF -> {
                // Yaprak
                leaf?.let { drawPath(it, SpiritLeafColor) }
                // Damar çizgisi
                drawLine(SpiritLeafShade, f.at(0.71f, 0.35f), f.at(0.86f, 0.18f), strokeWidth = f.len(0.015f), cap = StrokeCap.Round)
            }
            // Fiyonk ve ortasındaki düğüm
            AvatarAccessory.BOW -> {
                // Kanatlar
                bow?.let { drawPath(it, SpiritBowColor) }
                // Düğüm
                drawCircle(SpiritBowColor, radius = f.len(0.035f), center = f.at(BOW_X, BOW_Y))
            }
            // Hafifçe parıldayan yıldız
            AvatarAccessory.STAR -> star?.let { path ->
                // Parıldama: yıldız biraz büyüyüp küçülür (sadece çizim aşamasında)
                val pulse = 1f + STAR_PULSE * sin(time * STAR_PULSE_SPEED)
                // Merkezinden ölçekle ve çiz
                withTransform({ scale(pulse, pulse, pivot = f.at(STAR_X, STAR_Y)) }) { drawPath(path, SpiritStarColor) }
            }
            // Yuvarlak gözlük
            AvatarAccessory.GLASSES -> {
                // Sol cam çerçevesi
                drawCircle(SpiritGlassesColor, radius = f.len(GLASS_RADIUS), center = f.at(EYE_LEFT_X, EYE_Y), style = glassesStroke)
                // Sağ cam çerçevesi
                drawCircle(SpiritGlassesColor, radius = f.len(GLASS_RADIUS), center = f.at(EYE_RIGHT_X, EYE_Y), style = glassesStroke)
                // İki camı birleştiren köprü
                drawLine(
                    // Çerçeve rengi
                    color = SpiritGlassesColor,
                    // Sol camın sağ kenarı
                    start = f.at(EYE_LEFT_X + GLASS_RADIUS, EYE_Y),
                    // Sağ camın sol kenarı
                    end = f.at(EYE_RIGHT_X - GLASS_RADIUS, EYE_Y),
                    // Kalınlık
                    strokeWidth = f.len(0.024f)
                )
            }
            // Kulaklıkların kendisi (bant arkada çizildi)
            AvatarAccessory.HEADPHONES -> {
                // Kulaklık boyutu
                val cupSize = Size(f.len(0.15f), f.len(0.24f))
                // Köşe yuvarlaklığı
                val corner = CornerRadius(f.len(0.07f))
                // Sol kulaklık
                drawRoundRect(SpiritHeadphoneCup, topLeft = Offset(f.x(0.03f), f.y(0.55f)), size = cupSize, cornerRadius = corner)
                // Sağ kulaklık
                drawRoundRect(SpiritHeadphoneCup, topLeft = Offset(f.x(0.82f), f.y(0.55f)), size = cupSize, cornerRadius = corner)
            }
        }
    }
}

// Fiyonkun yatay konumu (birim)
private const val BOW_X = 0.24f

// Fiyonkun dikey konumu (birim)
private const val BOW_Y = 0.40f

// Yıldızın yatay konumu (birim)
private const val STAR_X = 0.84f

// Yıldızın dikey konumu (birim)
private const val STAR_Y = 0.24f

// Yıldızın parıldama genliği
private const val STAR_PULSE = 0.08f

// Yıldızın parıldama hızı
private const val STAR_PULSE_SPEED = 2.4f

// Gözlük camının yarıçapı (birim)
private const val GLASS_RADIUS = 0.1f
