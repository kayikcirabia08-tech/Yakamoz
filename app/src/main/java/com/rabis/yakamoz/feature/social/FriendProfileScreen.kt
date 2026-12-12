package com.rabis.yakamoz.feature.social

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.rabis.yakamoz.core.room.IsometricRoom
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.ui.SceneTextScrim
import com.rabis.yakamoz.core.ui.SectionCard
import com.rabis.yakamoz.feature.profile.AboutContent
import com.rabis.yakamoz.feature.profile.ActiveTitleLine
import com.rabis.yakamoz.feature.profile.ShowcaseRow
import com.rabis.yakamoz.core.ui.StreakBadge
import com.rabis.yakamoz.core.ui.currentStreakStatus
import com.rabis.yakamoz.core.util.rememberCurrentTimeMillis
import com.rabis.yakamoz.domain.model.AvatarMood
import com.rabis.yakamoz.domain.model.UserProfile

// Bir arkadaşın profili: odası ve masası, seviyesi, serisi, çalışıyor bilgisi, dürtme ve arkadaşlıktan çıkarma.
// E-posta hiçbir zaman gösterilmez (zaten Firestore'da yoktur).
@Composable
fun FriendProfileScreen(
    // Kullanıcının kendi profili (dürtmede nick'i gönderilir)
    myProfile: UserProfile,
    // Geri
    onBack: () -> Unit,
    // Hilt'in oluşturduğu ViewModel
    viewModel: FriendProfileViewModel = hiltViewModel()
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
        viewModel.messages.collect { message -> snackbarHostState.showSnackbar(context.getString(message.textRes)) }
    }
    // Arkadaşlıktan çıkarılınca geri dön
    LaunchedEffect(viewModel) {
        // Olay gelince
        viewModel.closeEvents.collect { onBack() }
    }
    // Dürtme penceresi açık mı
    var showNudge by rememberSaveable { mutableStateOf(false) }
    // Çıkarma onayı açık mı
    var showRemove by rememberSaveable { mutableStateOf(false) }
    // Ekran ve altta bilgi mesajı alanı
    Box(modifier = Modifier.fillMaxSize()) {
        // İçerik
        FriendProfileContent(
            // Durum
            state = state,
            // Geri
            onBack = onBack,
            // Dürt
            onNudge = { showNudge = true },
            // Çıkar
            onRemove = { showRemove = true },
            // Sessize al / sesini aç
            onToggleMute = viewModel::onToggleMute
        )
        // Bilgi mesajları ekranın altında
        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }
    // Arkadaşın nick'i (pencereler için)
    val nick = state.profile?.nick.orEmpty()
    // Dürtme paneli (profil yüklendiyse)
    val friend = state.profile
    // Açıksa
    if (showNudge && friend != null) {
        // Mesaj seçme paneli
        NudgeSheet(
            // Nick
            nick = nick,
            // Elementi
            element = friend.element,
            // Avatarı
            avatar = friend.avatar,
            // Mesaj seçildi: gönder, sonucu panele bildir
            onSend = { message, onResult -> viewModel.onNudge(myNick = myProfile.nick, message = message, onResult = onResult) },
            // Panel kapandı
            onDismiss = { showNudge = false }
        )
    }
    // Arkadaşlıktan çıkarma onayı
    if (showRemove) {
        // Onay penceresi
        AlertDialog(
            // Dışına dokununca kapat
            onDismissRequest = { showRemove = false },
            // "Arkadaşlıktan çıkarılsın mı?"
            title = { Text(text = stringResource(R.string.friend_remove_dialog_title)) },
            // Açıklama
            text = { Text(text = stringResource(R.string.friend_remove_dialog_body, nick)) },
            // "Çıkar"
            confirmButton = {
                // Onay
                TextButton(onClick = {
                    // Kapat
                    showRemove = false
                    // Sil
                    viewModel.onRemove()
                }) {
                    // Metin
                    Text(text = stringResource(R.string.friend_remove_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            // "Vazgeç"
            dismissButton = { TextButton(onClick = { showRemove = false }) { Text(text = stringResource(R.string.friends_dialog_cancel)) } }
        )
    }
}

// Arkadaş profilinin görünümü
@Composable
private fun FriendProfileContent(
    // Durum
    state: FriendProfileUiState,
    // Geri
    onBack: () -> Unit,
    // Dürt
    onNudge: () -> Unit,
    // Çıkar
    onRemove: () -> Unit,
    // Sessize al / sesini aç
    onToggleMute: () -> Unit
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // "Çalışıyor" bilgisi için şu anki zaman
    val now = rememberCurrentTimeMillis()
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
        // Ögeler arası boşluk
        verticalArrangement = Arrangement.spacedBy(spacing.medium)
    ) {
        // Geri butonu
        FilledTonalIconButton(onClick = onBack) {
            // Geri oku
            Icon(painter = painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.container_back))
        }
        // Profil
        val profile = state.profile
        // Duruma göre
        when {
            // Yükleniyor
            state.loading -> Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            // Okunamadı
            profile == null -> SceneTextScrim {
                // "Bu profil şu an gösterilemiyor."
                Text(text = stringResource(R.string.friend_profile_unavailable), color = MaterialTheme.colorScheme.onBackground)
            }
            // Hazır
            else -> {
                // Oda ve bilgiler
                FriendProfileCard(profile = profile, nowMillis = now, busy = state.busy, muted = state.muted, onNudge = onNudge, onRemove = onRemove, onToggleMute = onToggleMute)
                // Vitrin (varsa)
                if (profile.titles.showcase.isNotEmpty()) {
                    // Bölüm kartı
                    SectionCard(title = stringResource(R.string.friend_showcase_title)) {
                        // Çıkartmalar
                        ShowcaseRow(showcase = profile.titles.showcase)
                    }
                }
                // Hakkında (doluysa)
                if (!profile.about.isEmpty) {
                    // Bölüm kartı
                    SectionCard(title = stringResource(R.string.friend_about_title)) {
                        // Yazı, etiketler, çalışma zamanı
                        AboutContent(about = profile.about)
                    }
                }
            }
        }
    }
}

// Arkadaşın odası ve bilgileri tek kartta
@Composable
private fun FriendProfileCard(
    // Profil
    profile: UserProfile,
    // Şu an
    nowMillis: Long,
    // İşlem sürüyor
    busy: Boolean,
    // Dürtmeleri sessize alınmış mı
    muted: Boolean,
    // Dürt
    onNudge: () -> Unit,
    // Çıkar
    onRemove: () -> Unit,
    // Sessize al / sesini aç
    onToggleMute: () -> Unit
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Çalışıyor mu
    val working = profile.focusPresence?.isWorkingAt(nowMillis) == true
    // Opak bento kart
    Card(
        // Tam genişlik
        modifier = Modifier.fillMaxWidth(),
        // Büyük kart şekli
        shape = MaterialTheme.shapes.large,
        // Kart zemini
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        // İçerik
        Column(
            // İç boşluk
            modifier = Modifier.padding(spacing.medium),
            // Ortala
            horizontalAlignment = Alignment.CenterHorizontally,
            // Boşluk
            verticalArrangement = Arrangement.spacedBy(spacing.small)
        ) {
            // Arkadaşın odası: kendi avatarı, masası ve odası. Çalışıyorsa avatar çalışma halinde.
            IsometricRoom(
                // Element
                element = profile.element,
                // Avatar
                avatar = profile.avatar,
                // Masa
                desk = profile.desk,
                // Oda
                room = profile.room,
                // Vitrin (odasında mantar pano varsa panoda görünür)
                showcase = profile.titles.showcase,
                // Hali
                mood = if (working) AvatarMood.FOCUSING else AvatarMood.IDLE,
                // Boyut
                modifier = Modifier.fillMaxWidth().height(ROOM_HEIGHT)
            )
            // Nick
            Text(text = profile.nick, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            // Aktif unvan (varsa)
            ActiveTitleLine(title = profile.titles.active)
            // Seviye
            Text(text = levelText(profile), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            // Seri
            StreakBadge(element = profile.element, status = currentStreakStatus(profile.streak))
            // Çalışıyor bilgisi
            WorkingStatusText(presence = profile.focusPresence, nowMillis = nowMillis)
            // Biraz boşluk
            Spacer(modifier = Modifier.height(spacing.small))
            // Dürt butonu
            Button(onClick = onNudge, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                // El sallama ikonu
                Icon(painter = painterResource(R.drawable.ic_nudge), contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                // Boşluk
                Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                // "Dürt"
                Text(text = stringResource(R.string.friend_nudge_button))
            }
            // Sessize alındıysa not
            if (muted) Text(text = stringResource(R.string.friend_muted_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            // Dürtmeleri sessize al / sesini aç
            TextButton(onClick = onToggleMute) {
                // Duruma göre metin
                Text(text = stringResource(if (muted) R.string.friend_unmute else R.string.friend_mute))
            }
            // Arkadaşlıktan çıkar
            TextButton(onClick = onRemove, enabled = !busy) {
                // Hata renginde (kart zemini üzerinde kontrast kontrol edildi)
                Text(text = stringResource(R.string.friend_remove), color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

// Odanın yüksekliği (Odak sekmesindekiyle aynı)
private val ROOM_HEIGHT = 200.dp
