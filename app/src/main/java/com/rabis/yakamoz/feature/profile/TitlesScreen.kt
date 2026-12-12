package com.rabis.yakamoz.feature.profile

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.sticker.TitleSticker
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.ui.SceneTextScrim
import com.rabis.yakamoz.core.ui.pressScale
import com.rabis.yakamoz.domain.model.Title
import com.rabis.yakamoz.domain.model.TitleLimits
import com.rabis.yakamoz.domain.model.UserProfile

// Unvanlar ekranı: bütün unvanlar çıkartmalarıyla. Bir unvana dokununca alttan ayrıntı paneli açılır;
// kazanılmışsa aktif unvan veya vitrin orada seçilir.
// Gizli ve kazanılmamış unvanlar gri siluet ve "???" olarak görünür.
@Composable
fun TitlesScreen(
    // Kullanıcının profili (unvanlar ve sayaçlar, zaten canlı dinleniyor)
    profile: UserProfile,
    // Geri
    onBack: () -> Unit,
    // Hilt'in oluşturduğu ViewModel
    viewModel: TitlesViewModel = hiltViewModel()
) {
    // Kaydetme sürüyor mu
    val saving by viewModel.saving.collectAsStateWithLifecycle()
    // Bilgi mesajlarının durumu
    val snackbarHostState = remember { SnackbarHostState() }
    // Metinler için bağlam
    val context = LocalContext.current
    // Kaydedilemedi olaylarını göster
    LaunchedEffect(viewModel) { viewModel.failureEvents.collect { snackbarHostState.showSnackbar(context.getString(R.string.title_save_failed)) } }
    // Şartı zaten sağlanmış unvanları al (profil değişince yeniden bakılır, yazma sadece yeni unvan varsa)
    LaunchedEffect(profile) { viewModel.onProfile(profile) }
    // Paneli açık unvan (yoksa null)
    var selected by rememberSaveable { mutableStateOf<Title?>(null) }
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Kazanılmış unvanlar
    val earned = profile.titles.earned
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
            // Geri butonu
            FilledTonalIconButton(onClick = onBack) {
                // Geri oku
                Icon(painter = painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.container_back))
            }
            // Başlık sahnenin üstünde, koruyucu zemin içinde
            SceneTextScrim {
                // Başlık, açıklama ve sayı
                Column(verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
                    // "Unvanlar"
                    Text(text = stringResource(R.string.titles_screen_title), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                    // Açıklama (koruyucu zemin üzerinde kontrast kontrol edildi)
                    Text(text = stringResource(R.string.titles_screen_subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    // "3 / 13 kazanıldı"
                    Text(text = stringResource(R.string.titles_earned_count, earned.size, Title.entries.size), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
            // Kazanılanlar önce, sonra listedeki sırayla
            Title.entries.sortedByDescending { it in earned }.forEach { title ->
                // Unvan kartı
                TitleCard(
                    // Unvan
                    title = title,
                    // Profil (kazanım, sayaçlar, seçim)
                    profile = profile,
                    // Paneli aç (kazanılmamışlarda da)
                    onClick = { selected = title }
                )
            }
        }
        // Bilgi mesajları ekranın altında
        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }
    // Unvanın paneli
    selected?.let { title ->
        // Panel
        TitleSheet(
            // Unvan
            title = title,
            // Profil
            profile = profile,
            // Kaydetme sürerken butonlar pasif
            saving = saving,
            // Aktif yap veya kaldır
            onToggleActive = { viewModel.onToggleActive(profile.uid, profile.titles, title) },
            // Vitrine ekle veya çıkar
            onToggleShowcase = { viewModel.onToggleShowcase(profile.uid, profile.titles, title) },
            // Kapat
            onDismiss = { selected = null }
        )
    }
}

// Bir unvanın kartı: çıkartma, ad, nadirlik, kısa açıklama, ilerleme ve rozetler. Dokununca alttan panel açılır.
@Composable
private fun TitleCard(
    // Unvan
    title: Title,
    // Profil
    profile: UserProfile,
    // Dokununca
    onClick: () -> Unit
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Kazanıldı mı
    val earned = title in profile.titles.earned
    // Gizli ve kazanılmamış mı
    val secret = title.hidden && !earned
    // Basılma durumunu yayan kaynak (küçülme efekti için)
    val interactionSource = remember { MutableInteractionSource() }
    // Dokunulabilen, basılınca küçülen kart
    Card(
        // Paneli aç
        onClick = onClick,
        // Tam genişlik, basılınca küçülme
        modifier = Modifier.fillMaxWidth().pressScale(interactionSource),
        // Büyük köşe
        shape = MaterialTheme.shapes.large,
        // Opak zemin
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        // Basılma kaynağı
        interactionSource = interactionSource
    ) {
        // Çıkartma solda, yazılar sağda
        Row(modifier = Modifier.padding(spacing.medium), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.medium)) {
            // Çıkartma
            TitleSticker(title = title, earned = earned, modifier = Modifier.size(STICKER_SIZE))
            // Yazılar
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
                // Ad (gizliyse ???)
                Text(text = stringResource(if (secret) R.string.title_hidden_name else title.nameRes()), style = MaterialTheme.typography.titleMedium)
                // Nadirlik (gizliyse gösterilmez)
                if (!secret) Text(text = stringResource(title.rarity.labelRes()), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                // Kazanılmadıysa ilerleme (sayacı olanlarda)
                if (!earned) TitleProgress(title = title, profile = profile)
                // Rozetler: aktif ve vitrinde
                if (earned) Row(horizontalArrangement = Arrangement.spacedBy(spacing.small)) {
                    // Aktif unvan
                    if (profile.titles.active == title) TitleTag(text = stringResource(R.string.title_active_badge))
                    // Vitrinde
                    if (title in profile.titles.showcase) TitleTag(text = stringResource(R.string.title_showcase_badge))
                }
            }
        }
    }
}

// Kazanılmamış bir unvanın ilerleme çubuğu ve "12 / 30" yazısı (sayacı olmayan unvanlarda hiçbir şey çizmez)
@Composable
private fun TitleProgress(
    // Unvan
    title: Title,
    // Profil (sayaçlar)
    profile: UserProfile
) {
    // Sayaç ve hedef
    val (now, target) = title.progress(profile) ?: return
    // Çubuk
    LinearProgressIndicator(
        // Oran
        progress = { now.toFloat() / target },
        // Tam genişlik
        modifier = Modifier.fillMaxWidth(),
        // Ana renk
        color = MaterialTheme.colorScheme.primary,
        // Boş kısım
        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    )
    // "12 / 30"
    Text(text = stringResource(R.string.title_progress, now, target), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

// Küçük rozet ("Aktif", "Vitrinde")
@Composable
private fun TitleTag(
    // Yazı
    text: String
) {
    // Opak kapsül
    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer) {
        // Yazı
        Text(text = text, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = YakamozTheme.spacing.small, vertical = YakamozTheme.spacing.extraSmall))
    }
}

// Bir unvanın alttan açılan paneli: büyük çıkartma, ad, nadirlik, nasıl kazanıldığı,
// kazanılmadıysa ilerleme, kazanıldıysa aktif unvan ve vitrin butonları
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TitleSheet(
    // Unvan
    title: Title,
    // Profil (kazanım, sayaçlar, seçim)
    profile: UserProfile,
    // Kaydediliyor mu
    saving: Boolean,
    // Aktif yap veya kaldır
    onToggleActive: () -> Unit,
    // Vitrine ekle veya çıkar
    onToggleShowcase: () -> Unit,
    // Kapat
    onDismiss: () -> Unit
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Kazanıldı mı
    val earned = title in profile.titles.earned
    // Gizli ve kazanılmamış mı
    val secret = title.hidden && !earned
    // Aktif mi
    val isActive = profile.titles.active == title
    // Vitrinde mi
    val inShowcase = title in profile.titles.showcase
    // Vitrin dolu mu
    val showcaseFull = profile.titles.showcase.size >= TitleLimits.MAX_SHOWCASE
    // Panelin durumu: yarım açılmadan doğrudan tam açılır
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // Alttan açılan panel (opak zemin)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        // İçerik alt alta, ortalı
        Column(
            // Ayarlar
            modifier = Modifier
                // Tam genişlik
                .fillMaxWidth()
                // Kenar ve alt boşluk
                .padding(start = spacing.large, end = spacing.large, bottom = spacing.large),
            // Ortala
            horizontalAlignment = Alignment.CenterHorizontally,
            // Ögeler arası boşluk
            verticalArrangement = Arrangement.spacedBy(spacing.small)
        ) {
            // Büyük çıkartma
            TitleSticker(title = title, earned = earned, modifier = Modifier.size(SHEET_STICKER_SIZE))
            // Ad (gizliyse ???)
            Text(text = stringResource(if (secret) R.string.title_hidden_name else title.nameRes()), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            // Nadirlik (gizliyse gösterilmez)
            if (!secret) Text(text = stringResource(title.rarity.labelRes()), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            // Nasıl kazanıldığı (gizliyse ???)
            Text(
                // Metin
                text = stringResource(if (secret) R.string.title_hidden_name else title.descriptionRes()),
                // Gövde yazısı
                style = MaterialTheme.typography.bodyMedium,
                // Ortalı
                textAlign = TextAlign.Center
            )
            // Kazanılmadıysa ilerleme
            if (!earned) Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
                // Çubuk ve sayı
                TitleProgress(title = title, profile = profile)
            }
            // Kazanıldıysa seçim butonları
            if (earned) {
                // Aktif unvan butonu
                Button(onClick = onToggleActive, enabled = !saving, modifier = Modifier.fillMaxWidth()) {
                    // "Aktif unvan yap" veya "Aktif unvandan kaldır"
                    Text(text = stringResource(if (isActive) R.string.title_dialog_remove_active else R.string.title_dialog_make_active))
                }
                // Vitrin butonu
                FilledTonalButton(onClick = onToggleShowcase, enabled = !saving && (inShowcase || !showcaseFull), modifier = Modifier.fillMaxWidth()) {
                    // "Vitrine ekle" veya "Vitrinden çıkar"
                    Text(text = stringResource(if (inShowcase) R.string.title_dialog_remove_showcase else R.string.title_dialog_add_showcase))
                }
                // Vitrin doluysa açıklama (panel zemini üzerinde kontrast kontrol edildi)
                if (!inShowcase && showcaseFull) Text(text = stringResource(R.string.title_dialog_showcase_full), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

// Listedeki çıkartmanın boyu
private val STICKER_SIZE = 64.dp

// Paneldeki çıkartmanın boyu
private val SHEET_STICKER_SIZE = 160.dp
