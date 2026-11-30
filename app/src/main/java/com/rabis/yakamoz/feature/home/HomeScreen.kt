package com.rabis.yakamoz.feature.home

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.domain.model.AppTheme

// GEÇİCİ ana ekran: oturum açıldıktan sonra görünür. Alt navigasyon gelince yeniden yazılacak.
@Composable
fun HomeScreen(
    // Hilt'in oluşturduğu ViewModel
    viewModel: HomeViewModel = hiltViewModel()
) {
    // Ekran durumunu yaşam döngüsüne uygun şekilde dinle
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // Ekranı çiz
    HomeContent(
        // Güncel durum
        state = uiState,
        // Tema butonu
        onThemeSelected = viewModel::onThemeSelected,
        // Çıkış butonu
        onSignOutClick = viewModel::onSignOutClick
    )
}

// Ana ekranın görünümü. ViewModel bilmez, bu sayede önizlemede de çizilebilir.
@Composable
private fun HomeContent(
    // Ekran durumu
    state: HomeUiState,
    // Bir tema butonuna basılınca çağrılır
    onThemeSelected: (AppTheme) -> Unit,
    // Çıkış butonuna basılınca çağrılır
    onSignOutClick: () -> Unit,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Temanın ek renklerine kısa erişim
    val extendedColors = YakamozTheme.extendedColors
    // Ekranın temel iskeleti
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        // Ögeleri alt alta dizen, kaydırılabilir sütun
        Column(
            // Sütunun yerleşim ayarları
            modifier = Modifier
                // Sistem çubuklarına çarpmamak için iskeletin verdiği boşluk
                .padding(innerPadding)
                // İçerik ekrana sığmazsa kaydırılabilsin
                .verticalScroll(rememberScrollState())
                // Ekran kenarlarından standart boşluk
                .padding(spacing.medium),
            // Ögeler arasına standart boşluk koy
            verticalArrangement = Arrangement.spacedBy(spacing.medium)
        ) {
            // Ekran başlığı: "Hoş geldin"
            Text(text = stringResource(R.string.home_title), style = MaterialTheme.typography.headlineMedium)
            // Kullanıcının e-postası okunduysa göster
            state.email?.let { email ->
                // "ornek@mail.com olarak giriş yaptın"
                Text(
                    // E-postayı metnin içine yerleştir
                    text = stringResource(R.string.home_signed_in_as, email),
                    // İkincil yazı rengi
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // E-posta doğrulanmadıysa bilgi kartını göster (girişi engellemez)
                if (!state.isEmailVerified) {
                    // Bilgi kartı, ikincil kutu renginde
                    Card(
                        // Kart ekran genişliğini kaplasın
                        modifier = Modifier.fillMaxWidth(),
                        // Kartın zemin ve yazı renkleri
                        colors = CardDefaults.cardColors(
                            // Kart zemini
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            // Kart üzerindeki yazı
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    ) {
                        // "Doğrulama e-postası ... adresine gönderildi" mesajı
                        Text(
                            // E-postayı metnin içine yerleştir
                            text = stringResource(R.string.home_verify_email_info, email),
                            // Kartın iç boşluğu
                            modifier = Modifier.padding(spacing.medium),
                            // Gövde metni stili
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
            // Tema bölümü başlığı: "Tema seç"
            Text(text = stringResource(R.string.theme_demo_title), style = MaterialTheme.typography.titleMedium)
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
                    // Kart başlığı: "Örnek kart"
                    Text(text = stringResource(R.string.theme_demo_card_title), style = MaterialTheme.typography.titleMedium)
                    // Kart açıklaması
                    Text(text = stringResource(R.string.theme_demo_card_body), style = MaterialTheme.typography.bodyMedium)
                    // Vurgu rengini gösteren küçük rozet
                    Surface(
                        // Rozet zemini temanın vurgu rengi
                        color = extendedColors.accent,
                        // Rozet üzerindeki yazı rengi
                        contentColor = extendedColors.onAccent,
                        // Küçük köşe yuvarlaklığı
                        shape = MaterialTheme.shapes.small
                    ) {
                        // Rozet yazısı: "Vurgu rengi"
                        Text(
                            // Rozet metni
                            text = stringResource(R.string.theme_demo_accent),
                            // Rozetin iç boşluğu
                            modifier = Modifier.padding(horizontal = spacing.small, vertical = spacing.extraSmall),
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
                if (theme == state.selectedTheme) {
                    // Seçili temanın dolu butonu
                    Button(onClick = { onThemeSelected(theme) }, modifier = Modifier.fillMaxWidth()) {
                        // Buton yazısı
                        Text(text = label)
                    }
                } else {
                    // Seçili olmayan temanın çerçeveli butonu
                    OutlinedButton(onClick = { onThemeSelected(theme) }, modifier = Modifier.fillMaxWidth()) {
                        // Buton yazısı
                        Text(text = label)
                    }
                }
            }
            // "Çıkış yap" butonu, en altta
            OutlinedButton(onClick = onSignOutClick, modifier = Modifier.fillMaxWidth()) {
                // Buton yazısı
                Text(text = stringResource(R.string.home_sign_out))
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

// Android Studio önizlemesi: e-postası doğrulanmamış kullanıcı
@Preview(showBackground = true)
@Composable
private fun HomeContentPreview() {
    // Toprak temasıyla göster
    YakamozTheme(appTheme = AppTheme.EARTH) {
        // Örnek durumla ekranı çiz
        HomeContent(
            // Doğrulanmamış e-posta, seçili tema Toprak
            state = HomeUiState(email = "ornek@mail.com", isEmailVerified = false, selectedTheme = AppTheme.EARTH),
            // Önizlemede butonlar bir şey yapmaz
            onThemeSelected = {},
            // Önizlemede boş
            onSignOutClick = {}
        )
    }
}
