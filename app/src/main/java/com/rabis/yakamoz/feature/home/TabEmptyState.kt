package com.rabis.yakamoz.feature.home

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.util.rememberAnimationsEnabled
import kotlin.math.PI
import kotlin.math.sin

// Boş sekmede "yakında" bölümünde gösterilen tek bir özellik
data class UpcomingFeature(
    // Özelliğin adı
    @StringRes val titleRes: Int,
    // Özelliğin kısa açıklaması
    @StringRes val bodyRes: Int
)

// Henüz içi dolmamış sekmelerin ortak boş durum ekranı.
// Üstte çizimli büyük bir bento kart, altında "Yakında" etiketi ve gelecek özelliklerin küçük kartları bulunur.
// Kartlar sekme ilk açıldığında sırayla belirir. Sekmeye geri dönüldüğünde animasyon tekrar oynamaz.
@Composable
fun TabEmptyState(
    // Başlık
    @StringRes titleRes: Int,
    // Açıklama
    @StringRes bodyRes: Int,
    // Gelecek özellikler (ikişerli satırlara dizilir, tek kalan tam genişlik olur)
    upcoming: List<UpcomingFeature>,
    // Büyük kartın üstündeki çizim (verilen Modifier çizimin boyutunu belirler)
    illustration: @Composable (Modifier) -> Unit,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier,
    // Büyük kartın üstünde gösterilecek isteğe bağlı başlık (ör. selamlama). Verilmezse gösterilmez.
    header: (@Composable () -> Unit)? = null
) {
    // Başlık varsa diğer ögeler sırada bir adım geriden gelir
    val orderOffset = if (header != null) 1 else 0
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Telefonda animasyonlar açık mı
    val animationsEnabled = rememberAnimationsEnabled()
    // Bu sekmenin kartları daha önce gösterildi mi. Sekme durumu saklandığı için dönüşte de hatırlanır.
    val alreadyShown = rememberSaveable { mutableStateOf(false) }
    // Kartlar baştan görünür mü başlasın (daha önce gösterildiyse veya animasyon kapalıysa evet)
    val startVisible = remember { alreadyShown.value || !animationsEnabled }
    // Ekran çizildikten sonra "gösterildi" olarak işaretle
    SideEffect { alreadyShown.value = true }
    // Ögeleri alt alta dizen, kaydırılabilir sütun
    Column(
        // Sütunun yerleşim ayarları
        modifier = modifier
            // Tüm alanı kapla
            .fillMaxSize()
            // İçerik ekrana sığmazsa kaydırılabilsin
            .verticalScroll(rememberScrollState())
            // Ekran kenarlarından boşluk (yatay boşluk tüm ekranlarda aynı)
            .padding(horizontal = spacing.screenHorizontal, vertical = spacing.medium),
        // Ögeler arasına standart boşluk koy
        verticalArrangement = Arrangement.spacedBy(spacing.medium)
    ) {
        // İsteğe bağlı başlık (sırada ilk)
        if (header != null) {
            // Başlık da diğer ögeler gibi belirerek gelir
            StaggeredAppear(index = 0, startVisible = startVisible) {
                // Başlığın kendisi
                header()
            }
        }
        // Büyük kart: çizim, başlık ve açıklama
        StaggeredAppear(index = orderOffset, startVisible = startVisible) {
            // Büyük bento kart
            Card(
                // Kart ekran genişliğini kaplasın
                modifier = Modifier.fillMaxWidth(),
                // Büyük bento kart şekli (20dp köşe)
                shape = MaterialTheme.shapes.large,
                // Kartın zemini, temanın standart kart tonu
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
            ) {
                // Kartın içeriği
                Column(
                    // Kartın iç boşluğu
                    modifier = Modifier.padding(spacing.large),
                    // Ögeler arasına küçük boşluk
                    verticalArrangement = Arrangement.spacedBy(spacing.small)
                ) {
                    // Sekmeye özel çizim
                    illustration(
                        // Çizim kartın genişliğini kaplar, yüksekliği sabittir
                        Modifier
                            // Genişlik
                            .fillMaxWidth()
                            // Yükseklik
                            .height(ILLUSTRATION_HEIGHT)
                            // Çizim ile başlık arasında biraz nefes payı
                            .padding(bottom = spacing.medium)
                    )
                    // Başlık
                    Text(text = stringResource(titleRes), style = MaterialTheme.typography.headlineSmall)
                    // Açıklama, ikincil yazı rengiyle
                    Text(
                        // Açıklama metni
                        text = stringResource(bodyRes),
                        // Gövde metni stili
                        style = MaterialTheme.typography.bodyMedium,
                        // İkincil yazı rengi (kart zemini üzerinde kontrast kontrol edildi)
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        // "Yakında" etiketi (büyük karttan sonra). Opak bir kapsül olduğu için sahne üstünde de okunur.
        StaggeredAppear(index = 1 + orderOffset, startVisible = startVisible) {
            // Vurgu renginde küçük kapsül
            Surface(
                // Vurgu kutusu zemini
                color = YakamozTheme.extendedColors.accentContainer,
                // Vurgu kutusu üzerindeki yazı rengi
                contentColor = YakamozTheme.extendedColors.onAccentContainer,
                // Küçük köşe yuvarlaklığı
                shape = MaterialTheme.shapes.small
            ) {
                // "Yakında"
                Text(
                    // Etiket metni
                    text = stringResource(R.string.empty_state_coming_soon),
                    // Kapsülün iç boşluğu
                    modifier = Modifier.padding(horizontal = spacing.small, vertical = spacing.extraSmall),
                    // Küçük etiket stili
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
        // Gelecek özellikleri ikişerli satırlara böl
        upcoming.chunked(UPCOMING_PER_ROW).forEachIndexed { rowIndex, rowItems ->
            // Bir satır: kartlar yan yana, hepsi en uzun kart kadar yüksek
            Row(
                // Satır genişliği tam, yüksekliği en uzun karta göre
                modifier = Modifier
                    // Tam genişlik
                    .fillMaxWidth()
                    // Kartların boyu eşit olsun diye satır boyu en uzun içeriğe göre ölçülür
                    .height(IntrinsicSize.Min),
                // Kartlar arasına standart boşluk
                horizontalArrangement = Arrangement.spacedBy(spacing.medium)
            ) {
                // Satırdaki her kart
                rowItems.forEachIndexed { itemIndex, feature ->
                    // Kartın genel sırası (önce başlık, büyük kart ve etiket geldiği için onlardan sonra başlar)
                    val order = 2 + orderOffset + rowIndex * UPCOMING_PER_ROW + itemIndex
                    // Kart sırası gelince belirir
                    StaggeredAppear(
                        // Sıra
                        index = order,
                        // Baştan görünür mü
                        startVisible = startVisible,
                        // Satırdaki boşluğu eşit paylaş ve satır boyunca uzan
                        modifier = Modifier
                            // Genişliği eşit paylaş
                            .weight(1f)
                            // Satırın yüksekliğini kapla
                            .fillMaxHeight()
                    ) {
                        // Özellik kartı
                        UpcomingFeatureCard(feature = feature, modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}

// "Yakında" bölümündeki küçük bento kart
@Composable
private fun UpcomingFeatureCard(
    // Gösterilecek özellik
    feature: UpcomingFeature,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Küçük bento kart
    Card(
        // Görünüm ayarları
        modifier = modifier,
        // Standart bento kart şekli (16dp köşe)
        shape = MaterialTheme.shapes.medium,
        // Kartın zemini, büyük karttan bir ton belirgin
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        // Kartın içeriği
        Column(
            // Kartın iç boşluğu
            modifier = Modifier.padding(spacing.medium),
            // Başlık ile açıklama arasına çok küçük boşluk
            verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)
        ) {
            // Özelliğin adı
            Text(text = stringResource(feature.titleRes), style = MaterialTheme.typography.titleSmall)
            // Özelliğin açıklaması
            Text(
                // Açıklama metni
                text = stringResource(feature.bodyRes),
                // Küçük gövde metni stili
                style = MaterialTheme.typography.bodySmall,
                // İkincil yazı rengi (kart zemini üzerinde kontrast kontrol edildi)
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// İçeriği sırasına göre biraz gecikmeyle, aşağıdan kayarak ve belirerek gösterir
@Composable
private fun StaggeredAppear(
    // Kaçıncı sırada belirecek (gecikme buna göre hesaplanır)
    index: Int,
    // Animasyonsuz, baştan görünür mü başlasın
    startVisible: Boolean,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier,
    // Gösterilecek içerik
    content: @Composable () -> Unit
) {
    // Görünürlük durumu: başlangıç değeri verilir, hedef her zaman "görünür"dür
    val visibleState = remember { MutableTransitionState(startVisible).apply { targetState = true } }
    // Sıraya göre gecikme
    val delayMillis = index * STAGGER_DELAY_MILLIS
    // Görünürlük animasyonu
    AnimatedVisibility(
        // Görünürlük durumu
        visibleState = visibleState,
        // Görünüm ayarları
        modifier = modifier,
        // Belirme: solukluktan netliğe ve biraz aşağıdan yukarı
        enter = fadeIn(tween(durationMillis = APPEAR_MILLIS, delayMillis = delayMillis)) +
            // Kendi yüksekliğinin dörtte biri kadar aşağıdan başla
            slideInVertically(tween(durationMillis = APPEAR_MILLIS, delayMillis = delayMillis)) { height -> height / 4 }
    ) {
        // İçerik
        content()
    }
}

// Sonsuz döngüde 0'dan 1'e düzgünce ilerleyen değer. Çizimlerin yavaş hareketleri bununla yapılır.
// Telefonda animasyonlar kapalıysa sabit 0 döner, böylece çizim hareketsiz kalır.
// Değer çizim sırasında okunduğunda ekran yeniden kurulmaz, sadece yeniden çizilir.
@Composable
fun rememberLoopProgress(
    // Bir turun süresi (milisaniye)
    durationMillis: Int
): State<Float> {
    // Telefonda animasyonlar açık mı
    val animationsEnabled = rememberAnimationsEnabled()
    // Animasyon kapalıysa sabit değer döndür
    if (!animationsEnabled) {
        // Hiç değişmeyen 0 değeri
        return remember { mutableFloatStateOf(0f) }
    }
    // Sonsuz tekrarlanan animasyon
    return rememberInfiniteTransition(label = "emptyStateLoop").animateFloat(
        // Başlangıç
        initialValue = 0f,
        // Bitiş
        targetValue = 1f,
        // Sabit hızda ilerle, sona gelince baştan başla
        animationSpec = infiniteRepeatable(tween(durationMillis = durationMillis, easing = LinearEasing)),
        // Android Studio animasyon aracında görünen ad
        label = "emptyStateLoopProgress"
    )
}

// Döngü ilerlemesinden -1 ile 1 arasında yumuşak bir dalga üretir.
// phase (0-1) aynı döngüdeki farklı parçaların farklı anlarda hareket etmesini sağlar.
fun loopWave(progress: Float, phase: Float = 0f): Float =
    // Tam bir sinüs turu
    sin((progress + phase) * 2f * PI.toFloat())

// Bir satırdaki "yakında" kartı sayısı
private const val UPCOMING_PER_ROW = 2

// Her kartın bir öncekinden ne kadar sonra belirmeye başladığı (milisaniye)
private const val STAGGER_DELAY_MILLIS = 70

// Bir kartın belirme süresi (milisaniye)
private const val APPEAR_MILLIS = 320

// Büyük karttaki çizimin yüksekliği
private val ILLUSTRATION_HEIGHT = 168.dp
