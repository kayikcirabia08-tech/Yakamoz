package com.rabis.yakamoz.feature.profile

import android.content.ClipData
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.ui.celebration.CelebrationLayer
import com.rabis.yakamoz.core.ui.celebration.rememberCelebrationState
import com.rabis.yakamoz.core.util.formatFriendCodeForDisplay
import com.rabis.yakamoz.domain.model.AppTheme
import com.rabis.yakamoz.domain.model.Avatar
import com.rabis.yakamoz.domain.model.CustomizationSection
import com.rabis.yakamoz.domain.model.DeskSetup
import com.rabis.yakamoz.domain.model.LevelProgress
import com.rabis.yakamoz.core.util.rememberAnimationsEnabled
import com.rabis.yakamoz.domain.model.RoomSetup
import com.rabis.yakamoz.core.avatar.ElementSpirit
import com.rabis.yakamoz.core.avatar.SPIRIT_HEIGHT_RATIO
import com.rabis.yakamoz.core.ui.StreakBadge
import com.rabis.yakamoz.core.ui.currentStreakStatus
import com.rabis.yakamoz.core.ui.streakMessage
import com.rabis.yakamoz.domain.model.Element
import com.rabis.yakamoz.domain.model.UserProfile
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Profil sekmesi: nick, element, e-posta, arkadaşlık kodu, tema seçici ve çıkış.
@Composable
fun ProfileScreen(
    // Kullanıcının profili (zaten açık olan profil dinleyicisinden gelir, burada ayrıca Firestore okunmaz)
    profile: UserProfile,
    // "Odamı düzenle" butonuna basılınca düzenleyiciyi verilen bölümle açar
    onEditRoom: (CustomizationSection) -> Unit,
    // Hilt'in oluşturduğu ViewModel
    viewModel: ProfileViewModel = hiltViewModel()
) {
    // Ekran durumunu yaşam döngüsüne uygun şekilde dinle
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // Ekranı çiz
    ProfileContent(
        // Kullanıcının profili
        profile = profile,
        // Güncel durum
        state = uiState,
        // Tema seçimi
        onThemeSelected = viewModel::onThemeSelected,
        // Çıkış onaylandı
        onSignOutConfirmed = viewModel::onSignOutConfirmed,
        // "Odamı düzenle"
        onEditRoom = { onEditRoom(CustomizationSection.AVATAR) }
    )
}

// Profil sekmesinin görünümü. ViewModel bilmez, bu sayede önizlemede de çizilebilir.
@Composable
private fun ProfileContent(
    // Kullanıcının profili
    profile: UserProfile,
    // Ekran durumu
    state: ProfileUiState,
    // Bir temaya basılınca çağrılır
    onThemeSelected: (AppTheme) -> Unit,
    // Çıkış onay penceresinde "Çıkış yap"a basılınca çağrılır
    onSignOutConfirmed: () -> Unit,
    // "Odamı düzenle" butonuna basılınca çağrılır
    onEditRoom: () -> Unit,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Alttan çıkan kısa bilgi mesajlarının (snackbar) durumu
    val snackbarHostState = remember { SnackbarHostState() }
    // Çıkış onay penceresi açık mı (ekran döndürülse de korunur)
    var showSignOutDialog by rememberSaveable { mutableStateOf(false) }
    // Panoya erişim
    val clipboard = LocalClipboard.current
    // Kopyalama gibi kısa işler için ekrana bağlı coroutine alanı
    val scope = rememberCoroutineScope()
    // Kodun ekranda ve panoda görünecek hali: ABC-DEF
    val displayCode = formatFriendCodeForDisplay(profile.friendCode)
    // Panodaki kaydın etiketi (bazı klavyeler ve pano geçmişi bunu gösterir)
    val clipLabel = stringResource(R.string.profile_friend_code_label)
    // "Kod kopyalandı" mesajı
    val copiedMessage = stringResource(R.string.profile_code_copied)
    // Kutlama efektinin kumandası
    val celebration = rememberCelebrationState()
    // Ekranın sol üst köşesinin telefon ekranındaki konumu (kutlama katmanı buradan başlar)
    var screenTopLeft by remember { mutableStateOf(Offset.Zero) }
    // Element rozetinin merkezinin telefon ekranındaki konumu (kaydırınca güncellenir)
    var badgeCenter by remember { mutableStateOf(Offset.Zero) }
    // Ekranın tamamı: içerik, kutlama katmanı ve en altta bilgi mesajı alanı
    Box(
        // Kutunun ayarları
        modifier = modifier
            // Tüm alanı kapla
            .fillMaxSize()
            // Konumunu kaydet (kutlamanın çıkış noktasını hesaplamak için)
            .onGloballyPositioned { coordinates -> screenTopLeft = coordinates.positionInRoot() }
    ) {
        // Kartları alt alta dizen, kaydırılabilir sütun
        Column(
            // Sütunun yerleşim ayarları
            modifier = Modifier
                // Tüm alanı kapla
                .fillMaxSize()
                // İçerik ekrana sığmazsa kaydırılabilsin
                .verticalScroll(rememberScrollState())
                // Ekran kenarlarından boşluk (yatay boşluk tüm ekranlarda aynı)
                .padding(horizontal = spacing.screenHorizontal, vertical = spacing.medium),
            // Kartlar arasına standart boşluk koy
            verticalArrangement = Arrangement.spacedBy(spacing.medium)
        ) {
            // E-posta doğrulanmadıysa en üstte bilgi kartı. Doğrulanınca kart küçülerek kaybolur.
            AnimatedVisibility(visible = state.email != null && !state.isEmailVerified) {
                // Doğrulama kartı
                VerifyEmailCard(email = state.email.orEmpty())
            }
            // Büyük avatar, seviye adı, bir sonraki seviyeye kalan puan ve "Odamı düzenle"
            AvatarLevelCard(profile = profile, onEditRoom = onEditRoom)
            // Nick, element rozeti ve e-posta
            ProfileHeaderCard(
                // Kullanıcının profili
                profile = profile,
                // E-posta (sadece kendi profilinde)
                email = state.email,
                // Rozetin konumu değişince kaydet
                onBadgePositioned = { center -> badgeCenter = center },
                // Rozete dokununca elementin kutlama efektini rozetin ortasından oynat
                onBadgeClick = { celebration.play(origin = badgeCenter - screenTopLeft) }
            )
            // Arkadaşlık kodu ve kopyalama butonu
            FriendCodeCard(
                // ABC-DEF biçimindeki kod
                displayCode = displayCode,
                // Kopyala butonuna basılınca
                onCopyClick = {
                    // Panoya yazma işi askıya alınabilen bir iş olduğu için coroutine içinde yapılır
                    scope.launch {
                        // Kodu düz metin olarak panoya koy
                        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(clipLabel, displayCode)))
                        // Android 13 ve üstünde sistem kopyalandığını kendisi gösterir. Daha eskilerde biz gösteririz.
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                            // "Kod kopyalandı"
                            snackbarHostState.showSnackbar(copiedMessage)
                        }
                    }
                }
            )
            // Tema seçici kartı
            ThemeCard(selectedTheme = state.selectedTheme, onThemeSelected = onThemeSelected)
            // Çıkış butonu: hata renginde, önce onay ister
            OutlinedButton(
                // Onay penceresini aç
                onClick = { showSignOutDialog = true },
                // Tam genişlik
                modifier = Modifier.fillMaxWidth(),
                // Buton sahnenin üstünde durduğu için opak zeminli, yazı ve ikon hata renginde
                // (hata rengi surfaceContainerLow üzerinde kontrast kontrol edildi)
                colors = ButtonDefaults.outlinedButtonColors(
                    // Opak buton zemini
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    // Yazı ve ikon rengi
                    contentColor = MaterialTheme.colorScheme.error
                )
            ) {
                // Çıkış ikonu
                Icon(
                    // İkon dosyası
                    painter = painterResource(R.drawable.ic_logout),
                    // Butonun yazısı zaten okunuyor
                    contentDescription = null,
                    // Material'ın buton ikonu boyutu
                    modifier = Modifier.size(ButtonDefaults.IconSize)
                )
                // İkon ile yazı arasındaki standart boşluk
                Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                // "Çıkış yap"
                Text(text = stringResource(R.string.profile_sign_out))
            }
        }
        // Kutlama efekti, kartların üstünde çizilir (dokunmaları engellemez)
        CelebrationLayer(state = celebration, element = profile.element)
        // Bilgi mesajlarının çıktığı alan, ekranın altında
        SnackbarHost(
            // Mesaj durumu
            hostState = snackbarHostState,
            // Alta ortalanmış
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
    // Çıkış onay penceresi
    if (showSignOutDialog) {
        // Onay penceresi
        SignOutDialog(
            // Onaylandı: pencereyi kapat ve çıkış yap
            onConfirm = {
                // Pencereyi kapat
                showSignOutDialog = false
                // Oturumu kapat
                onSignOutConfirmed()
            },
            // Vazgeçildi: sadece pencereyi kapat
            onDismiss = { showSignOutDialog = false }
        )
    }
}

// Avatar ve seviye kartı: büyük avatar, seviye adı, seviye çubuğu, bir sonraki seviyeye kalan puan ve "Odamı düzenle"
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
    // Çubuğun doluluğu: puan değişince (profil canlı dinlendiği için anında) yeni değere yumuşakça kayar
    val barFraction by animateFloatAsState(
        // Hedef doluluk
        targetValue = progress.fraction,
        // Animasyonlar açıksa kısa kayma, kapalıysa anında
        animationSpec = if (animated) tween(LEVEL_BAR_ANIMATION_MILLIS) else snap(),
        // Android Studio animasyon aracında görünen ad
        label = "levelBar"
    )
    // Büyük bento kart
    Card(
        // Kart ekran genişliğini kaplasın
        modifier = Modifier.fillMaxWidth(),
        // Büyük bento kart şekli (20dp köşe)
        shape = MaterialTheme.shapes.large,
        // Kartın zemini, temanın standart kart tonu
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        // Kartın içeriği, ortalı
        Column(
            // Kartın iç boşluğu
            modifier = Modifier
                // Tam genişlik
                .fillMaxWidth()
                // İç boşluk
                .padding(spacing.large),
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
            // "Kor · 2. seviye"
            Text(
                // Seviyenin elemente göre adı ve numarası
                text = stringResource(R.string.profile_level_title, stringResource(progress.level.nameRes(profile.element)), progress.level.number),
                // Başlık stili
                style = MaterialTheme.typography.titleMedium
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
            // Serinin bugünkü hali (profil canlı dinlendiği için seans kapanınca kendiliğinden güncellenir)
            val streakStatus = currentStreakStatus(profile.streak)
            // Çalışma serisi kapsülü: element simgesi ve gün sayısı
            StreakBadge(element = profile.element, status = streakStatus)
            // Serinin mesajı (sürdürmeye veya yeniden başlamaya teşvik eder)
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
                Icon(
                    // İkon dosyası
                    painter = painterResource(R.drawable.ic_edit),
                    // Butonun yazısı zaten okunuyor
                    contentDescription = null,
                    // Material'ın buton ikonu boyutu
                    modifier = Modifier.size(ButtonDefaults.IconSize)
                )
                // İkon ile yazı arasındaki standart boşluk
                Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                // "Odamı düzenle"
                Text(text = stringResource(R.string.room_edit_action))
            }
        }
    }
}

// E-posta doğrulama bilgi kartı (girişi engellemez, sadece hatırlatır)
@Composable
private fun VerifyEmailCard(
    // Doğrulama e-postasının gönderildiği adres
    email: String
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Bilgi kartı, ikincil kutu renginde
    Card(
        // Kart ekran genişliğini kaplasın
        modifier = Modifier.fillMaxWidth(),
        // Standart bento kart şekli (16dp köşe)
        shape = MaterialTheme.shapes.medium,
        // Kartın zemin ve yazı renkleri
        colors = CardDefaults.cardColors(
            // Kart zemini
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            // Kart üzerindeki yazı
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        )
    ) {
        // Kartın içeriği
        Column(
            // Kartın iç boşluğu
            modifier = Modifier.padding(spacing.medium),
            // Başlık ile metin arasına çok küçük boşluk
            verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)
        ) {
            // "E-postanı doğrula"
            Text(text = stringResource(R.string.profile_verify_email_title), style = MaterialTheme.typography.titleSmall)
            // "Doğrulama e-postası ... adresine gönderildi"
            Text(
                // E-postayı metnin içine yerleştir
                text = stringResource(R.string.profile_verify_email_body, email),
                // Gövde metni stili
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

// Profil başlık kartı: nick, element rozeti ve e-posta
@Composable
private fun ProfileHeaderCard(
    // Kullanıcının profili
    profile: UserProfile,
    // Kullanıcının e-postası (sadece kendi profilinde gösterilir, henüz okunmadıysa null)
    email: String?,
    // Rozetin merkezinin telefon ekranındaki konumu değişince çağrılır
    onBadgePositioned: (Offset) -> Unit,
    // Rozete dokununca çağrılır
    onBadgeClick: () -> Unit
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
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
            // Kullanıcının takma adı
            Text(text = profile.nick, style = MaterialTheme.typography.headlineMedium)
            // Elementin rozeti (elementin kendi renginde). Dokununca elementin kutlama efekti oynar.
            ElementBadge(
                // Element
                element = profile.element,
                // Rozetin merkezini kaydet (kutlama buradan çıkar)
                modifier = Modifier.onGloballyPositioned { coordinates -> onBadgePositioned(coordinates.boundsInRoot().center) },
                // Ekran okuyucu: "Elementinle kutla"
                onClickLabel = stringResource(R.string.profile_element_badge_action),
                // Dokununca
                onClick = onBadgeClick
            )
            // E-posta okunduysa göster
            if (email != null) {
                // E-posta, ikincil yazı rengiyle
                Text(
                    // E-posta adresi
                    text = email,
                    // Gövde metni stili
                    style = MaterialTheme.typography.bodyMedium,
                    // İkincil yazı rengi (kart zemini üzerinde kontrast kontrol edildi)
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// Arkadaşlık kodu kartı: kod, kısa açıklama ve kopyalama butonu
@Composable
private fun FriendCodeCard(
    // ABC-DEF biçimindeki kod
    displayCode: String,
    // Kopyala butonuna basılınca çağrılır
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
        // Kart ekran genişliğini kaplasın
        modifier = Modifier.fillMaxWidth(),
        // Büyük bento kart şekli (20dp köşe)
        shape = MaterialTheme.shapes.large,
        // Kartın zemin ve yazı renkleri
        colors = CardDefaults.cardColors(
            // Kart zemini
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            // Kart üzerindeki yazı
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        // Yazılar solda, buton sağda
        Row(
            // Kartın iç boşluğu
            modifier = Modifier.padding(spacing.large),
            // Dikeyde ortala
            verticalAlignment = Alignment.CenterVertically,
            // Yazılar ile buton arasına standart boşluk
            horizontalArrangement = Arrangement.spacedBy(spacing.medium)
        ) {
            // Yazılar
            Column(
                // Kalan genişliği kapla
                modifier = Modifier.weight(1f),
                // Satırlar arasına çok küçük boşluk
                verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)
            ) {
                // "Arkadaşlık kodun"
                Text(text = stringResource(R.string.profile_friend_code_label), style = MaterialTheme.typography.labelLarge)
                // Kodun kendisi
                Text(text = displayCode, style = MaterialTheme.typography.headlineMedium)
                // "Arkadaşların seni bu kodla ekleyebilir."
                Text(text = stringResource(R.string.profile_friend_code_hint), style = MaterialTheme.typography.bodySmall)
            }
            // Kopyala butonu, ana renkte dolu yuvarlak buton
            FilledIconButton(
                // Basılınca kopyala ve ikonu onaya çevir
                onClick = {
                    // Panoya kopyala
                    onCopyClick()
                    // Onay işaretini göster
                    justCopied = true
                }
            ) {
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

// Tema seçici kartı: başlık, kısa açıklama ve beş temanın önizlemesi
@Composable
private fun ThemeCard(
    // Seçili tema
    selectedTheme: AppTheme?,
    // Bir temaya basılınca çağrılır
    onThemeSelected: (AppTheme) -> Unit
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Büyük bento kart
    Card(
        // Kart ekran genişliğini kaplasın
        modifier = Modifier.fillMaxWidth(),
        // Büyük bento kart şekli (20dp köşe)
        shape = MaterialTheme.shapes.large,
        // Kartın zemini, temanın standart kart tonu
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        // Kartın içeriği. Yatay boşluk yazılara ayrı verilir, böylece önizlemeler kart kenarına kadar kayabilir.
        Column(
            // Sadece dikey iç boşluk
            modifier = Modifier.padding(vertical = spacing.large),
            // Ögeler arasına küçük boşluk
            verticalArrangement = Arrangement.spacedBy(spacing.small)
        ) {
            // "Tema"
            Text(
                // Başlık metni
                text = stringResource(R.string.profile_theme_title),
                // Başlık stili
                style = MaterialTheme.typography.titleMedium,
                // Yatay iç boşluk
                modifier = Modifier.padding(horizontal = spacing.large)
            )
            // "Tema elementinden bağımsızdır..."
            Text(
                // Açıklama metni
                text = stringResource(R.string.profile_theme_subtitle),
                // Küçük gövde metni stili
                style = MaterialTheme.typography.bodySmall,
                // İkincil yazı rengi (kart zemini üzerinde kontrast kontrol edildi)
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                // Yatay iç boşluk
                modifier = Modifier.padding(horizontal = spacing.large)
            )
            // Beş temanın önizlemesi
            ThemePicker(
                // Seçili tema
                selectedTheme = selectedTheme,
                // Seçim
                onThemeSelected = onThemeSelected,
                // Başlıkla arasında biraz boşluk
                modifier = Modifier.padding(top = spacing.small),
                // Önizlemeler yazılarla aynı hizadan başlasın
                contentPadding = PaddingValues(horizontal = spacing.large)
            )
        }
    }
}

// Çıkış onay penceresi
@Composable
private fun SignOutDialog(
    // "Çıkış yap"a basılınca
    onConfirm: () -> Unit,
    // "Vazgeç"e basılınca veya pencere dışına dokununca
    onDismiss: () -> Unit
) {
    // Material onay penceresi
    AlertDialog(
        // Pencere dışına dokununca veya geri tuşunda kapat
        onDismissRequest = onDismiss,
        // Üstteki ikon
        icon = { Icon(painter = painterResource(R.drawable.ic_logout), contentDescription = null) },
        // "Çıkış yapılsın mı?"
        title = { Text(text = stringResource(R.string.sign_out_dialog_title)) },
        // Açıklama
        text = { Text(text = stringResource(R.string.sign_out_dialog_body)) },
        // Onay butonu
        confirmButton = {
            // "Çıkış yap"
            TextButton(onClick = onConfirm) {
                // Buton yazısı
                Text(text = stringResource(R.string.sign_out_dialog_confirm))
            }
        },
        // Vazgeç butonu
        dismissButton = {
            // "Vazgeç"
            TextButton(onClick = onDismiss) {
                // Buton yazısı
                Text(text = stringResource(R.string.sign_out_dialog_cancel))
            }
        }
    )
}

// Profil kartındaki avatarın genişliği
private val AVATAR_WIDTH = 132.dp

// Kopyalandı onayının ekranda kalma süresi (milisaniye)
private const val COPIED_FEEDBACK_MILLIS = 1_500L

// Android Studio önizlemesi: e-postası doğrulanmamış kullanıcı
@Preview(showBackground = true)
@Composable
private fun ProfileContentPreview() {
    // Toprak temasıyla göster
    YakamozTheme(appTheme = AppTheme.EARTH) {
        // Örnek durumla ekranı çiz
        ProfileContent(
            // Örnek profil
            profile = UserProfile(
                // Örnek kimlik
                uid = "preview",
                // Örnek takma ad
                nick = "Yakamoz",
                // Örnek kod
                friendCode = "ABC234",
                // Örnek element
                element = Element.WATER,
                // Hak kullanılmadı
                elementChanged = false,
                // Puan yok
                totalPoints = 0L,
                // Aktif puan yok
                activePoints = 0L,
                // Varsayılan avatar
                avatar = Avatar.Default,
                // Boş masa
                desk = DeskSetup.resolve(points = 0L),
                // Boş oda
                room = RoomSetup.resolve(points = 0L),
                // Fotoğraf yok
                avatarVersion = 0L,
                // Zaman önemsiz
                createdAtMillis = null
            ),
            // Doğrulanmamış e-posta, seçili tema Toprak
            state = ProfileUiState(email = "ornek@mail.com", isEmailVerified = false, selectedTheme = AppTheme.EARTH),
            // Önizlemede butonlar bir şey yapmaz
            onThemeSelected = {},
            // Önizlemede boş
            onSignOutConfirmed = {},
            // Önizlemede boş
            onEditRoom = {}
        )
    }
}

// Seviye çubuğunun yeni değere kayma süresi (milisaniye)
private const val LEVEL_BAR_ANIMATION_MILLIS = 800
