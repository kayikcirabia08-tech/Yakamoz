package com.rabis.yakamoz.feature.profile

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.ui.SceneTextScrim
import com.rabis.yakamoz.core.ui.SectionCard
import com.rabis.yakamoz.domain.model.AboutRules
import com.rabis.yakamoz.domain.model.StudyTag
import com.rabis.yakamoz.domain.model.StudyTime
import com.rabis.yakamoz.domain.model.UserProfile

// "Profili düzenle" ekranı: takma ad, hakkımda yazısı, çalışma etiketleri ve çalışma zamanı.
// Kaydet'e basılınca sadece değişen alanlar tek yazmada gönderilir; kaydetmeden çıkılırsa onay sorulur.
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditProfileScreen(
    // Kullanıcının profili (ilk değerler)
    profile: UserProfile,
    // Ekranı kapat
    onBack: () -> Unit,
    // Hilt'in oluşturduğu ViewModel
    viewModel: EditProfileViewModel = hiltViewModel()
) {
    // Ekran açılınca profilin haliyle başla
    LaunchedEffect(Unit) { viewModel.start(profile) }
    // Ekran durumu
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Kaydedilince kapan
    LaunchedEffect(state.saved) { if (state.saved) onBack() }
    // Kaydetmeden çıkma onayı açık mı
    var showDiscard by rememberSaveable { mutableStateOf(false) }
    // Değişiklik varken geri tuşu önce onay sorar
    BackHandler(enabled = state.hasChanges && !state.saved) { showDiscard = true }
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Takma ad hatası (yoksa null)
    val nickErrorRes = state.nickResult.toMessageResOrNull()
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
        // Geri butonu (değişiklik varsa onay sorar)
        FilledTonalIconButton(onClick = { if (state.hasChanges) showDiscard = true else onBack() }) {
            // Geri oku
            Icon(painter = painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.container_back))
        }
        // Başlık sahnenin üstünde, koruyucu zemin içinde
        SceneTextScrim {
            // "Profili düzenle"
            Text(text = stringResource(R.string.edit_profile_title), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
        }
        // Takma ad ve hakkımda
        SectionCard(title = stringResource(R.string.profile_about_title), subtitle = stringResource(R.string.edit_profile_about_helper)) {
            // Takma ad alanı
            OutlinedTextField(
                // Değer
                value = state.nick,
                // Değişince
                onValueChange = viewModel::onNickChange,
                // Tam genişlik
                modifier = Modifier.fillMaxWidth(),
                // "Takma ad"
                label = { Text(text = stringResource(R.string.profile_nick_label)) },
                // Hata varsa kırmızı
                isError = nickErrorRes != null,
                // Hata veya kurallar
                supportingText = { Text(text = stringResource(nickErrorRes ?: R.string.profile_nick_helper)) },
                // Tek satır
                singleLine = true,
                // Kaydedilirken pasif
                enabled = !state.isSaving
            )
            // Hakkımda alanı
            OutlinedTextField(
                // Değer
                value = state.aboutText,
                // Değişince
                onValueChange = viewModel::onAboutChange,
                // Tam genişlik
                modifier = Modifier.fillMaxWidth(),
                // "Hakkımda"
                label = { Text(text = stringResource(R.string.edit_profile_about_label)) },
                // Link varsa kırmızı
                isError = state.aboutHasLink,
                // Link hatası veya karakter sayacı
                supportingText = {
                    // Duruma göre
                    Text(
                        text = if (state.aboutHasLink) stringResource(R.string.edit_profile_about_link_error)
                        else stringResource(R.string.edit_profile_about_counter, state.aboutText.length, AboutRules.MAX_LENGTH)
                    )
                },
                // En az üç satır
                minLines = ABOUT_MIN_LINES,
                // Cümle başları büyük harf
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                // Kaydedilirken pasif
                enabled = !state.isSaving
            )
        }
        // Etiketler
        SectionCard(title = stringResource(R.string.edit_profile_tags_title), subtitle = stringResource(R.string.edit_profile_tags_hint)) {
            // Akan satır
            FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.small)) {
                // Her etiket
                StudyTag.entries.forEach { tag ->
                    // Seçilebilir kapsül
                    FilterChip(selected = tag in state.tags, onClick = { viewModel.onTagToggle(tag) }, label = { Text(text = stringResource(tag.labelRes())) })
                }
            }
        }
        // Çalışma zamanı
        SectionCard(title = stringResource(R.string.edit_profile_time_title)) {
            // Akan satır
            FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.small)) {
                // Her zaman
                StudyTime.entries.forEach { time ->
                    // Seçilebilir kapsül (en fazla bir tane)
                    FilterChip(selected = state.studyTime == time, onClick = { viewModel.onStudyTimeToggle(time) }, label = { Text(text = stringResource(time.labelRes())) })
                }
            }
        }
        // Hata mesajı (koruyucu zemin üzerinde)
        state.error?.let { error ->
            // Sahnenin üstünde
            SceneTextScrim {
                // Hata metni (koruyucu zemin üzerinde kontrast kontrol edildi)
                Text(text = stringResource(error.toMessageRes()), color = MaterialTheme.colorScheme.error)
            }
        }
        // Kaydet
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            // Kaydediliyorsa gösterge
            if (state.isSaving) CircularProgressIndicator(modifier = Modifier.size(SAVING_INDICATOR_SIZE))
            // Buton
            Button(onClick = { viewModel.onSave(profile.uid) }, enabled = state.hasChanges && !state.isSaving && !state.aboutHasLink) {
                // "Kaydet"
                Text(text = stringResource(R.string.edit_profile_save))
            }
        }
    }
    // Kaydetmeden çıkma onayı
    if (showDiscard) {
        // Onay penceresi
        AlertDialog(
            // Dışına dokununca kapat
            onDismissRequest = { showDiscard = false },
            // "Değişiklikler kaydedilmesin mi?"
            title = { Text(text = stringResource(R.string.edit_profile_discard_title)) },
            // Açıklama
            text = { Text(text = stringResource(R.string.edit_profile_discard_body)) },
            // "Kaydetmeden çık"
            confirmButton = {
                // Onay
                TextButton(onClick = {
                    // Kapat
                    showDiscard = false
                    // Çık
                    onBack()
                }) { Text(text = stringResource(R.string.edit_profile_discard_confirm)) }
            },
            // "Düzenlemeye devam et"
            dismissButton = { TextButton(onClick = { showDiscard = false }) { Text(text = stringResource(R.string.edit_profile_keep_editing)) } }
        )
    }
}

// Hakkımda alanının en az satır sayısı
private const val ABOUT_MIN_LINES = 3

// Kaydediliyor göstergesinin boyutu
private val SAVING_INDICATOR_SIZE = 20.dp
