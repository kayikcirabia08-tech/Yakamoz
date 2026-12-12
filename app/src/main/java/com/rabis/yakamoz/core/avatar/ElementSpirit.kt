package com.rabis.yakamoz.core.avatar

import androidx.annotation.StringRes
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.delay
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.scene.rememberSharedSceneTime
import com.rabis.yakamoz.core.theme.SpiritDeepTint
import com.rabis.yakamoz.core.theme.SpiritHeartColor
import com.rabis.yakamoz.core.theme.SpiritLeafColor
import com.rabis.yakamoz.core.theme.SpiritPalette
import com.rabis.yakamoz.core.theme.SpiritSparkleColor
import com.rabis.yakamoz.core.theme.SpiritTint
import com.rabis.yakamoz.core.theme.spiritPalette
import com.rabis.yakamoz.core.util.rememberAnimationsEnabled
import com.rabis.yakamoz.domain.model.Avatar
import com.rabis.yakamoz.domain.model.AvatarAccessory
import com.rabis.yakamoz.domain.model.AvatarMood
import com.rabis.yakamoz.domain.model.AvatarTone
import com.rabis.yakamoz.domain.model.Element
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

// Kullanıcının avatarı: elementinin küçük, sevimli ruhu (Ateş alev, Su damla, Toprak filiz, Hava bulut).
// Alanın alt kısmındaki kareye gövde çizilir, üstteki boşluk dokununca çıkan kalp içindir.
// Boştayken yavaşça nefes alır ve ara sıra göz kırpar; etrafında minik yakamoz ışıltıları döner.
// Dokununca zıplar ve başının üstünde küçük bir kalp çıkar.
// Pil: tüm hareketler ekranın paylaşılan sahne saatinden okunur ve sadece çizim aşamasında hesaplanır.
// Şekiller boyut değişince bir kez oluşturulur. Animasyonlar kapalıysa avatar hareketsiz durur.
@Composable
fun ElementSpirit(
    // Kullanıcının elementi (gövde şekli ve rengi)
    element: Element,
    // Avatar seçenekleri
    avatar: Avatar,
    // Dışarıdan verilebilecek görünüm ayarları (boyut dışarıdan verilir, yükseklik genişliğin SPIRIT_HEIGHT_RATIO katı olmalı)
    modifier: Modifier = Modifier,
    // Avatarın hali (boşta, çalışıyor veya dinleniyor)
    mood: AvatarMood = AvatarMood.IDLE,
    // Uzun basınca yapılacak iş (ör. "Odamı düzenle" ekranını aç). Null ise uzun basma tepkisi yok.
    onLongClick: (() -> Unit)? = null,
    // Uzun basma eyleminin ekran okuyucudaki adı
    onLongClickLabel: String? = null,
    // Selam verme: açılınca birkaç kez arka arkaya zıplar ve kalp çıkarır (ör. dürtme gösteriminde)
    greet: Boolean = false,
    // Dokununca zıplamadan sonra yapılacak iş (ör. ortak odada üyenin profil kartını açmak; yoksa sadece zıplar)
    onClick: (() -> Unit)? = null,
    // Dokunma işinin ekran okuyucuda okunan adı (yoksa "Dokun")
    onClickLabel: String? = null
) {
    // Telefonda animasyonlar açık mı
    val animated = rememberAnimationsEnabled()
    // Paylaşılan sahne saati
    val time = rememberSharedSceneTime(animated = animated)
    // Dokunma tepkisinin durumu
    val tapState = rememberSpiritTapState()
    // Tepki animasyonlarını başlatmak için kapsam
    val scope = rememberCoroutineScope()
    // Selam veriyorsa birkaç kez zıpla (sonra durur; pil için sonsuz döngü yok)
    LaunchedEffect(greet, animated) {
        // Selam yoksa bir şey yapma
        if (!greet) return@LaunchedEffect
        // Birkaç kez
        repeat(GREET_HOPS) {
            // Zıpla ve kalp çıkar
            tapState.play(this, animated)
            // Sonraki zıplamaya kadar bekle
            delay(GREET_INTERVAL_MILLIS)
        }
    }
    // Dokununca hafif titreşim
    val haptic = LocalHapticFeedback.current
    // Elementin renkleri, seçilen tona göre kaydırılmış
    val palette = remember(element, avatar.tone) { element.spiritPalette.toned(avatar.tone) }
    // Ekran okuyucunun okuyacağı ad (ör. "Alev ruhun")
    val description = stringResource(element.spiritDescriptionRes())
    // Ekran okuyucunun okuyacağı dokunma eylemi
    val tapLabel = stringResource(R.string.avatar_tap_action)
    // Çizim alanı
    Spacer(
        // Alanın ayarları
        modifier = modifier
            // Ekran okuyucu için ad
            .semantics { contentDescription = description }
            // Dokununca tepki ver, uzun basınca verilen işi yap (basılma gölgesi yok, avatarın kendi tepkisi var)
            .combinedClickable(
                // Basılma durumu izlenmiyor
                interactionSource = null,
                // Basılma gölgesi yok
                indication = null,
                // Ekran okuyucu için dokunma eylemi
                onClickLabel = onClickLabel ?: tapLabel,
                // Ekran okuyucu için uzun basma eylemi
                onLongClickLabel = onLongClickLabel,
                // Uzun basma (verilmediyse yok)
                onLongClick = onLongClick?.let { action ->
                    // Titreşim ve iş
                    {
                        // Uzun basma titreşimi
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        // Verilen iş
                        action()
                    }
                }
            ) {
                // Hafif titreşim
                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                // Zıpla ve kalp çıkar
                tapState.play(scope, animated)
                // Ek iş varsa çalıştır
                onClick?.invoke()
            }
            // Şekiller sadece boyut veya seçenek değişince yeniden oluşturulur
            .drawWithCache {
                // Gövde karesinin kenarı: genişlik veya yüksekliğin izin verdiği en büyük kare
                val bodySize = min(size.width, size.height / SPIRIT_HEIGHT_RATIO)
                // Gövde karesi alanın alt ortasında
                val f = BodyFrame(left = (size.width - bodySize) / 2f, top = size.height - bodySize, size = bodySize)
                // Gövde şekli
                val body = buildBodyPath(element, f)
                // Gövdenin içindeki parlak kısım
                val core = buildCorePath(element, f)
                // Toprak ruhunun filiz yaprakları
                val sprout = if (element == Element.EARTH) buildSproutLeaves(f) else null
                // Yüz şekilleri
                val face = FacePaths(f)
                // Aksesuar şekilleri
                val accessory = AccessoryPaths(f, avatar.accessory)
                // Kalp şekli
                val heart = buildHeartPath(f.len(HEART_SIZE))
                // Gövdenin dolgusu: üstte ana renk, altta gölge rengi
                val bodyBrush = Brush.verticalGradient(
                    // Üst kısım ana renk
                    BODY_GRADIENT_START to palette.body,
                    // Alt kısım gölge
                    1f to palette.shade,
                    // Gradyanın başladığı yükseklik
                    startY = f.top,
                    // Gradyanın bittiği yükseklik
                    endY = f.y(1f)
                )
                // Gövdenin merkezi (hale ve ışıltılar buraya göre)
                val center = f.at(0.5f, AURA_CENTER_Y)
                // Etrafındaki yumuşak hale
                val auraBrush = Brush.radialGradient(
                    // Merkezde parlak, kenarda saydam
                    colors = listOf(palette.core.copy(alpha = AURA_ALPHA), palette.core.copy(alpha = 0f)),
                    // Merkez
                    center = center,
                    // Yarıçap
                    radius = f.len(AURA_RADIUS)
                )
                // Her çizimde çalışan kısım: zaman burada okunur
                onDrawBehind {
                    // Saatin o anki değeri (saniye)
                    val t = time.floatValue
                    // Çalışırken ve dinlenirken nefes daha yavaş
                    val breathPeriod = if (mood == AvatarMood.IDLE) IDLE_BREATH_SECONDS else FOCUS_BREATH_SECONDS
                    // Nefes dalgası (-1 ile 1 arası)
                    val breath = sin(t * 2f * PI.toFloat() / breathPeriod)
                    // Göz açıklığı (animasyon kapalıysa hep açık)
                    val openness = if (animated) blinkOpenness(t) else 1f
                    // Çalışırken gözler kitaba bakar
                    val lookDown = if (mood == AvatarMood.FOCUSING) FOCUS_LOOK_DOWN else 0f
                    // Çalışırken yüz masaya (sağa) döner
                    val lookSide = if (mood == AvatarMood.FOCUSING) FOCUS_LOOK_SIDE else 0f
                    // Gövdenin eğimi (derece): çalışırken masaya doğru eğik, dinlenirken yavaşça sallanır
                    val lean = when (mood) {
                        // Masaya eğilir
                        AvatarMood.FOCUSING -> FOCUS_LEAN_DEGREES
                        // Hafif sallanma (animasyon kapalıysa dik)
                        AvatarMood.RESTING -> if (animated) REST_SWAY_DEGREES * sin(t * REST_SWAY_SPEED) else 0f
                        // Dik
                        AvatarMood.IDLE -> 0f
                    }
                    // Dinlenirken ara sıra gerinme (0 yok, 1 en uzun hali)
                    val stretch = if (mood == AvatarMood.RESTING && animated) stretchAmount(t) else 0f
                    // Halenin parlaklığı: nefesle hafifçe değişir, çalışırken daha güçlü
                    val auraAlpha = (if (mood == AvatarMood.FOCUSING) FOCUS_AURA_BOOST else 1f) * (0.8f + 0.2f * breath)
                    // Zıplama yüksekliği (piksel, yukarı eksi)
                    val hop = -tapState.hopHeight() * f.len(HOP_HEIGHT)
                    // Tüm avatarı zıplama kadar yukarı taşı
                    translate(top = hop) {
                        // Hale
                        drawCircle(auraBrush, radius = f.len(AURA_RADIUS), center = center, alpha = auraAlpha.coerceIn(0f, 1f))
                        // Arkadaki ışıltılar
                        drawSparkles(f, t, front = false)
                        // Eğim ve gerinme: gövde tabanından döner, gerinirken uzayıp incelir
                        withTransform({
                            // Tabandan eğ
                            rotate(lean, pivot = f.at(0.5f, 1f))
                            // Tabandan gerin
                            scale(1f - STRETCH_SQUASH * stretch, 1f + STRETCH_GROW * stretch, pivot = f.at(0.5f, 1f))
                        }) {
                            // Gövdenin arkasındaki aksesuar parçası
                            accessory.drawBehind(this)
                            // Nefes: gövde tabanından hafifçe uzayıp genişler
                            withTransform({ scale(1f - BREATH_SQUASH * breath, 1f + BREATH_STRETCH * breath, pivot = f.at(0.5f, 1f)) }) {
                                // Toprak ruhunun filizi (gövdenin arkasından çıkar, hafifçe sallanır)
                                if (sprout != null) {
                                    // Filizin sallanma açısı
                                    val sway = SPROUT_SWAY_DEGREES * sin(t * SPROUT_SWAY_SPEED)
                                    // Sapın dibinden döndür
                                    withTransform({ rotate(sway, pivot = f.at(0.5f, 0.34f)) }) {
                                        // Sap
                                        drawLine(SpiritLeafColor, f.at(0.5f, 0.36f), f.at(0.5f, 0.16f), strokeWidth = f.len(0.035f), cap = StrokeCap.Round)
                                        // Yapraklar
                                        drawPath(sprout, SpiritLeafColor)
                                    }
                                }
                                // Gövde
                                drawPath(body, bodyBrush)
                                // Parlak iç kısım
                                if (core != null) {
                                    // Ateşte iç alev titrer, diğerlerinde sabit
                                    val flicker = if (element == Element.FIRE) 1f + FLICKER_AMOUNT * sin(t * FLICKER_SPEED) else 1f
                                    // Tabandan ölçekleyerek çiz
                                    withTransform({ scale(1f, flicker, pivot = f.at(0.5f, 0.98f)) }) {
                                        // İç kısım
                                        drawPath(core, palette.core, alpha = CORE_ALPHA)
                                    }
                                }
                                // Yüz (dinlenirken gözler mutlu kapalı)
                                drawSpiritFace(f, face, avatar.eyes, avatar.expression, openness, lookDown, lookSide, eyesClosed = mood == AvatarMood.RESTING)
                                // Öndeki aksesuar (gözlük yüzle birlikte döner, diğerleri başta sabit kalır)
                                translate(left = if (avatar.accessory == AvatarAccessory.GLASSES) f.len(lookSide) else 0f) {
                                    // Aksesuar
                                    accessory.drawFront(this, t)
                                }
                            }
                        }
                        // Öndeki ışıltılar
                        drawSparkles(f, t, front = true)
                    }
                    // Dokunma kalbi
                    drawHeart(f, heart, tapState.heartProgress(), animated)
                }
            }
    )
}

// Avatar alanının yüksekliğinin genişliğine oranı (üstte kalp için boşluk)
const val SPIRIT_HEIGHT_RATIO = 1.4f

// Etrafta dönen minik yakamoz ışıltılarını çizer. Arkadakiler gövdeden önce, öndekiler sonra çizilir.
private fun DrawScope.drawSparkles(
    // Ruhun karesi
    f: BodyFrame,
    // Sahne saati
    t: Float,
    // Öndekiler mi çizilsin
    front: Boolean
) {
    // Her ışıltı için
    for (i in 0 until SPARKLE_COUNT) {
        // Işıltının yörüngedeki açısı
        val angle = t * SPARKLE_SPEED + i * (2f * PI.toFloat() / SPARKLE_COUNT)
        // Açının sinüsü (eksiyse ışıltı arkada)
        val depth = sin(angle)
        // Sadece istenen taraftakileri çiz
        if ((depth >= 0f) != front) continue
        // Yörünge üzerindeki konum
        val position = Offset(f.x(0.5f + SPARKLE_ORBIT_X * cos(angle)), f.y(AURA_CENTER_Y + SPARKLE_ORBIT_Y * depth))
        // Işıltının boyu: önde biraz büyük, ayrıca hafifçe titrer
        val radius = f.len(SPARKLE_RADIUS) * (0.75f + 0.25f * depth) * (0.8f + 0.2f * sin(t * 3f + i))
        // Işıltıyı çiz
        drawCircle(SpiritSparkleColor, radius = radius, center = position, alpha = SPARKLE_ALPHA)
    }
}

// Dokununca çıkan kalbi çizer: başın üstünde belirir, yükselir ve söner
private fun DrawScope.drawHeart(
    // Ruhun karesi
    f: BodyFrame,
    // Kalp şekli (merkezi 0,0)
    heart: Path,
    // Kalbin ilerlemesi (0-1)
    progress: Float,
    // Animasyonlar açık mı (kapalıysa yükselmez ve büyümez, sadece söner)
    animated: Boolean
) {
    // Bittiyse çizme
    if (progress >= 1f) return
    // Yükselme miktarı
    val rise = if (animated) progress * f.len(HEART_RISE) else 0f
    // İlk anlarda küçükten büyüyerek belirir
    val pop = if (animated) min(1f, progress / HEART_POP_FRACTION) else 1f
    // Son kısımda solar
    val alpha = if (progress < HEART_FADE_START) 1f else (1f - progress) / (1f - HEART_FADE_START)
    // Kalbin konumu: başın üstü
    val center = Offset(f.x(0.5f), f.y(HEART_START_Y) - rise)
    // Konuma taşı ve ölçekle
    withTransform({
        // Konuma taşı
        translate(center.x, center.y)
        // Merkezinden ölçekle
        scale(pop, pop, pivot = Offset.Zero)
    }) {
        // Kalbi çiz
        drawPath(heart, SpiritHeartColor, alpha = alpha.coerceIn(0f, 1f))
    }
}

// Gerinme: her STRETCH_PERIOD saniyede bir, kısa süre uzayıp geri gelir (0-1)
private fun stretchAmount(t: Float): Float {
    // Döngü içindeki konum (saniye)
    val phase = t % STRETCH_PERIOD
    // Gerinme anı dışındaysa yok
    if (phase > STRETCH_DURATION) return 0f
    // Yumuşakça uzayıp geri gel
    return sin(phase / STRETCH_DURATION * PI.toFloat())
}

// Göz kırpma: her BLINK_PERIOD saniyede bir, kısa bir an gözler kapanıp açılır
private fun blinkOpenness(t: Float): Float {
    // Döngü içindeki konum (saniye)
    val phase = t % BLINK_PERIOD
    // Kırpma anı dışındaysa göz açık
    if (phase > BLINK_DURATION) return 1f
    // Kırpma sırasında kapanıp açılır
    return 1f - sin(phase / BLINK_DURATION * PI.toFloat())
}

// Seçilen tona göre renkleri kaydırır
private fun SpiritPalette.toned(tone: AvatarTone): SpiritPalette = when (tone) {
    // Parlak: elementin kendi rengi
    AvatarTone.BRIGHT -> this
    // Yumuşak: biraz açılmış
    AvatarTone.SOFT -> copy(body = lerp(body, SpiritTint, SOFT_MIX), shade = lerp(shade, SpiritTint, SOFT_MIX))
    // Pastel: belirgin açılmış
    AvatarTone.PASTEL -> copy(body = lerp(body, SpiritTint, PASTEL_MIX), shade = lerp(shade, SpiritTint, PASTEL_MIX))
    // Derin: biraz koyulaşmış
    AvatarTone.DEEP -> copy(body = lerp(body, SpiritDeepTint, DEEP_MIX), shade = lerp(shade, SpiritDeepTint, DEEP_MIX))
}

// Elementin ruhunun ekran okuyucu adı
@StringRes
private fun Element.spiritDescriptionRes(): Int = when (this) {
    // "Alev ruhun"
    Element.FIRE -> R.string.avatar_description_fire
    // "Damla ruhun"
    Element.WATER -> R.string.avatar_description_water
    // "Filiz ruhun"
    Element.EARTH -> R.string.avatar_description_earth
    // "Bulut ruhun"
    Element.AIR -> R.string.avatar_description_air
}

// Gövde gradyanında ana rengin bittiği yer (0-1)
private const val BODY_GRADIENT_START = 0.35f

// Halenin dikey merkezi (birim)
private const val AURA_CENTER_Y = 0.64f

// Halenin yarıçapı (birim)
private const val AURA_RADIUS = 0.8f

// Halenin en parlak yerdeki saydamlığı
private const val AURA_ALPHA = 0.45f

// Çalışırken halenin güçlenme katsayısı
private const val FOCUS_AURA_BOOST = 1.6f

// Boştayken bir nefesin süresi (saniye)
private const val IDLE_BREATH_SECONDS = 3.6f

// Çalışırken bir nefesin süresi (saniye)
private const val FOCUS_BREATH_SECONDS = 5f

// Nefeste gövdenin uzama oranı
private const val BREATH_STRETCH = 0.03f

// Nefeste gövdenin daralma oranı
private const val BREATH_SQUASH = 0.015f

// Çalışırken gözlerin aşağı bakma miktarı (birim)
private const val FOCUS_LOOK_DOWN = 0.02f

// Çalışırken yüzün masaya dönme miktarı (birim)
private const val FOCUS_LOOK_SIDE = 0.05f

// Çalışırken gövdenin masaya eğilme açısı (derece)
private const val FOCUS_LEAN_DEGREES = 5f

// Dinlenirken sallanma açısı (derece)
private const val REST_SWAY_DEGREES = 3f

// Dinlenirken sallanma hızı
private const val REST_SWAY_SPEED = 0.9f

// Gerinme döngüsünün süresi (saniye)
private const val STRETCH_PERIOD = 7f

// Gerinmenin süresi (saniye)
private const val STRETCH_DURATION = 1.6f

// Gerinirken uzama oranı
private const val STRETCH_GROW = 0.12f

// Gerinirken incelme oranı
private const val STRETCH_SQUASH = 0.06f

// Göz kırpma döngüsünün süresi (saniye)
private const val BLINK_PERIOD = 4.6f

// Göz kırpmanın süresi (saniye)
private const val BLINK_DURATION = 0.16f

// Zıplamanın yüksekliği (birim)
private const val HOP_HEIGHT = 0.22f

// Kalbin boyutu (birim)
private const val HEART_SIZE = 0.4f

// Kalbin başladığı yükseklik (birim, gövde karesinin üstünde)
private const val HEART_START_Y = -0.02f

// Kalbin yükselme miktarı (birim)
private const val HEART_RISE = 0.3f

// Kalbin büyüyerek belirdiği süre (ilerlemenin oranı)
private const val HEART_POP_FRACTION = 0.15f

// Kalbin solmaya başladığı an (ilerlemenin oranı)
private const val HEART_FADE_START = 0.6f

// Işıltı sayısı
private const val SPARKLE_COUNT = 3

// Işıltıların dönme hızı
private const val SPARKLE_SPEED = 0.7f

// Işıltı yörüngesinin yatay yarıçapı (birim)
private const val SPARKLE_ORBIT_X = 0.62f

// Işıltı yörüngesinin dikey yarıçapı (birim)
private const val SPARKLE_ORBIT_Y = 0.18f

// Işıltının yarıçapı (birim)
private const val SPARKLE_RADIUS = 0.028f

// Işıltının saydamlığı
private const val SPARKLE_ALPHA = 0.9f

// İç parlak kısmın saydamlığı
private const val CORE_ALPHA = 0.7f

// Ateşin iç alevinin titreme genliği
private const val FLICKER_AMOUNT = 0.06f

// Ateşin iç alevinin titreme hızı
private const val FLICKER_SPEED = 7f

// Filizin sallanma açısı (derece)
private const val SPROUT_SWAY_DEGREES = 5f

// Filizin sallanma hızı
private const val SPROUT_SWAY_SPEED = 1.3f

// Yumuşak tonun açılma oranı
private const val SOFT_MIX = 0.22f

// Pastel tonun açılma oranı
private const val PASTEL_MIX = 0.45f

// Derin tonun koyulaşma oranı
private const val DEEP_MIX = 0.22f

// Selam verirken kaç kez zıplar
private const val GREET_HOPS = 3

// Selam zıplamaları arasındaki süre (milisaniye)
private const val GREET_INTERVAL_MILLIS = 1_100L
