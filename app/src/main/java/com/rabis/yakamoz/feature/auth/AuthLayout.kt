package com.rabis.yakamoz.feature.auth

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.scene.ThemeScene
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.ui.SceneTextScrim

// Giriş ve kayıt ekranlarının ortak arka planı: seçili temanın yaşayan sahnesi.
// AuthNavHost içinde bir kez kullanılır, böylece ekranlar arası geçişte sahne baştan başlamaz.
@Composable
fun AuthBackground(
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier,
    // Arka planın üzerine çizilecek ekranlar
    content: @Composable () -> Unit
) {
    // Zemin rengini ve varsayılan yazı rengini (onBackground) sağlayan yüzey
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        // Sahneyi ve içeriği üst üste koy
        Box(modifier = Modifier.fillMaxSize()) {
            // Arkada temanın yaşayan sahnesi (Su temasında yakamoz ışıkları)
            ThemeScene()
            // Önde ekran içeriği
            content()
        }
    }
}

// Giriş ve kayıt ekranlarının ortak düzeni: üstte "Yakamoz" ve slogan, ortada form kartı, altında bağlantı.
// İçerik ekrandan kısaysa dikeyde ortalanır, uzunsa (ör. klavye açıkken) kaydırılabilir.
@Composable
fun AuthFormLayout(
    // Kartın başlığı (ör. "Giriş yap")
    @StringRes titleRes: Int,
    // Kart başlığının altındaki kısa açıklama
    @StringRes subtitleRes: Int,
    // Kartın altında, arka planın üzerinde duran içerik (ör. "Kayıt ol" bağlantısı)
    footer: @Composable ColumnScope.() -> Unit,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier,
    // Kartın içindeki form alanları ve butonlar
    content: @Composable ColumnScope.() -> Unit
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Kullanılabilir yüksekliği öğrenmek için kısıtları okuyan kutu
    BoxWithConstraints(
        // Sistem çubukları, ekran çentiği ve klavye için boşluk bırak
        modifier = modifier
            // Tüm alanı kapla
            .fillMaxSize()
            // Güvenli çizim alanı (durum çubuğu, gezinme çubuğu, ekran çentiği, klavye) kadar içeri çekil
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Ögeleri alt alta dizen, kaydırılabilir sütun
        Column(
            // Sütunun yerleşim ayarları
            modifier = Modifier
                // İçerik sığmazsa kaydırılabilsin
                .verticalScroll(rememberScrollState())
                // En az ekran yüksekliği kadar olsun, böylece kısa içerik ortalanabilir
                .heightIn(min = maxHeight)
                // Ekran genişliğini kapla
                .fillMaxWidth()
                // Kenarlardan boşluk (yatay boşluk tüm ekranlarda aynı)
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.large),
            // Ögeleri yatayda ortala
            horizontalAlignment = Alignment.CenterHorizontally,
            // Ögeleri dikeyde ortala ve aralarına büyük boşluk koy
            verticalArrangement = Arrangement.spacedBy(spacing.large, Alignment.CenterVertically)
        ) {
            // Marka bölümü sahnenin doğrudan üstünde durduğu için yumuşak koruyucu zemin üzerinde
            SceneTextScrim {
                // Başlık ve slogan
                Column(
                    // Ögeleri yatayda ortala
                    horizontalAlignment = Alignment.CenterHorizontally,
                    // Başlık ile slogan arasına küçük boşluk
                    verticalArrangement = Arrangement.spacedBy(spacing.small)
                ) {
                    // Büyük "Yakamoz" başlığı, ana renkte
                    Text(
                        // Uygulamanın adı
                        text = stringResource(R.string.app_name),
                        // Büyük gösterim yazı stili
                        style = MaterialTheme.typography.displayMedium,
                        // Ana renk (koruyucu zemin üzerinde 4.5:1 kontrast kontrol edildi)
                        color = MaterialTheme.colorScheme.primary
                    )
                    // Slogan: "Birlikte odaklan, birlikte parla."
                    Text(
                        // Slogan metni
                        text = stringResource(R.string.auth_slogan),
                        // Gövde yazı stili
                        style = MaterialTheme.typography.bodyLarge,
                        // Zemin üzerindeki yazı rengi (koruyucu zemin üzerinde kontrast kontrol edildi)
                        color = MaterialTheme.colorScheme.onBackground,
                        // Birden fazla satıra bölünürse ortalı kalsın
                        textAlign = TextAlign.Center
                    )
                }
            }
            // Form alanlarını taşıyan bento kart
            Card(
                // Kart ekran genişliğini kaplasın
                modifier = Modifier.fillMaxWidth(),
                // Büyük bento kart şekli (20dp köşe)
                shape = MaterialTheme.shapes.large,
                // Opak kart zemini, ışıklar kartın arkasından görünmez
                colors = CardDefaults.cardColors(
                    // Kart zemini
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    // Kart üzerindeki yazı rengi
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            ) {
                // Kartın içindeki ögeler
                Column(
                    // Kartın iç boşluğu
                    modifier = Modifier.padding(spacing.large),
                    // Ögeler arasına standart boşluk
                    verticalArrangement = Arrangement.spacedBy(spacing.medium)
                ) {
                    // Kart başlığı (ör. "Giriş yap")
                    Text(text = stringResource(titleRes), style = MaterialTheme.typography.titleLarge)
                    // Kart açıklaması, ikincil yazı renginde
                    Text(
                        // Açıklama metni
                        text = stringResource(subtitleRes),
                        // Gövde yazı stili
                        style = MaterialTheme.typography.bodyMedium,
                        // İkincil yazı rengi (kart zemini üzerinde kontrast kontrol edildi)
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    // Ekranın verdiği form içeriği
                    content()
                }
            }
            // Kartın altındaki içerik (ör. "Kayıt ol" bağlantısı) de sahnenin üstünde, koruyucu zemin üzerinde
            SceneTextScrim {
                // Alt içerik ortalı dursun
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // Ekranın verdiği alt içerik
                    footer()
                }
            }
        }
    }
}
