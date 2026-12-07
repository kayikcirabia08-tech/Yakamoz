package com.rabis.yakamoz.feature.profile

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.theme.palette
import com.rabis.yakamoz.core.ui.pressScale
import com.rabis.yakamoz.core.util.rememberAnimationsEnabled
import com.rabis.yakamoz.domain.model.AppTheme
import com.rabis.yakamoz.domain.model.Element

// Element seçim kartı: elementin kendi renginde, sembolü, adı ve kısa açıklamasıyla.
// Seçilince hafifçe büyür, kalın çerçeve alır ve sembolü yavaşça "nefes alır".
// Telefonda animasyonlar kapalıysa sadece çerçeve değişir.
@Composable
fun ElementCard(
    // Kartın gösterdiği element
    element: Element,
    // Bu kart seçili mi
    selected: Boolean,
    // Karta basılınca çağrılır
    onClick: () -> Unit,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier,
    // İşlem sürerken kart pasif olur
    enabled: Boolean = true
) {
    // Elementin temadan bağımsız renkleri
    val palette = element.palette
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Telefonun animasyon ayarı
    val animationsEnabled = rememberAnimationsEnabled()
    // Seçiliyken biraz büyük, değilken normal boy. Animasyon kapalıysa anında geçer.
    val scale by animateFloatAsState(
        // Hedef boyut
        targetValue = if (selected) SELECTED_SCALE else 1f,
        // Animasyon açıksa yaylı geçiş, kapalıysa anında
        animationSpec = if (animationsEnabled) spring() else snap(),
        // Android Studio animasyon aracında görünen ad
        label = "elementCardScale"
    )
    // Seçilebilir yüzey (kart). Seçili olma bilgisi ekran okuyuculara da iletilir.
    Surface(
        // Basılınca seçilir
        selected = selected,
        // Basılınca çağrılacak fonksiyon
        onClick = onClick,
        // Görünüm ayarları
        modifier = modifier
            // Büyüme efekti sadece çizim katmanında uygulanır, yerleşimi bozmaz
            .graphicsLayer {
                // Yatay büyüme
                scaleX = scale
                // Dikey büyüme
                scaleY = scale
            }
            // Ekran okuyucuya bunun bir seçenek düğmesi olduğunu söyle
            .semantics { role = Role.RadioButton },
        // Kart aktif mi
        enabled = enabled,
        // Büyük bento kart şekli (20dp köşe)
        shape = MaterialTheme.shapes.large,
        // Elementin zemin rengi
        color = palette.container,
        // Elementin yazı rengi
        contentColor = palette.onContainer,
        // Seçiliyse yazı renginde kalın çerçeve, değilse çerçeve yok
        border = if (selected) BorderStroke(SELECTED_BORDER_WIDTH, palette.onContainer) else null
    ) {
        // Kartın içeriği
        Column(
            // Kartın iç boşluğu
            modifier = Modifier.padding(spacing.medium),
            // Ögeler arasına küçük boşluk
            verticalArrangement = Arrangement.spacedBy(spacing.small)
        ) {
            // Elementin sembolü, seçiliyse (ve animasyon açıksa) nefes alır
            ElementSymbol(
                // Çizilecek element
                element = element,
                // Sembolün içindeki boşlukların rengi (kart zemini)
                backgroundColor = palette.container,
                // Nefes alma animasyonu
                animate = selected && animationsEnabled,
                // Sembol boyutu
                modifier = Modifier.size(SYMBOL_SIZE)
            )
            // Elementin adı
            Text(text = stringResource(element.nameRes), style = MaterialTheme.typography.titleMedium)
            // Elementin kısa açıklaması
            Text(text = stringResource(element.descriptionRes), style = MaterialTheme.typography.bodySmall)
        }
    }
}

// Elementin küçük rozeti: renkli zemin üzerinde sembol ve ad (profilde kullanılır).
// onClick verilirse rozet dokunulabilir olur ve basılınca hafifçe küçülür.
@Composable
fun ElementBadge(
    // Gösterilecek element
    element: Element,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier,
    // Ekran okuyucunun dokunma eylemi için okuyacağı açıklama (onClick verildiyse)
    onClickLabel: String? = null,
    // Rozete dokunulunca çağrılır. Verilmezse rozet dokunulamaz.
    onClick: (() -> Unit)? = null
) {
    // Elementin temadan bağımsız renkleri
    val palette = element.palette
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Rozetin şekli
    val shape = MaterialTheme.shapes.small
    // Basılma bilgisini yayan kaynak (basılma animasyonu ve dokunma aynı kaynağı paylaşır)
    val interactionSource = remember { MutableInteractionSource() }
    // Dokunulabiliyorsa tıklama ve basılma animasyonu ekle
    val clickModifier = if (onClick != null) {
        // Dokunulabilir rozet
        Modifier
            // Basılınca hafifçe küçül
            .pressScale(interactionSource)
            // Dokunma dalgası köşelerden taşmasın
            .clip(shape)
            // Dokunma
            .clickable(
                // Basılma bilgisinin kaynağı
                interactionSource = interactionSource,
                // Material dokunma dalgası
                indication = ripple(),
                // Ekran okuyucu açıklaması
                onClickLabel = onClickLabel,
                // Ekran okuyucuya buton olduğunu söyle
                role = Role.Button,
                // Dokunulunca
                onClick = onClick
            )
    } else {
        // Dokunulamaz rozet
        Modifier
    }
    // Rozetin zemini
    Surface(
        // Görünüm ayarları
        modifier = modifier.then(clickModifier),
        // Küçük köşe yuvarlaklığı
        shape = shape,
        // Elementin zemin rengi
        color = palette.container,
        // Elementin yazı rengi
        contentColor = palette.onContainer
    ) {
        // Sembol ve adı yan yana diz
        Row(
            // Rozetin iç boşluğu
            modifier = Modifier.padding(horizontal = spacing.small, vertical = spacing.extraSmall),
            // Ögeleri dikeyde ortala
            verticalAlignment = Alignment.CenterVertically,
            // Sembol ile yazı arasına çok küçük boşluk
            horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall)
        ) {
            // Küçük, hareketsiz sembol
            ElementSymbol(
                // Çizilecek element
                element = element,
                // Sembolün içindeki boşlukların rengi
                backgroundColor = palette.container,
                // Rozette animasyon yok
                animate = false,
                // Küçük sembol boyutu
                modifier = Modifier.size(BADGE_SYMBOL_SIZE)
            )
            // Elementin adı
            Text(text = stringResource(element.nameRes), style = MaterialTheme.typography.labelLarge)
        }
    }
}

// Elementin Canvas ile çizilmiş sembolü: alev, damla, dağ veya rüzgâr.
// Şekiller boyuta oranla tanımlanır ve sadece boyut değişince yeniden hesaplanır (drawWithCache).
@Composable
private fun ElementSymbol(
    // Çizilecek element
    element: Element,
    // Sembolün içindeki boşlukların rengi (kartın zemini)
    backgroundColor: Color,
    // Nefes alma animasyonu açık mı
    animate: Boolean,
    // Görünüm ayarları (boyut dışarıdan verilir)
    modifier: Modifier = Modifier
) {
    // Sembolün rengi: içinde bulunduğu kartın yazı rengi
    val color = LocalContentColor.current
    // Animasyon açıksa yavaşça büyüyüp küçülen değer, kapalıysa null
    val breath: State<Float>? = if (animate) {
        // Sonsuz tekrarlanan animasyon
        rememberInfiniteTransition(label = "elementBreath").animateFloat(
            // En küçük boy
            initialValue = 1f,
            // En büyük boy
            targetValue = BREATH_SCALE,
            // 1.6 saniyede büyü, aynı sürede küçül, sürekli tekrarla
            animationSpec = infiniteRepeatable(tween(BREATH_MILLIS), RepeatMode.Reverse),
            // Android Studio animasyon aracında görünen ad
            label = "elementBreathScale"
        )
    } else {
        // Animasyon yok
        null
    }
    // Sembolü çizen boş alan
    Spacer(
        // Görünüm ayarları
        modifier = modifier
            // Nefes efekti çizim katmanında uygulanır (her karede ekran yeniden kurulmaz)
            .graphicsLayer {
                // Güncel boy (animasyon yoksa 1)
                val s = breath?.value ?: 1f
                // Yatay boy
                scaleX = s
                // Dikey boy
                scaleY = s
            }
            // Şekilleri bir kez hesapla, sadece boyut değişince yeniden hesapla
            .drawWithCache {
                // Genişlik
                val w = size.width
                // Yükseklik
                val h = size.height
                // Elemente göre şekilleri hazırla ve çiz
                when (element) {
                    // ATEŞ: dış alev ve içinde kart renginde küçük iç alev
                    Element.FIRE -> {
                        // Dış alev: sivri uçlu, sağa doğru kıvrılan şekil
                        val outer = Path().apply {
                            // Alevin tepesi
                            moveTo(0.5f * w, 0f)
                            // Sağ kenar aşağı iner
                            cubicTo(0.62f * w, 0.25f * h, 0.9f * w, 0.4f * h, 0.85f * w, 0.68f * h)
                            // Sağ alt köşe yuvarlanır
                            cubicTo(0.82f * w, 0.9f * h, 0.65f * w, h, 0.5f * w, h)
                            // Sol alt köşe yuvarlanır
                            cubicTo(0.3f * w, h, 0.15f * w, 0.88f * h, 0.15f * w, 0.68f * h)
                            // Sol kenar yukarı çıkar ve küçük bir dil oluşturur
                            cubicTo(0.15f * w, 0.5f * h, 0.3f * w, 0.42f * h, 0.33f * w, 0.25f * h)
                            // Tepeye geri döner
                            cubicTo(0.42f * w, 0.35f * h, 0.45f * w, 0.15f * h, 0.5f * w, 0f)
                            // Şekli kapat
                            close()
                        }
                        // İç alev: altta küçük damla şekli
                        val inner = Path().apply {
                            // İç alevin tepesi
                            moveTo(0.5f * w, 0.5f * h)
                            // Sağ kenar
                            cubicTo(0.62f * w, 0.65f * h, 0.68f * w, 0.75f * h, 0.66f * w, 0.84f * h)
                            // Alt kısım
                            cubicTo(0.63f * w, 0.95f * h, 0.37f * w, 0.95f * h, 0.34f * w, 0.84f * h)
                            // Sol kenar tepeye döner
                            cubicTo(0.32f * w, 0.75f * h, 0.38f * w, 0.65f * h, 0.5f * w, 0.5f * h)
                            // Şekli kapat
                            close()
                        }
                        // Çizim komutları
                        onDrawBehind {
                            // Dış alevi yazı renginde çiz
                            drawPath(outer, color)
                            // İç alevi kart renginde çiz (oyuk gibi görünür)
                            drawPath(inner, backgroundColor)
                        }
                    }
                    // SU: simetrik damla ve içinde parlama noktası
                    Element.WATER -> {
                        // Damla şekli
                        val drop = Path().apply {
                            // Damlanın sivri tepesi
                            moveTo(0.5f * w, 0.04f * h)
                            // Sol kenar aşağı genişler
                            cubicTo(0.5f * w, 0.04f * h, 0.15f * w, 0.5f * h, 0.15f * w, 0.68f * h)
                            // Sol alt yuvarlanır
                            cubicTo(0.15f * w, 0.88f * h, 0.31f * w, h, 0.5f * w, h)
                            // Sağ alt yuvarlanır
                            cubicTo(0.69f * w, h, 0.85f * w, 0.88f * h, 0.85f * w, 0.68f * h)
                            // Sağ kenar tepeye döner
                            cubicTo(0.85f * w, 0.5f * h, 0.5f * w, 0.04f * h, 0.5f * w, 0.04f * h)
                            // Şekli kapat
                            close()
                        }
                        // Çizim komutları
                        onDrawBehind {
                            // Damlayı yazı renginde çiz
                            drawPath(drop, color)
                            // Sol altta kart renginde küçük parlama noktası
                            drawCircle(backgroundColor, radius = 0.07f * w, center = Offset(0.36f * w, 0.7f * h))
                        }
                    }
                    // TOPRAK: önde büyük, arkada küçük iki dağ
                    Element.EARTH -> {
                        // Büyük dağ
                        val bigMountain = Path().apply {
                            // Sol etek
                            moveTo(0.02f * w, 0.95f * h)
                            // Zirve
                            lineTo(0.42f * w, 0.18f * h)
                            // Sağ etek
                            lineTo(0.82f * w, 0.95f * h)
                            // Şekli kapat
                            close()
                        }
                        // Küçük dağ
                        val smallMountain = Path().apply {
                            // Sol etek
                            moveTo(0.48f * w, 0.95f * h)
                            // Zirve
                            lineTo(0.73f * w, 0.45f * h)
                            // Sağ etek
                            lineTo(0.98f * w, 0.95f * h)
                            // Şekli kapat
                            close()
                        }
                        // Büyük dağın karlı zirvesi (kart renginde)
                        val snowCap = Path().apply {
                            // Sol kar sınırı
                            moveTo(0.32f * w, 0.37f * h)
                            // Zirve
                            lineTo(0.42f * w, 0.18f * h)
                            // Sağ kar sınırı
                            lineTo(0.52f * w, 0.37f * h)
                            // Kar kenarındaki girinti
                            lineTo(0.42f * w, 0.32f * h)
                            // Şekli kapat
                            close()
                        }
                        // Çizim komutları
                        onDrawBehind {
                            // Arkadaki küçük dağı biraz soluk çiz
                            drawPath(smallMountain, color, alpha = SECONDARY_SHAPE_ALPHA)
                            // Öndeki büyük dağı tam renkte çiz
                            drawPath(bigMountain, color)
                            // Karlı zirveyi kart renginde çiz
                            drawPath(snowCap, backgroundColor)
                        }
                    }
                    // HAVA: kıvrımlı uçlarıyla üç rüzgâr çizgisi
                    Element.AIR -> {
                        // Üç çizgiyi içeren yol
                        val wind = Path().apply {
                            // Üst çizginin başı
                            moveTo(0.08f * w, 0.32f * h)
                            // Üst çizgi sağa uzanır
                            lineTo(0.6f * w, 0.32f * h)
                            // Ucu yukarı kıvrılır
                            cubicTo(0.8f * w, 0.32f * h, 0.82f * w, 0.1f * h, 0.66f * w, 0.12f * h)
                            // Orta çizginin başı
                            moveTo(0.08f * w, 0.52f * h)
                            // Orta çizgi daha uzun
                            lineTo(0.78f * w, 0.52f * h)
                            // Ucu aşağı kıvrılır
                            cubicTo(0.98f * w, 0.52f * h, 0.98f * w, 0.78f * h, 0.8f * w, 0.76f * h)
                            // Alt çizginin başı
                            moveTo(0.22f * w, 0.74f * h)
                            // Alt çizgi kısa
                            lineTo(0.56f * w, 0.74f * h)
                        }
                        // Çizgi kalınlığı ve yuvarlak uçlar
                        val stroke = Stroke(width = WIND_STROKE_RATIO * w, cap = StrokeCap.Round)
                        // Çizim komutları
                        onDrawBehind {
                            // Rüzgâr çizgilerini yazı renginde çiz
                            drawPath(wind, color, style = stroke)
                        }
                    }
                }
            }
    )
}

// Seçili kartın büyüme oranı
private const val SELECTED_SCALE = 1.04f
// Seçili kartın çerçeve kalınlığı
private val SELECTED_BORDER_WIDTH = 3.dp
// Kart içindeki sembolün boyutu
private val SYMBOL_SIZE = 40.dp
// Rozetteki sembolün boyutu
private val BADGE_SYMBOL_SIZE = 18.dp
// Nefes alırken ulaşılan en büyük boy
private const val BREATH_SCALE = 1.1f
// Bir nefesin (büyüme veya küçülme) süresi
private const val BREATH_MILLIS = 1600
// Arkadaki ikincil şekillerin saydamlığı
private const val SECONDARY_SHAPE_ALPHA = 0.55f
// Rüzgâr çizgilerinin kalınlığının sembol genişliğine oranı
private const val WIND_STROKE_RATIO = 0.09f

// Android Studio önizlemesi: dört element kartı
@Preview(showBackground = true)
@Composable
private fun ElementCardPreview() {
    // Ateş temasıyla göster
    YakamozTheme(appTheme = AppTheme.FIRE) {
        // Kartları alt alta diz
        Column(verticalArrangement = Arrangement.spacedBy(YakamozTheme.spacing.small)) {
            // Her element için bir kart, ilki seçili
            Element.entries.forEachIndexed { index, element ->
                // Element kartı
                ElementCard(element = element, selected = index == 0, onClick = {})
            }
        }
    }
}
