package com.rabis.yakamoz.core.sticker

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.rabis.yakamoz.core.scene.rememberSharedSceneTime
import com.rabis.yakamoz.core.theme.StickerColors
import com.rabis.yakamoz.core.util.rememberAnimationsEnabled
import com.rabis.yakamoz.domain.model.Title
import com.rabis.yakamoz.domain.model.TitleRarity
import kotlin.math.cos
import kotlin.math.sin

// Bir unvanın çıkartması: nadirliğe göre çerçeve ve unvanın kalın beyaz kenarlı çizimi.
// earned false ise: gizli unvan gri siluet olarak, diğerleri soluk ve hareketsiz çizilir.
// Parıltı ve hale ortak sahne saatini kullanır (saniyede en fazla 30 güncelleme, arka planda durur);
// "Animasyonları kaldır" açıkken hareketsizdir. Boyut dışarıdan verilir (kare olmalı).
@Composable
fun TitleSticker(
    // Unvan
    title: Title,
    // Dışarıdan verilebilecek görünüm ayarları (boyut)
    modifier: Modifier = Modifier,
    // Kazanıldı mı
    earned: Boolean = true,
    // Ekran okuyucunun okuyacağı ad (null ise okunmaz, yanında yazı varsa)
    contentDescription: String? = null
) {
    // Telefonda animasyonlar açık mı
    val animated = rememberAnimationsEnabled()
    // Sadece kazanılmış nadir ve efsanevi çıkartmalar hareket eder
    val moving = animated && earned && title.rarity != TitleRarity.COMMON
    // Paylaşılan sahne saati
    val time = rememberSharedSceneTime(animated = moving)
    // Siluet mi
    val silhouette = !earned && title.hidden
    // Çizim alanı
    Spacer(
        // Ayarlar
        modifier = modifier
            // Ekran okuyucu
            .then(if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier)
            // Şekiller boyut değişince bir kez üretilir, her karede sadece çizilir
            .drawWithCache {
                // Çizim (boyuta göre)
                val art = buildStickerArt(title, size.minDimension)
                // Efsanevi halenin ışınları
                val halo = if (title.rarity == TitleRarity.LEGENDARY && earned) buildHaloRays(size.minDimension) else null
                // Çiz
                onDrawBehind {
                    // Saat (hareketsizse 0)
                    val t = if (moving) time.floatValue else 0f
                    // Çerçeve
                    drawStickerFrame(title.rarity, size.minDimension, t, earned, silhouette, halo)
                    // Çizim
                    drawStickerArt(art, silhouette = silhouette, alpha = if (earned || silhouette) 1f else LOCKED_ALPHA)
                }
            }
    )
}

// Çizimi çizer: önce bütün parçaların beyaz kenarı, sonra renkleri. Siluette ayrıntılar çizilmez.
internal fun DrawScope.drawStickerArt(art: StickerArt, silhouette: Boolean = false, alpha: Float = 1f) {
    // Kenar rengi
    val borderColor = if (silhouette) StickerColors.silhouetteBorder else StickerColors.border
    // Kenar kalınlığı (iki yana)
    val borderWidth = art.border * 2f
    // Önce kenarlar
    art.pieces.forEach { piece ->
        // Kenarsız parçaları atla
        if (!piece.outlined) return@forEach
        // Çizgi mi
        if (piece.stroke > 0f) {
            // Kalınlaştırılmış beyaz çizgi
            drawPath(piece.path, borderColor, alpha = alpha, style = Stroke(width = piece.stroke + borderWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        } else {
            // Şeklin içi
            drawPath(piece.path, borderColor, alpha = alpha)
            // Şeklin çevresi
            drawPath(piece.path, borderColor, alpha = alpha, style = Stroke(width = borderWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
    // Sonra renkler
    art.pieces.forEach { piece ->
        // Siluette ayrıntılar yok
        if (silhouette && !piece.outlined) return@forEach
        // Renk (siluette gri)
        val color = if (silhouette) StickerColors.silhouetteFill else piece.color
        // Çizgi mi
        if (piece.stroke > 0f) {
            // Yuvarlak uçlu çizgi
            drawPath(piece.path, color, alpha = alpha, style = Stroke(width = piece.stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        } else {
            // Dolu şekil
            drawPath(piece.path, color, alpha = alpha)
        }
    }
}

// Nadirliğe göre çerçeve: sıradan sade kenar, nadir kenarda gezen ince parıltı, efsanevi dönen ışıltılı hale
internal fun DrawScope.drawStickerFrame(
    // Nadirlik
    rarity: TitleRarity,
    // Çıkartmanın boyu (piksel)
    sizePx: Float,
    // Saat (saniye)
    t: Float,
    // Kazanıldı mı
    earned: Boolean,
    // Siluet mi
    silhouette: Boolean,
    // Efsanevi halenin ışınları (yoksa null)
    halo: Path?
) {
    // Ölçek (birim başına piksel)
    val s = sizePx / UNIT_BOX
    // Merkez
    val c = Offset(sizePx / 2f, sizePx / 2f)
    // Dairenin yarıçapı
    val radius = DISC_RADIUS * s
    // Efsanevi hale: dairenin arkasında yavaşça dönen ışınlar ve ışıltılar
    if (halo != null) {
        // Yavaş dönüş
        rotate(degrees = t * HALO_DEGREES_PER_SECOND, pivot = c) {
            // Işınlar
            drawPath(halo, StickerColors.legendaryHalo, alpha = HALO_ALPHA)
        }
        // Dört ışıltı, ters yönde dönerek
        for (i in 0 until HALO_SPARKLES) {
            // Açı
            val a = Math.toRadians((i * 360.0 / HALO_SPARKLES) - t * HALO_DEGREES_PER_SECOND * 1.5)
            // Konum
            val p = Offset(c.x + cos(a).toFloat() * radius * 1.12f, c.y + sin(a).toFloat() * radius * 1.12f)
            // Küçük parlak nokta
            drawCircle(StickerColors.legendarySparkle, radius = 2.4f * s, center = p)
        }
    }
    // Renkler
    val (disc, edge) = when {
        // Siluet veya kilitli
        silhouette || !earned -> StickerColors.silhouetteDisc to StickerColors.silhouetteEdge
        // Sıradan
        rarity == TitleRarity.COMMON -> StickerColors.commonDisc to StickerColors.commonEdge
        // Nadir
        rarity == TitleRarity.RARE -> StickerColors.rareDisc to StickerColors.rareEdge
        // Efsanevi
        else -> StickerColors.legendaryDisc to StickerColors.legendaryEdge
    }
    // Daire
    drawCircle(disc, radius = radius, center = c, alpha = if (earned || silhouette) 1f else LOCKED_ALPHA)
    // Kenar
    drawCircle(edge, radius = radius, center = c, style = Stroke(width = EDGE_UNITS * s), alpha = if (earned || silhouette) 1f else LOCKED_ALPHA)
    // Nadir parıltı: kenar boyunca gezen kısa parlak yay
    if (earned && rarity == TitleRarity.RARE) {
        // Yay
        drawArc(
            // Parlak beyaz
            color = StickerColors.rareShine,
            // Başlangıç açısı (zamanla döner, hareketsizken sağ üstte durur)
            startAngle = SHINE_START_DEGREES + t * SHINE_DEGREES_PER_SECOND,
            // Uzunluk
            sweepAngle = SHINE_SWEEP_DEGREES,
            // Merkezden değil, sadece yay
            useCenter = false,
            // Dairenin sınırları
            topLeft = Offset(c.x - radius, c.y - radius),
            // Boyut
            size = Size(radius * 2f, radius * 2f),
            // Kalınlık
            style = Stroke(width = SHINE_UNITS * s, cap = StrokeCap.Round),
            // Biraz saydam
            alpha = SHINE_ALPHA
        )
    }
}

// Efsanevi halenin ışınları: dairenin arkasından taşan sivri üçgenler (bir kez üretilir)
internal fun buildHaloRays(sizePx: Float): Path {
    // Ölçek
    val s = sizePx / UNIT_BOX
    // Merkez
    val c = sizePx / 2f
    // Yol
    return Path().apply {
        // Her ışın
        for (i in 0 until HALO_RAYS) {
            // Orta açı
            val a = Math.toRadians(i * 360.0 / HALO_RAYS)
            // Yarı genişlik
            val w = Math.toRadians(HALO_RAY_HALF_WIDTH_DEGREES)
            // İç sol köşe
            moveTo(c + cos(a - w).toFloat() * DISC_RADIUS * 0.8f * s, c + sin(a - w).toFloat() * DISC_RADIUS * 0.8f * s)
            // Uç
            lineTo(c + cos(a).toFloat() * HALO_RADIUS * s, c + sin(a).toFloat() * HALO_RADIUS * s)
            // İç sağ köşe
            lineTo(c + cos(a + w).toFloat() * DISC_RADIUS * 0.8f * s, c + sin(a + w).toFloat() * DISC_RADIUS * 0.8f * s)
            // Kapat
            close()
        }
    }
}

// Çerçeve dairesinin yarıçapı (birim)
internal const val DISC_RADIUS = 42f
// Çerçeve kenarının kalınlığı (birim)
private const val EDGE_UNITS = 2f
// Halenin dış yarıçapı (birim)
private const val HALO_RADIUS = 50f
// Halenin ışın sayısı
private const val HALO_RAYS = 12
// Bir ışının yarı genişliği (derece)
private const val HALO_RAY_HALF_WIDTH_DEGREES = 7.0
// Halenin ışıltı sayısı
private const val HALO_SPARKLES = 4
// Halenin dönüş hızı (derece/saniye, yavaş)
private const val HALO_DEGREES_PER_SECOND = 8f
// Halenin saydamlığı
private const val HALO_ALPHA = 0.8f
// Parıltının başlangıç açısı (derece)
private const val SHINE_START_DEGREES = -60f
// Parıltının dönüş hızı (derece/saniye)
private const val SHINE_DEGREES_PER_SECOND = 45f
// Parıltının uzunluğu (derece)
private const val SHINE_SWEEP_DEGREES = 40f
// Parıltının kalınlığı (birim)
private const val SHINE_UNITS = 2.6f
// Parıltının saydamlığı
private const val SHINE_ALPHA = 0.9f
// Kazanılmamış (gizli olmayan) çıkartmanın saydamlığı
private const val LOCKED_ALPHA = 0.4f
