package com.rabis.yakamoz.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.domain.model.AppTheme
import com.rabis.yakamoz.domain.model.Element
import com.rabis.yakamoz.domain.model.NickValidationResult

// Profil oluşturma ekranı. Oturum açmış ama profil dokümanı olmayan kullanıcıya gösterilir.
@Composable
fun CreateProfileScreen(
    // Hilt'in oluşturduğu ViewModel
    viewModel: CreateProfileViewModel = hiltViewModel()
) {
    // Ekran durumunu yaşam döngüsüne uygun şekilde dinle
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // Ekranı çiz
    CreateProfileContent(
        // Güncel durum
        state = uiState,
        // Takma ad değişince
        onNickChange = viewModel::onNickChange,
        // Element seçilince
        onElementSelected = viewModel::onElementSelected,
        // Profili oluştur
        onCreateClick = viewModel::onCreateClick,
        // Çıkış yap
        onSignOutClick = viewModel::onSignOutClick
    )
}

// Profil oluşturma ekranının görünümü. ViewModel bilmez, bu sayede önizlemede de çizilebilir.
@Composable
private fun CreateProfileContent(
    // Ekran durumu
    state: CreateProfileUiState,
    // Takma ad değişince çağrılır
    onNickChange: (String) -> Unit,
    // Element kartına basılınca çağrılır
    onElementSelected: (Element) -> Unit,
    // "Profili oluştur" butonuna basılınca çağrılır
    onCreateClick: () -> Unit,
    // "Çıkış yap" bağlantısına basılınca çağrılır
    onSignOutClick: () -> Unit,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Klavyeyi kapatmak için odak yöneticisi
    val focusManager = LocalFocusManager.current
    // Takma ad hata mesajının kaynak kimliği (hata yoksa null)
    val nickErrorRes = state.nickError?.toMessageResOrNull()
    // Ekranın temel iskeleti
    Scaffold(
        // Tüm ekranı kapla
        modifier = modifier.fillMaxSize(),
        // Sistem çubuklarının yanı sıra ekran çentiğinden de uzak dur (klavye aşağıda ayrıca eklenir)
        contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    ) { innerPadding ->
        // Ögeleri alt alta dizen, kaydırılabilir sütun
        Column(
            // Sütunun yerleşim ayarları
            modifier = Modifier
                // Tüm ekranı kapla
                .fillMaxSize()
                // Sistem çubuklarına çarpmamak için iskeletin verdiği boşluk
                .padding(innerPadding)
                // Bu boşluğun bir daha eklenmemesi için tüketildiğini bildir
                .consumeWindowInsets(innerPadding)
                // Klavye açılınca içerik klavyenin üstünde kalsın
                .imePadding()
                // İçerik sığmazsa kaydırılabilsin
                .verticalScroll(rememberScrollState())
                // Ekran kenarlarından boşluk (yatay boşluk tüm ekranlarda aynı)
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.large),
            // Ögeler arasına standart boşluk
            verticalArrangement = Arrangement.spacedBy(spacing.medium)
        ) {
            // Başlık: "Profilini oluştur"
            Text(text = stringResource(R.string.profile_create_title), style = MaterialTheme.typography.headlineMedium)
            // Açıklama
            Text(
                // Açıklama metni
                text = stringResource(R.string.profile_create_subtitle),
                // Gövde yazı stili
                style = MaterialTheme.typography.bodyLarge,
                // İkincil yazı rengi
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            // Takma ad alanı
            OutlinedTextField(
                // Alandaki yazı
                value = state.nick,
                // Yazı değişince
                onValueChange = onNickChange,
                // Alan ekran genişliğini kaplasın
                modifier = Modifier.fillMaxWidth(),
                // Kaydedilirken pasif
                enabled = !state.isSaving,
                // Alanın etiketi: "Takma ad"
                label = { Text(text = stringResource(R.string.profile_nick_label)) },
                // Hata varsa alan hata renginde görünür
                isError = nickErrorRes != null,
                // Hata varsa hata mesajı, yoksa kurallar
                supportingText = { Text(text = stringResource(nickErrorRes ?: R.string.profile_nick_helper)) },
                // Tek satır
                singleLine = true,
                // Klavye ayarları
                keyboardOptions = KeyboardOptions(
                    // Cümle başı büyük harf
                    capitalization = KeyboardCapitalization.Sentences,
                    // Klavyede "Tamam" tuşu
                    imeAction = ImeAction.Done
                ),
                // "Tamam" tuşu klavyeyi kapatır, kullanıcı elementini seçebilir
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
            )
            // Element bölümü başlığı: "Elementini seç"
            Text(text = stringResource(R.string.profile_element_title), style = MaterialTheme.typography.titleMedium)
            // 2x2 element kartları. selectableGroup: ekran okuyucuya bunların tek seçimli bir grup olduğunu söyler.
            Column(
                // Grup bilgisi
                modifier = Modifier.selectableGroup(),
                // Satırlar arasına boşluk
                verticalArrangement = Arrangement.spacedBy(spacing.medium)
            ) {
                // Elementleri ikişerli satırlara böl
                Element.entries.chunked(ELEMENTS_PER_ROW).forEach { rowElements ->
                    // Bir satır: iki kart yan yana, ikisi de en uzun olanın boyunda
                    Row(
                        // Satır genişliği ve kartların eşit yüksekliği
                        modifier = Modifier
                            // Ekran genişliğini kapla
                            .fillMaxWidth()
                            // Satır yüksekliği en uzun kart kadar olsun
                            .height(IntrinsicSize.Max),
                        // Kartlar arasına boşluk
                        horizontalArrangement = Arrangement.spacedBy(spacing.medium)
                    ) {
                        // Satırdaki her element için bir kart
                        rowElements.forEach { element ->
                            // Element kartı
                            ElementCard(
                                // Kartın elementi
                                element = element,
                                // Seçili mi
                                selected = element == state.selectedElement,
                                // Basılınca bu elementi seç
                                onClick = { onElementSelected(element) },
                                // Kart satırın yarısını ve tam yüksekliğini kaplasın
                                modifier = Modifier
                                    // Satırın yarısı
                                    .weight(1f)
                                    // Satırın tam yüksekliği
                                    .fillMaxHeight(),
                                // Kaydedilirken pasif
                                enabled = !state.isSaving
                            )
                        }
                    }
                }
            }
            // Element seçilmeden kaydetmeye çalışıldıysa uyarı göster
            if (state.showElementRequired) {
                // "Devam etmek için bir element seç"
                Text(
                    // Uyarı metni
                    text = stringResource(R.string.profile_element_required),
                    // Hata rengi
                    color = MaterialTheme.colorScheme.error,
                    // Gövde yazı stili
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            // Elementin kalıcı olduğunu anlatan bilgi kartı
            Card(
                // Kart ekran genişliğini kaplasın
                modifier = Modifier.fillMaxWidth(),
                // Kartın zemin ve yazı renkleri
                colors = CardDefaults.cardColors(
                    // İkincil kutu rengi
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    // Kutu üzerindeki yazı rengi
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            ) {
                // "Elementin kalıcıdır, 4. seviyeye ulaştığında bir kez değiştirebilirsin."
                Text(
                    // Bilgi metni
                    text = stringResource(R.string.profile_element_lock_info),
                    // Kartın iç boşluğu
                    modifier = Modifier.padding(spacing.medium),
                    // Gövde yazı stili
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            // Kaydetme hatası varsa göster
            state.error?.let { error ->
                // Hata mesajı, hata renginde
                Text(
                    // Hatanın kullanıcı dostu mesajı
                    text = stringResource(error.toMessageRes()),
                    // Hata rengi
                    color = MaterialTheme.colorScheme.error,
                    // Gövde yazı stili
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            // Kaydediliyorsa ilerleme çubuğu göster
            if (state.isSaving) {
                // Ekran genişliğinde ilerleme çubuğu
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            // "Profili oluştur" butonu
            Button(
                // Basılınca profili oluştur
                onClick = onCreateClick,
                // Ekran genişliğini kapla
                modifier = Modifier.fillMaxWidth(),
                // Kaydedilirken pasif
                enabled = !state.isSaving
            ) {
                // Buton metni
                Text(text = stringResource(R.string.profile_create_button))
            }
            // "Çıkış yap" bağlantısı, ortada
            TextButton(
                // Basılınca oturumu kapat
                onClick = onSignOutClick,
                // Ortala
                modifier = Modifier.align(Alignment.CenterHorizontally),
                // Kaydedilirken pasif
                enabled = !state.isSaving
            ) {
                // Bağlantı metni
                Text(text = stringResource(R.string.profile_sign_out))
            }
        }
    }
}

// Bir satırdaki element kartı sayısı
private const val ELEMENTS_PER_ROW = 2

// Android Studio önizlemesi: Su elementi seçili, takma ad hatalı
@Preview(showBackground = true, heightDp = 1100)
@Composable
private fun CreateProfileContentPreview() {
    // Toprak temasıyla göster
    YakamozTheme(appTheme = AppTheme.EARTH) {
        // Örnek durumla ekranı çiz
        CreateProfileContent(
            // Kısa takma ad ve seçili Su elementi
            state = CreateProfileUiState(
                // Takma ad
                nick = "ab",
                // Takma ad hatası
                nickError = NickValidationResult.TOO_SHORT,
                // Seçili element
                selectedElement = Element.WATER
            ),
            // Önizlemede butonlar bir şey yapmaz
            onNickChange = {},
            // Önizlemede boş
            onElementSelected = {},
            // Önizlemede boş
            onCreateClick = {},
            // Önizlemede boş
            onSignOutClick = {}
        )
    }
}
