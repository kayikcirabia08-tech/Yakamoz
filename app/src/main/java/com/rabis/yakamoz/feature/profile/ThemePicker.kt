package com.rabis.yakamoz.feature.profile

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.theme.previewColors
import com.rabis.yakamoz.core.ui.pressScale
import com.rabis.yakamoz.domain.model.AppTheme

// Beş temayı küçük önizlemelerle gösteren, yatay kaydırılabilir tema seçici.
// Her önizleme, o an hangi tema seçili olursa olsun kendi temasının renkleriyle çizilir.
@Composable
fun ThemePicker(
    // Seçili tema (henüz okunmadıysa null, o zaman hiçbiri işaretli görünmez)
    selectedTheme: AppTheme?,
    // Bir temaya basılınca çağrılır
    onThemeSelected: (AppTheme) -> Unit,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier,
    // Satırın başındaki ve sonundaki boşluk (kaydırınca içerikle birlikte kayar)
    contentPadding: PaddingValues = PaddingValues()
) {
    // Önizlemeleri yan yana dizen satır
    Row(
        // Satırın yerleşim ayarları
        modifier = modifier
            // Sığmayan önizlemeler yana kaydırılabilsin
            .horizontalScroll(rememberScrollState())
            // Kenar boşluğu kaydırılan içeriğin parçası olsun
            .padding(contentPadding)
            // Ekran okuyucuya bunların tek seçimli bir grup olduğunu söyle
            .selectableGroup(),
        // Önizlemeler arasına küçük boşluk
        horizontalArrangement = Arrangement.spacedBy(YakamozTheme.spacing.small)
    ) {
        // Her tema için bir önizleme
        AppTheme.entries.forEach { theme ->
            // Tek tema önizlemesi
            ThemeOption(
                // Tema
                theme = theme,
                // Seçili mi
                selected = theme == selectedTheme,
                // Basılınca bu temayı seç
                onClick = { onThemeSelected(theme) }
            )
        }
    }
}

// Tek bir temanın önizlemesi ve adı.
// İçinde o temanın zemini, küçük bir bento kart, ana renkte bir kapsül ve vurgu renginde bir nokta vardır.
@Composable
private fun ThemeOption(
    // Önizlenen tema
    theme: AppTheme,
    // Seçili mi
    selected: Boolean,
    // Basılınca çağrılır
    onClick: () -> Unit
) {
    // Bu temanın kendi renkleri
    val colors = theme.previewColors
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Çerçeve rengi: seçiliyse ana renk, değilse silik çerçeve rengi (geçiş yumuşak)
    val borderColor by animateColorAsState(
        // Hedef renk
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        // Android Studio animasyon aracında görünen ad
        label = "themeBorderColor"
    )
    // Çerçeve kalınlığı: seçiliyse kalın
    val borderWidth by animateDpAsState(
        // Hedef kalınlık
        targetValue = if (selected) SELECTED_BORDER_WIDTH else UNSELECTED_BORDER_WIDTH,
        // Android Studio animasyon aracında görünen ad
        label = "themeBorderWidth"
    )
    // Boy: seçili olmayanlar biraz küçük durur, seçilince yerine oturur
    val scale by animateFloatAsState(
        // Hedef boy
        targetValue = if (selected) 1f else UNSELECTED_SCALE,
        // Android Studio animasyon aracında görünen ad
        label = "themeScale"
    )
    // Basılma bilgisini yayan kaynak (seçim ve basılma animasyonu aynı kaynağı paylaşır)
    val interactionSource = remember { MutableInteractionSource() }
    // Önizleme ve ad alt alta
    Column(
        // Sütunun yerleşim ayarları
        modifier = Modifier
            // Sabit genişlik
            .width(TILE_WIDTH)
            // Basılınca hafifçe küçül
            .pressScale(interactionSource)
            // Basma efekti köşeleri taşmasın
            .clip(MaterialTheme.shapes.medium)
            // Tek seçimli düğme gibi davran (ekran okuyucu "seçili" olduğunu söyler)
            .selectable(
                // Seçili mi
                selected = selected,
                // Basılma bilgisinin kaynağı
                interactionSource = interactionSource,
                // Material dokunma dalgası
                indication = ripple(),
                // Ekran okuyucuya tek seçimli düğme olduğunu söyle
                role = Role.RadioButton,
                // Basılınca
                onClick = onClick
            )
            // Basma alanının iç boşluğu
            .padding(vertical = spacing.extraSmall),
        // Ögeleri yatayda ortala
        horizontalAlignment = Alignment.CenterHorizontally,
        // Önizleme ile ad arasına küçük boşluk
        verticalArrangement = Arrangement.spacedBy(spacing.small)
    ) {
        // Önizleme kutusu
        Box(
            // Kutunun yerleşim ayarları
            modifier = Modifier
                // Tam genişlik
                .fillMaxWidth()
                // Sabit yükseklik
                .height(TILE_HEIGHT)
                // Seçime göre boy (çizim katmanında, ekran yeniden kurulmaz)
                .graphicsLayer {
                    // Yatay boy
                    scaleX = scale
                    // Dikey boy
                    scaleY = scale
                }
                // Dış çerçeve
                .border(width = borderWidth, color = borderColor, shape = MaterialTheme.shapes.medium)
                // Çerçeve ile önizleme arasında ince boşluk
                .padding(TILE_BORDER_GAP)
                // Önizlemenin köşeleri
                .clip(MaterialTheme.shapes.small)
                // Temanın zemin rengi
                .background(colors.background)
                // Önizlemenin iç boşluğu
                .padding(spacing.small)
        ) {
            // Küçük bento kart: iki yazı satırı
            Column(
                // Kartın yerleşim ayarları
                modifier = Modifier
                    // Tam genişlik
                    .fillMaxWidth()
                    // Küçük köşe yuvarlaklığı
                    .clip(MaterialTheme.shapes.extraSmall)
                    // Temanın kart zemini
                    .background(colors.surfaceContainer)
                    // Kartın iç boşluğu
                    .padding(spacing.extraSmall + spacing.extraSmall / 2),
                // Satırlar arasına çok küçük boşluk
                verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)
            ) {
                // Başlık satırını temsil eden çizgi
                PreviewLine(widthFraction = 0.8f, color = colors.onSurface)
                // İkincil yazı satırını temsil eden çizgi
                PreviewLine(widthFraction = 0.5f, color = colors.onSurfaceVariant)
            }
            // Altta ana renkte kapsül ve vurgu renginde nokta
            Row(
                // Kutunun sol altına yerleş
                modifier = Modifier.align(Alignment.BottomStart),
                // Dikeyde ortala
                verticalAlignment = Alignment.CenterVertically,
                // Aralarına çok küçük boşluk
                horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall)
            ) {
                // Ana renk kapsülü (buton gibi)
                Box(
                    // Kapsülün boyutu ve rengi
                    modifier = Modifier
                        // Boyut
                        .size(width = PILL_WIDTH, height = PILL_HEIGHT)
                        // Tam yuvarlak uçlar
                        .clip(CircleShape)
                        // Temanın ana rengi
                        .background(colors.primary)
                )
                // Vurgu rengi noktası
                Box(
                    // Noktanın boyutu ve rengi
                    modifier = Modifier
                        // Boyut
                        .size(PILL_HEIGHT)
                        // Daire
                        .clip(CircleShape)
                        // Temanın vurgu rengi
                        .background(colors.accent)
                )
            }
            // Seçiliyse sağ altta onay işareti belirir.
            // Tam adıyla çağrılır, çünkü dıştaki Column yüzünden Kotlin Column'a özel sürümü seçmeye çalışır.
            androidx.compose.animation.AnimatedVisibility(
                // Sadece seçiliyken görünür
                visible = selected,
                // Kutunun sağ altına yerleş
                modifier = Modifier.align(Alignment.BottomEnd),
                // Büyüyerek ve belirerek gel
                enter = scaleIn() + fadeIn(),
                // Küçülerek ve solarak git
                exit = scaleOut() + fadeOut()
            ) {
                // Ana renkte daire içinde onay işareti
                Box(
                    // Dairenin boyutu ve rengi
                    modifier = Modifier
                        // Boyut
                        .size(CHECK_CIRCLE_SIZE)
                        // Daire
                        .clip(CircleShape)
                        // Uygulamanın şu anki ana rengi (onay işareti onPrimary ile okunur)
                        .background(MaterialTheme.colorScheme.primary),
                    // İkonu ortala
                    contentAlignment = Alignment.Center
                ) {
                    // Onay işareti
                    Icon(
                        // İkon dosyası
                        painter = painterResource(R.drawable.ic_check),
                        // Seçili olma bilgisi zaten ekran okuyucuya söyleniyor
                        contentDescription = null,
                        // Ana renk üzerindeki ikon rengi
                        tint = MaterialTheme.colorScheme.onPrimary,
                        // İkon boyutu
                        modifier = Modifier.size(CHECK_ICON_SIZE)
                    )
                }
            }
        }
        // Temanın adı
        Text(
            // Ad metni
            text = stringResource(theme.labelRes),
            // Küçük etiket stili
            style = MaterialTheme.typography.labelMedium,
            // Seçiliyse ana renk, değilse ikincil yazı rengi (ikisi de kart zemininde kontrast kontrol edildi)
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            // Ortalanmış yazı
            textAlign = TextAlign.Center,
            // "Hava: Alacakaranlık" gibi uzun adlar iki satıra insin
            maxLines = 2,
            // Tüm adlar aynı yükseklikte dursun
            minLines = 2
        )
    }
}

// Önizlemedeki yazı satırını temsil eden yuvarlak uçlu çizgi
@Composable
private fun PreviewLine(
    // Kart genişliğinin ne kadarını kaplasın (0-1)
    widthFraction: Float,
    // Çizginin rengi
    color: Color
) {
    // Çizgi
    Box(
        // Çizginin boyutu ve rengi
        modifier = Modifier
            // Genişlik
            .fillMaxWidth(widthFraction)
            // Kalınlık
            .height(PREVIEW_LINE_HEIGHT)
            // Yuvarlak uçlar
            .clip(CircleShape)
            // Renk
            .background(color)
    )
}

// Her temanın strings.xml'deki adı
@get:StringRes
private val AppTheme.labelRes: Int
    // Temaya göre doğru metni seç
    get() = when (this) {
        // "Ateş"
        AppTheme.FIRE -> R.string.theme_fire
        // "Toprak"
        AppTheme.EARTH -> R.string.theme_earth
        // "Su"
        AppTheme.WATER -> R.string.theme_water
        // "Hava: Alacakaranlık"
        AppTheme.AIR_DUSK -> R.string.theme_air_dusk
        // "Hava: Gökyüzü"
        AppTheme.AIR_SKY -> R.string.theme_air_sky
    }

// Önizleme kartının genişliği
private val TILE_WIDTH = 88.dp

// Önizleme kutusunun yüksekliği
private val TILE_HEIGHT = 76.dp

// Seçili önizlemenin çerçeve kalınlığı
private val SELECTED_BORDER_WIDTH = 2.dp

// Seçili olmayan önizlemenin çerçeve kalınlığı
private val UNSELECTED_BORDER_WIDTH = 1.dp

// Çerçeve ile önizleme arasındaki ince boşluk
private val TILE_BORDER_GAP = 3.dp

// Önizlemedeki yazı çizgilerinin kalınlığı
private val PREVIEW_LINE_HEIGHT = 5.dp

// Ana renk kapsülünün genişliği
private val PILL_WIDTH = 24.dp

// Ana renk kapsülünün yüksekliği ve vurgu noktasının çapı
private val PILL_HEIGHT = 10.dp

// Onay dairesinin çapı
private val CHECK_CIRCLE_SIZE = 18.dp

// Onay işaretinin boyutu
private val CHECK_ICON_SIZE = 14.dp

// Seçili olmayan önizlemelerin boyu (1 tam boydur)
private const val UNSELECTED_SCALE = 0.94f
