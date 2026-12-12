package com.rabis.yakamoz.feature.profile

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.avatar.ElementSpirit
import com.rabis.yakamoz.core.avatar.SPIRIT_HEIGHT_RATIO
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.ui.SectionCard
import com.rabis.yakamoz.core.ui.StreakBadge
import com.rabis.yakamoz.core.ui.celebration.CelebrationLayer
import com.rabis.yakamoz.core.ui.celebration.rememberCelebrationState
import com.rabis.yakamoz.core.ui.currentStreakStatus
import com.rabis.yakamoz.core.ui.streakMessage
import com.rabis.yakamoz.core.util.rememberAnimationsEnabled
import com.rabis.yakamoz.domain.model.CustomizationSection
import com.rabis.yakamoz.domain.model.LevelProgress
import com.rabis.yakamoz.domain.model.Title
import com.rabis.yakamoz.domain.model.UserProfile
import com.rabis.yakamoz.feature.social.FriendsSection
import com.rabis.yakamoz.feature.social.FriendsViewModel

// Profil sekmesinin üç bölümü
enum class ProfileSection {
    // Profilim: avatar, seviye, unvanlar, hakkımda
    ME,

    // Arkadaşlar: liste, çalışanlar, bekleyen istekler
    FRIENDS,

    // Ayarlar: tema, bildirimler, hesap
    SETTINGS
}

// Profil sekmesi: üstte bölüm seçici (Profilim, Arkadaşlar, Ayarlar), altında seçili bölüm.
@Composable
fun ProfileScreen(
    // Kullanıcının profili (zaten açık olan profil dinleyicisinden gelir, burada ayrıca Firestore okunmaz)
    profile: UserProfile,
    // Bekleyen gelen istek sayısı (Arkadaşlar bölümünün rozeti)
    incomingRequests: Int,
    // Arkadaşlar bölümünün ViewModel'i (Arkadaş Ekle ekranıyla paylaşılır)
    friendsViewModel: FriendsViewModel,
    // "Odamı düzenle" butonuna basılınca düzenleyiciyi verilen bölümle açar
    onEditRoom: (CustomizationSection) -> Unit,
    // "Profili düzenle" ekranını açar
    onEditProfile: () -> Unit,
    // Unvanlar ekranını açar
    onOpenTitles: () -> Unit,
    // Bir arkadaşın profilini açar
    onOpenFriend: (String) -> Unit,
    // Arkadaş Ekle ekranını açar
    onOpenAddFriend: () -> Unit,
    // Hilt'in oluşturduğu ViewModel
    viewModel: ProfileViewModel = hiltViewModel()
) {
    // Ekran durumunu yaşam döngüsüne uygun şekilde dinle
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // Seçili bölüm (ekran döndürülse ve başka ekrana gidip dönülse de korunur)
    var section by rememberSaveable { mutableStateOf(ProfileSection.ME) }
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Alttan çıkan kısa bilgi mesajlarının (snackbar) durumu
    val snackbarHostState = remember { SnackbarHostState() }
    // Ekran ve altta bilgi mesajı alanı
    Box(modifier = Modifier.fillMaxSize()) {
        // Seçici ve bölüm alt alta
        Column(modifier = Modifier.fillMaxSize()) {
            // Bölüm seçici
            ProfileSectionSelector(
                // Seçili bölüm
                selected = section,
                // Arkadaşlar rozeti
                incomingRequests = incomingRequests,
                // Seçim
                onSelect = { section = it },
                // Kenar boşlukları
                modifier = Modifier.padding(start = spacing.screenHorizontal, end = spacing.screenHorizontal, top = spacing.medium)
            )
            // Her bölümün kendi kaydırma konumu olsun
            key(section) {
                // Kaydırılabilir sütun
                Column(
                    // Ayarlar
                    modifier = Modifier
                        // Kalan alan
                        .fillMaxSize()
                        // Kaydırma
                        .verticalScroll(rememberScrollState())
                        // Kenar boşlukları (yatay boşluk tüm ekranlarda aynı)
                        .padding(horizontal = spacing.screenHorizontal, vertical = spacing.medium),
                    // Kartlar arası boşluk
                    verticalArrangement = Arrangement.spacedBy(spacing.medium)
                ) {
                    // Seçili bölüm
                    when (section) {
                        // Profilim
                        ProfileSection.ME -> MyProfileSection(
                            // Profil
                            profile = profile,
                            // Odamı düzenle
                            onEditRoom = { onEditRoom(CustomizationSection.AVATAR) },
                            // Profili düzenle
                            onEditProfile = onEditProfile,
                            // Unvanlar
                            onOpenTitles = onOpenTitles
                        )
                        // Arkadaşlar
                        ProfileSection.FRIENDS -> FriendsSection(
                            // Kendi profili
                            myProfile = profile,
                            // Bilgi mesajları buraya
                            snackbarHostState = snackbarHostState,
                            // Arkadaş profili
                            onOpenFriend = onOpenFriend,
                            // Arkadaş Ekle
                            onOpenAddFriend = onOpenAddFriend,
                            // Paylaşılan ViewModel
                            viewModel = friendsViewModel
                        )
                        // Ayarlar
                        ProfileSection.SETTINGS -> SettingsSection(
                            // Durum
                            state = uiState,
                            // Tema
                            onThemeSelected = viewModel::onThemeSelected,
                            // Dürtme bildirimleri
                            onNotifyNudgesChange = viewModel::onNotifyNudgesChange,
                            // İstek bildirimleri
                            onNotifyRequestsChange = viewModel::onNotifyRequestsChange,
                            // Çıkış
                            onSignOutConfirmed = viewModel::onSignOutConfirmed
                        )
                    }
                }
            }
        }
        // Bilgi mesajları ekranın altında
        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

// Bölüm seçici: opak zeminli üç parçalı buton (sahnenin üstünde okunur)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileSectionSelector(
    // Seçili bölüm
    selected: ProfileSection,
    // Arkadaşlar bölümünün rozetindeki sayı
    incomingRequests: Int,
    // Seçim
    onSelect: (ProfileSection) -> Unit,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Parçalı buton satırı
    SingleChoiceSegmentedButtonRow(modifier = modifier.fillMaxWidth()) {
        // Her bölüm
        ProfileSection.entries.forEachIndexed { index, item ->
            // Parça
            SegmentedButton(
                // Seçili mi
                selected = item == selected,
                // Seçim
                onClick = { onSelect(item) },
                // Sıraya göre köşe şekli
                shape = SegmentedButtonDefaults.itemShape(index = index, count = ProfileSection.entries.size),
                // Opak renkler (kendi zemini üzerinde kontrast kontrol edilmiş çiftler)
                colors = SegmentedButtonDefaults.colors(
                    // Seçili zemin
                    activeContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    // Seçili yazı
                    activeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    // Seçili olmayan zemin (opak)
                    inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    // Seçili olmayan yazı
                    inactiveContentColor = MaterialTheme.colorScheme.onSurface
                ),
                // Onay işareti yerine boş (yazılar sığsın)
                icon = {}
            ) {
                // Yazı ve gerekirse rozet
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Bölümün adı
                    Text(text = stringResource(item.labelRes()), maxLines = 1)
                    // Arkadaşlar bölümünde bekleyen istek varsa sayı rozeti
                    if (item == ProfileSection.FRIENDS && incomingRequests > 0) {
                        // Küçük boşluk
                        Spacer(modifier = Modifier.width(YakamozTheme.spacing.extraSmall))
                        // Sayı (9'dan fazlaysa 9+)
                        Badge {
                            // Rozet yazısı
                            Text(text = if (incomingRequests > MAX_BADGE) stringResource(R.string.badge_count_overflow) else incomingRequests.toString())
                        }
                    }
                }
            }
        }
    }
}

// Bölümün adı
private fun ProfileSection.labelRes(): Int = when (this) {
    // "Profilim"
    ProfileSection.ME -> R.string.profile_section_me
    // "Arkadaşlar"
    ProfileSection.FRIENDS -> R.string.profile_section_friends
    // "Ayarlar"
    ProfileSection.SETTINGS -> R.string.profile_section_settings
}

// Profilim bölümü: avatar ve seviye, unvanlar, hakkımda
@Composable
private fun MyProfileSection(
    // Kullanıcının profili
    profile: UserProfile,
    // "Odamı düzenle"
    onEditRoom: () -> Unit,
    // "Profili düzenle"
    onEditProfile: () -> Unit,
    // "Tüm unvanlar"
    onOpenTitles: () -> Unit
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Kartlar alt alta
    Column(verticalArrangement = Arrangement.spacedBy(spacing.medium)) {
        // Büyük avatar, nick, aktif unvan, element, seviye ve seri
        AvatarLevelCard(profile = profile, onEditRoom = onEditRoom)
        // Unvanlarım: vitrin
        SectionCard(
            // "Unvanlarım"
            title = stringResource(R.string.profile_titles_title),
            // Sağ üstte "2 / 13"
            action = {
                // Kazanılan / toplam
                Text(
                    // Metin
                    text = stringResource(R.string.profile_titles_count, profile.titles.earned.size, Title.entries.size),
                    // Küçük etiket
                    style = MaterialTheme.typography.labelMedium,
                    // İkincil renk (kart zemini üzerinde kontrast kontrol edildi)
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        ) {
            // Vitrin boşsa açıklama, doluysa çıkartmalar
            if (profile.titles.showcase.isEmpty()) {
                // Açıklama
                Text(text = stringResource(R.string.profile_titles_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                // Çıkartmalar
                ShowcaseRow(showcase = profile.titles.showcase)
            }
            // "Tüm unvanlar"
            TextButton(onClick = onOpenTitles) { Text(text = stringResource(R.string.profile_titles_open)) }
        }
        // Hakkımda
        SectionCard(title = stringResource(R.string.profile_about_title)) {
            // Yazı, etiketler, çalışma zamanı (boşsa davet metni)
            AboutContent(about = profile.about, emptyText = stringResource(R.string.profile_about_empty))
            // "Profili düzenle"
            FilledTonalButton(onClick = onEditProfile) {
                // Düzenle ikonu
                Icon(painter = painterResource(R.drawable.ic_edit), contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                // İkon ile yazı arasındaki standart boşluk
                Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                // Yazı
                Text(text = stringResource(R.string.profile_edit_button))
            }
        }
    }
}

// Avatar ve seviye kartı: büyük avatar, nick, aktif unvan, element rozeti, seviye çubuğu, seri ve "Odamı düzenle"
@Composable
private fun AvatarLevelCard(
    // Kullanıcının profili
    profile: UserProfile,
    // "Odamı düzenle" butonuna basılınca
    onEditRoom: () -> Unit
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Seviye ilerlemesi (puandan hesaplanır, okuma yok)
    val progress = remember(profile.totalPoints) { LevelProgress.fromPoints(profile.totalPoints) }
    // Telefonda animasyonlar açık mı
    val animated = rememberAnimationsEnabled()
    // Çubuğun doluluğu: puan değişince yeni değere yumuşakça kayar
    val barFraction by animateFloatAsState(
        // Hedef doluluk
        targetValue = progress.fraction,
        // Animasyonlar açıksa kısa kayma, kapalıysa anında
        animationSpec = if (animated) tween(LEVEL_BAR_ANIMATION_MILLIS) else snap(),
        // Android Studio animasyon aracında görünen ad
        label = "levelBar"
    )
    // Kutlama efektinin kumandası (element rozetine dokununca)
    val celebration = rememberCelebrationState()
    // Kartın sol üst köşesinin ekrandaki yeri
    var cardTopLeft by remember { mutableStateOf(Offset.Zero) }
    // Rozetin merkezinin ekrandaki yeri
    var badgeCenter by remember { mutableStateOf(Offset.Zero) }
    // Kart ve kutlama katmanı üst üste
    Box {
        // Büyük bento kart
        Card(
            // Ayarlar
            modifier = Modifier
                // Tam genişlik
                .fillMaxWidth()
                // Konumu kaydet
                .onGloballyPositioned { cardTopLeft = it.positionInRoot() },
            // Büyük bento kart şekli (20dp köşe)
            shape = MaterialTheme.shapes.large,
            // Kartın zemini, temanın standart kart tonu
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
        ) {
            // Kartın içeriği, ortalı
            Column(
                // İç boşluk
                modifier = Modifier.fillMaxWidth().padding(spacing.large),
                // Ortala
                horizontalAlignment = Alignment.CenterHorizontally,
                // Ögeler arasına küçük boşluk
                verticalArrangement = Arrangement.spacedBy(spacing.small)
            ) {
                // Büyük avatar (dokununca zıplar, uzun basınca düzenleyici açılır)
                ElementSpirit(
                    // Element
                    element = profile.element,
                    // Avatar
                    avatar = profile.avatar,
                    // Uzun basınca düzenleyici
                    onLongClick = onEditRoom,
                    // Ekran okuyucu için uzun basma eyleminin adı
                    onLongClickLabel = stringResource(R.string.room_edit_action),
                    // Boyut: genişlik ve üstte kalp için boşluk
                    modifier = Modifier.size(width = AVATAR_WIDTH, height = AVATAR_WIDTH * SPIRIT_HEIGHT_RATIO)
                )
                // Takma ad
                Text(text = profile.nick, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                // Aktif unvan (varsa)
                ActiveTitleLine(title = profile.titles.active)
                // Elementin rozeti; dokununca elementin kutlama efekti oynar
                ElementBadge(
                    // Element
                    element = profile.element,
                    // Rozetin merkezini kaydet
                    modifier = Modifier.onGloballyPositioned { badgeCenter = it.boundsInRoot().center },
                    // Ekran okuyucu: "Elementinle kutla"
                    onClickLabel = stringResource(R.string.profile_element_badge_action),
                    // Dokununca kutlama
                    onClick = { celebration.play(origin = badgeCenter - cardTopLeft) }
                )
                // "Kor · 2. seviye"
                Text(
                    // Seviyenin elemente göre adı ve numarası
                    text = stringResource(R.string.profile_level_title, stringResource(progress.level.nameRes(profile.element)), progress.level.number),
                    // Başlık stili
                    style = MaterialTheme.typography.titleMedium
                )
                // Mevcut toplam puan: "390 puan" (kart zemini üzerinde kontrast kontrol edildi)
                Text(
                    // Puan sayısı
                    text = pluralStringResource(R.plurals.profile_total_points, profile.totalPoints.toInt(), profile.totalPoints.toInt()),
                    // Öne çıkan büyük yazı
                    style = MaterialTheme.typography.titleLarge,
                    // Ana renk
                    color = MaterialTheme.colorScheme.primary
                )
                // Seviye çubuğu
                LinearProgressIndicator(
                    // Bu seviyedeki ilerleme
                    progress = { barFraction },
                    // Tam genişlik
                    modifier = Modifier.fillMaxWidth(),
                    // Doluluk ana renkte
                    color = MaterialTheme.colorScheme.primary,
                    // Boş kısım yüksek kart tonunda
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
                // Bir sonraki seviyeye kalan puan, en yüksek seviyede tebrik
                Text(
                    // Kalan puana göre metin
                    text = progress.pointsToNext?.let { remaining ->
                        // "Bir sonraki seviyeye 270 puan"
                        pluralStringResource(R.plurals.profile_level_to_next, remaining.toInt(), remaining.toInt())
                    } ?: stringResource(R.string.profile_level_max),
                    // Gövde stili
                    style = MaterialTheme.typography.bodyMedium,
                    // İkincil yazı rengi (kart zemini üzerinde kontrast kontrol edildi)
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // Serinin bugünkü hali
                val streakStatus = currentStreakStatus(profile.streak)
                // Çalışma serisi kapsülü
                StreakBadge(element = profile.element, status = streakStatus)
                // Serinin mesajı
                Text(
                    // Duruma göre metin
                    text = streakMessage(streakStatus),
                    // Gövde stili
                    style = MaterialTheme.typography.bodyMedium,
                    // İkincil yazı rengi (kart zemini üzerinde kontrast kontrol edildi)
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    // Ortalı
                    textAlign = TextAlign.Center
                )
                // "Odamı düzenle" butonu
                FilledTonalButton(onClick = onEditRoom) {
                    // Düzenle ikonu
                    Icon(painter = painterResource(R.drawable.ic_edit), contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                    // İkon ile yazı arasındaki standart boşluk
                    Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                    // "Odamı düzenle"
                    Text(text = stringResource(R.string.room_edit_action))
                }
            }
        }
        // Kutlama efekti kartın üstünde (dokunmaları engellemez)
        CelebrationLayer(state = celebration, element = profile.element)
    }
}

// Profil kartındaki avatarın genişliği
private val AVATAR_WIDTH = 132.dp

// Seviye çubuğunun yeni değere kayma süresi (milisaniye)
private const val LEVEL_BAR_ANIMATION_MILLIS = 800

// Rozette gösterilen en büyük sayı (fazlası 9+)
private const val MAX_BADGE = 9
