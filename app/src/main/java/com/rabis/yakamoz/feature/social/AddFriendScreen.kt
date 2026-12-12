package com.rabis.yakamoz.feature.social

import android.content.ClipData
import android.os.Build
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.ui.SceneTextScrim
import com.rabis.yakamoz.core.ui.SectionCard
import com.rabis.yakamoz.core.util.formatFriendCodeForDisplay
import com.rabis.yakamoz.domain.model.UserProfile
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Arkadaş Ekle ekranı: kullanıcının kendi kodu (kopyalanabilir) ve arkadaşın koduyla ekleme.
// ViewModel Arkadaşlar bölümüyle paylaşılır, böylece 50 kişi sınırı ek okuma olmadan kontrol edilir.
@Composable
fun AddFriendScreen(
    // Kullanıcının kendi profili (kodu ve istek notundaki nick'i)
    myProfile: UserProfile,
    // Geri
    onBack: () -> Unit,
    // Paylaşılan ViewModel
    viewModel: FriendsViewModel
) {
    // Ekran durumu
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Bilgi mesajlarının durumu
    val snackbarHostState = remember { SnackbarHostState() }
    // Metinleri çözmek için bağlam
    val context = LocalContext.current
    // Mesajları dinle ve göster
    LaunchedEffect(viewModel) {
        // Her mesaj için
        viewModel.messages.collect { message ->
            // Değer varsa biçimle ve göster
            snackbarHostState.showSnackbar(if (message.arg != null) context.getString(message.textRes, message.arg) else context.getString(message.textRes))
        }
    }
    // Panoya erişim
    val clipboard = LocalClipboard.current
    // Kopyalama için ekrana bağlı coroutine alanı
    val scope = rememberCoroutineScope()
    // Kodun ekranda ve panoda görünecek hali: ABC-DEF
    val displayCode = formatFriendCodeForDisplay(myProfile.friendCode)
    // Panodaki kaydın etiketi
    val clipLabel = stringResource(R.string.profile_friend_code_label)
    // "Kod kopyalandı" mesajı
    val copiedMessage = stringResource(R.string.profile_code_copied)
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Ekran ve altta bilgi mesajı alanı
    Box(modifier = Modifier.fillMaxSize()) {
        // Kaydırılabilir sütun
        Column(
            // Ayarlar
            modifier = Modifier
                // Tüm alan
                .fillMaxSize()
                // Kaydırma
                .verticalScroll(rememberScrollState())
                // Kenar boşlukları
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.small),
            // Kartlar arası boşluk
            verticalArrangement = Arrangement.spacedBy(spacing.medium)
        ) {
            // Geri butonu (opak zeminli)
            FilledTonalIconButton(onClick = onBack) {
                // Geri oku
                Icon(painter = painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.container_back))
            }
            // Başlık sahnenin üstünde, koruyucu zemin içinde
            SceneTextScrim {
                // Başlık ve açıklama
                Column(verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
                    // "Arkadaş Ekle"
                    Text(text = stringResource(R.string.friends_add_open), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                    // Açıklama (koruyucu zemin üzerinde kontrast kontrol edildi)
                    Text(text = stringResource(R.string.add_friend_subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            // Kendi kodu ve kopyalama
            FriendCodeCard(
                // Kod
                displayCode = displayCode,
                // Kopyala
                onCopyClick = {
                    // Panoya yazma askıya alınabilen bir iş
                    scope.launch {
                        // Kodu düz metin olarak panoya koy
                        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(clipLabel, displayCode)))
                        // Android 13 ve üstünde sistem kendisi gösterir, daha eskilerde biz gösteririz
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) snackbarHostState.showSnackbar(copiedMessage)
                    }
                }
            )
            // Kodla ekleme
            SectionCard(title = stringResource(R.string.friends_add_title)) {
                // Alan ve buton yan yana
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.small)) {
                    // Kod alanı (tire, boşluk ve küçük harf kabul edilir, uygulama temizler)
                    OutlinedTextField(
                        // Değer
                        value = state.code,
                        // Değişince
                        onValueChange = viewModel::onCodeChange,
                        // Kalan genişlik
                        modifier = Modifier.weight(1f),
                        // "Arkadaşlık kodu"
                        label = { Text(text = stringResource(R.string.friends_add_label)) },
                        // "ABC-DEF"
                        placeholder = { Text(text = stringResource(R.string.friends_add_placeholder)) },
                        // Tek satır
                        singleLine = true,
                        // Klavye büyük harfle açılsın
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Done),
                        // Klavyedeki tuş ekler
                        keyboardActions = KeyboardActions(onDone = { viewModel.onAddClick(myProfile.nick) }),
                        // Ekleme sürerken değiştirilemez
                        enabled = !state.adding
                    )
                    // Ekle butonu
                    Button(onClick = { viewModel.onAddClick(myProfile.nick) }, enabled = !state.adding && state.code.isNotBlank()) {
                        // Kişi ekle ikonu
                        Icon(painter = painterResource(R.drawable.ic_person_add), contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                        // "Ekle"
                        Text(text = stringResource(R.string.friends_add_button))
                    }
                }
            }
        }
        // Bilgi mesajları ekranın altında
        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

// Arkadaşlık kodu kartı: kod, kısa açıklama ve kopyalama butonu
@Composable
private fun FriendCodeCard(
    // ABC-DEF biçimindeki kod
    displayCode: String,
    // Kopyala butonuna basılınca
    onCopyClick: () -> Unit
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Kopyala butonuna az önce basıldı mı (ikon kısa süre onay işaretine döner)
    var justCopied by remember { mutableStateOf(false) }
    // Onay işareti bir süre sonra tekrar kopyala ikonuna dönsün
    LaunchedEffect(justCopied) {
        // Sadece az önce kopyalandıysa
        if (justCopied) {
            // Biraz bekle
            delay(COPIED_FEEDBACK_MILLIS)
            // İkonu eski haline getir
            justCopied = false
        }
    }
    // Ana rengin kutu tonunda, öne çıkan bento kart
    Card(
        // Tam genişlik
        modifier = Modifier.fillMaxWidth(),
        // Büyük bento kart şekli
        shape = MaterialTheme.shapes.large,
        // Zemin ve yazı renkleri
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
    ) {
        // Yazılar solda, buton sağda
        Row(modifier = Modifier.padding(spacing.large), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.medium)) {
            // Yazılar
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
                // "Arkadaşlık kodun"
                Text(text = stringResource(R.string.profile_friend_code_label), style = MaterialTheme.typography.labelLarge)
                // Kod
                Text(text = displayCode, style = MaterialTheme.typography.headlineMedium)
                // "Arkadaşların seni bu kodla ekleyebilir."
                Text(text = stringResource(R.string.profile_friend_code_hint), style = MaterialTheme.typography.bodySmall)
            }
            // Kopyala butonu
            FilledIconButton(onClick = {
                // Panoya kopyala
                onCopyClick()
                // Onay işaretini göster
                justCopied = true
            }) {
                // Kopyala ikonu ile onay işareti arasında yumuşak geçiş
                Crossfade(targetState = justCopied, label = "copyIcon") { copied ->
                    // Duruma göre ikon
                    Icon(
                        // Kopyalandıysa onay, değilse kopyala ikonu
                        painter = painterResource(if (copied) R.drawable.ic_check else R.drawable.ic_content_copy),
                        // Ekran okuyucu için açıklama
                        contentDescription = stringResource(if (copied) R.string.profile_code_copied else R.string.profile_copy_code)
                    )
                }
            }
        }
    }
}

// Kopyalandı onayının ekranda kalma süresi (milisaniye)
private const val COPIED_FEEDBACK_MILLIS = 1_500L
