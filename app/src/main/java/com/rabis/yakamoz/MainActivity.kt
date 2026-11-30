package com.rabis.yakamoz

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.theme.isDark
import com.rabis.yakamoz.domain.model.AppTheme
import dagger.hilt.android.AndroidEntryPoint

// Hilt'in bu aktiviteye ve içindeki ekranlara bağımlılık verebilmesini sağlar
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    // Hilt'in oluşturduğu MainViewModel. Ekran döndürülse bile aynı nesne kalır.
    private val viewModel: MainViewModel by viewModels()

    // Aktivite oluşturulduğunda çalışır
    override fun onCreate(savedInstanceState: Bundle?) {
        // Android'in kendi hazırlık işlerini yapmasına izin ver
        super.onCreate(savedInstanceState)
        // İçeriğin durum çubuğunun ve gezinme çubuğunun arkasına kadar uzanmasını sağla
        enableEdgeToEdge()
        // Compose ile ekran içeriğini belirle
        setContent {
            // Seçili temayı, ekranın yaşam döngüsüne uygun şekilde dinle
            val appTheme by viewModel.appTheme.collectAsStateWithLifecycle()
            // Tema diskten okunduysa ekranı çiz, okunmadıysa (birkaç milisaniye) hiçbir şey çizme
            appTheme?.let { theme ->
                // Tema her değiştiğinde durum çubuğu ikonlarının rengini güncelle
                DisposableEffect(theme) {
                    // Koyu temada açık ikonlar, açık temada koyu ikonlar kullan
                    val barStyle = if (theme.isDark) {
                        // Koyu zemin için şeffaf ve açık ikonlu çubuk
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        // Açık zemin için şeffaf ve koyu ikonlu çubuk
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                    // Seçilen çubuk stilini durum ve gezinme çubuklarına uygula
                    enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
                    // Bu etkinin temizlenmesi gereken bir şey yok
                    onDispose { }
                }
                // Tüm ekranı seçili temayla çiz
                YakamozTheme(appTheme = theme) {
                    // Geçici tema deneme ekranı
                    ThemeDemoScreen(
                        // Şu an seçili tema
                        selectedTheme = theme,
                        // Butona basılınca yeni temayı kaydet
                        onThemeSelected = viewModel::setTheme
                    )
                }
            }
        }
    }
}

// GEÇİCİ: Temaları denemek için basit ekran. Gerçek ayarlar ekranı yapılınca silinecek.
@Composable
private fun ThemeDemoScreen(
    // Şu an seçili tema (bu temanın butonu dolu görünür)
    selectedTheme: AppTheme,
    // Bir tema butonuna basıldığında çağrılır
    onThemeSelected: (AppTheme) -> Unit,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Temanın ek renklerine kısa erişim
    val extendedColors = YakamozTheme.extendedColors
    // Ekranın temel iskeleti, zemin rengini temadan alır
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        // Ögeleri alt alta dizen sütun
        Column(
            // Sistem çubuklarına çarpmamak için iç boşluk bırak ve kenarlardan boşluk ver
            modifier = Modifier
                // İskeletin verdiği güvenli alan boşluğu
                .padding(innerPadding)
                // Ekran kenarlarından standart boşluk
                .padding(spacing.medium),
            // Ögeler arasına standart boşluk koy
            verticalArrangement = Arrangement.spacedBy(spacing.medium)
        ) {
            // Ekran başlığı
            Text(
                // "Tema seç" metni
                text = stringResource(R.string.theme_demo_title),
                // Büyük başlık stili
                style = MaterialTheme.typography.headlineMedium
            )
            // Temanın yüzey rengini ve köşe yuvarlaklığını gösteren örnek kart
            Card(
                // Kart ekran genişliğini kaplasın
                modifier = Modifier.fillMaxWidth(),
                // Büyük bento kart şekli (20dp köşe)
                shape = MaterialTheme.shapes.large
            ) {
                // Kartın içeriği
                Column(
                    // Kartın iç boşluğu
                    modifier = Modifier.padding(spacing.medium),
                    // Kart içindeki ögeler arası küçük boşluk
                    verticalArrangement = Arrangement.spacedBy(spacing.small)
                ) {
                    // Kart başlığı
                    Text(
                        // "Örnek kart" metni
                        text = stringResource(R.string.theme_demo_card_title),
                        // Başlık stili
                        style = MaterialTheme.typography.titleMedium
                    )
                    // Kart açıklaması
                    Text(
                        // Açıklama metni
                        text = stringResource(R.string.theme_demo_card_body),
                        // Gövde metni stili
                        style = MaterialTheme.typography.bodyMedium
                    )
                    // Vurgu rengini gösteren küçük rozet
                    Surface(
                        // Rozet zemini temanın vurgu rengi
                        color = extendedColors.accent,
                        // Rozet üzerindeki yazı rengi
                        contentColor = extendedColors.onAccent,
                        // Küçük köşe yuvarlaklığı
                        shape = MaterialTheme.shapes.small
                    ) {
                        // Rozet yazısı
                        Text(
                            // "Vurgu rengi" metni
                            text = stringResource(R.string.theme_demo_accent),
                            // Rozetin iç boşluğu
                            modifier = Modifier.padding(
                                // Yatay boşluk
                                horizontal = spacing.small,
                                // Dikey boşluk
                                vertical = spacing.extraSmall
                            ),
                            // Küçük etiket stili
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
            // Her tema için bir buton oluştur
            AppTheme.entries.forEach { theme ->
                // Butonda yazacak tema adı
                val label = stringResource(theme.labelRes)
                // Seçili tema dolu butonla, diğerleri çerçeveli butonla gösterilir
                if (theme == selectedTheme) {
                    // Seçili temanın dolu butonu
                    Button(
                        // Basılınca bu temayı seç
                        onClick = { onThemeSelected(theme) },
                        // Buton ekran genişliğini kaplasın
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Buton yazısı
                        Text(text = label)
                    }
                } else {
                    // Seçili olmayan temanın çerçeveli butonu
                    OutlinedButton(
                        // Basılınca bu temayı seç
                        onClick = { onThemeSelected(theme) },
                        // Buton ekran genişliğini kaplasın
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Buton yazısı
                        Text(text = label)
                    }
                }
            }
        }
    }
}

// GEÇİCİ: Her temanın strings.xml'deki adını verir
private val AppTheme.labelRes: Int
    // Dönen değer bir metin kaynağı kimliğidir
    @StringRes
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

// Android Studio'da ekranı uygulamayı çalıştırmadan görmek için önizleme
@Preview(showBackground = true)
@Composable
private fun ThemeDemoScreenPreview() {
    // Önizlemeyi Hava Gökyüzü temasıyla göster
    YakamozTheme(appTheme = AppTheme.AIR_SKY) {
        // Seçili tema Hava Gökyüzü, butonlar önizlemede bir şey yapmaz
        ThemeDemoScreen(selectedTheme = AppTheme.AIR_SKY, onThemeSelected = {})
    }
}
