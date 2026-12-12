package com.rabis.yakamoz.feature.social

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.ui.SectionCard
import com.rabis.yakamoz.core.util.rememberCurrentTimeMillis
import com.rabis.yakamoz.domain.model.SocialLimits
import com.rabis.yakamoz.domain.model.UserProfile

// Arkadaşlar bölümünün iç sekmeleri
private enum class FriendsTab {
    // Tüm arkadaşlar
    ALL,

    // Şu an odakta olanlar
    WORKING,

    // Gelen ve gönderilen istekler
    PENDING
}

// Sekmenin adı
private fun FriendsTab.labelRes(): Int = when (this) {
    // "Tümü"
    FriendsTab.ALL -> R.string.friends_tab_all
    // "Çalışanlar"
    FriendsTab.WORKING -> R.string.friends_tab_working
    // "Bekleyen"
    FriendsTab.PENDING -> R.string.friends_tab_pending
}

// Rozette gösterilen en büyük sayı (fazlası "9+")
private const val MAX_BADGE = 9

// Profil sekmesindeki Arkadaşlar bölümü: iç sekmeler (Tümü, Çalışanlar, Bekleyen) ve sağda "Arkadaş Ekle".
// Kayıtlar ve arkadaşların profilleri sadece bu bölüm görünürken dinlenir.
@Composable
fun FriendsSection(
    // Kullanıcının kendi profili (dürtmede nick'i gönderilir)
    myProfile: UserProfile,
    // Bilgi mesajlarının gösterileceği alan
    snackbarHostState: SnackbarHostState,
    // Bir arkadaşa dokununca onun profilini açar
    onOpenFriend: (uid: String) -> Unit,
    // "Arkadaş Ekle" ekranını açar
    onOpenAddFriend: () -> Unit,
    // ViewModel (Arkadaş Ekle ekranıyla paylaşılır)
    viewModel: FriendsViewModel
) {
    // Ekran durumu
    val state by viewModel.uiState.collectAsStateWithLifecycle()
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
    // Seçili iç sekme (ekran döndürülse de korunur)
    var tab by rememberSaveable { mutableStateOf(FriendsTab.ALL) }
    // Dürtme penceresinin açık olduğu arkadaşın kimliği (yoksa null)
    var nudgeTarget by rememberSaveable { mutableStateOf<String?>(null) }
    // "Çalışıyor" bilgisi için şu anki zaman (30 saniyede bir tazelenir, okuma yok)
    val now = rememberCurrentTimeMillis()
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Alt alta
    Column(verticalArrangement = Arrangement.spacedBy(spacing.medium)) {
        // Sekmeler solda (kalan genişliğe eşit bölünmüş), "Arkadaş Ekle" sağda: kaydırmadan sığar
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.small)) {
            // Parçalı seçici
            SingleChoiceSegmentedButtonRow(modifier = Modifier.weight(1f)) {
                // Her sekme
                FriendsTab.entries.forEachIndexed { index, item ->
                    // Parça
                    SegmentedButton(
                        // Seçili mi
                        selected = item == tab,
                        // Seç
                        onClick = { tab = item },
                        // Sıraya göre köşe şekli
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = FriendsTab.entries.size),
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
                        // Yazılar sığsın diye dar iç boşluk
                        contentPadding = PaddingValues(horizontal = spacing.extraSmall),
                        // Onay işareti yok (yazılar sığsın)
                        icon = {}
                    ) {
                        // Yazı ve gerekirse rozet
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Sekmenin adı (dar ekranda küçük yazı, sığmazsa üç nokta)
                            Text(
                                text = stringResource(item.labelRes()),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            // Bekleyen sekmesinde gelen istek varsa sayı rozeti
                            if (item == FriendsTab.PENDING && state.incoming.isNotEmpty()) {
                                // Küçük boşluk
                                Spacer(modifier = Modifier.width(spacing.extraSmall))
                                // Sayı (9'dan fazlaysa 9+)
                                Badge {
                                    // Rozet yazısı
                                    Text(text = if (state.incoming.size > MAX_BADGE) stringResource(R.string.badge_count_overflow) else state.incoming.size.toString())
                                }
                            }
                        }
                    }
                }
            }
            // Renkli, ikonlu "Arkadaş Ekle" butonu
            FilledIconButton(
                // Arkadaş Ekle ekranını aç
                onClick = onOpenAddFriend,
                // Ana renk (kendi zemini üzerinde kontrast kontrol edilmiş çift)
                colors = IconButtonDefaults.filledIconButtonColors(
                    // Zemin
                    containerColor = MaterialTheme.colorScheme.primary,
                    // İkon
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                // Kişi ekle ikonu, ekran okuyucu "Arkadaş Ekle" okur
                Icon(painter = painterResource(R.drawable.ic_person_add), contentDescription = stringResource(R.string.friends_add_open))
            }
        }
        // Duruma göre içerik
        when {
            // Yükleniyor
            state.loading -> Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            // Okunamadı
            state.loadFailed -> SectionCard(title = stringResource(R.string.friends_load_error)) {
                // Tekrar dene
                TextButton(onClick = viewModel::onRetry) { Text(text = stringResource(R.string.friends_retry)) }
            }
            // Tümü
            tab == FriendsTab.ALL -> FriendListCard(
                // Çalışanlar önce, sonra ada göre
                entries = state.friends.sortedByDescending { it.profile?.focusPresence?.isWorkingAt(now) == true },
                // Durum
                state = state,
                // Şu an
                nowMillis = now,
                // Boşken
                emptyText = stringResource(R.string.friends_empty),
                // Profil aç
                onOpenFriend = onOpenFriend,
                // Dürt
                onNudge = { nudgeTarget = it }
            )
            // Çalışanlar
            tab == FriendsTab.WORKING -> FriendListCard(
                // Sadece şu an çalışanlar
                entries = state.friends.filter { it.profile?.focusPresence?.isWorkingAt(now) == true },
                // Durum
                state = state,
                // Şu an
                nowMillis = now,
                // Boşken
                emptyText = stringResource(R.string.friends_working_empty),
                // Profil aç
                onOpenFriend = onOpenFriend,
                // Dürt
                onNudge = { nudgeTarget = it }
            )
            // Bekleyen
            else -> PendingCards(state = state, onAccept = viewModel::onAccept, onRemove = viewModel::onRemove)
        }
    }
    // Dürtme penceresi
    nudgeTarget?.let { targetUid ->
        // Hedefin profili (liste değiştiyse panel kapanır)
        val target = state.friends.firstOrNull { it.uid == targetUid }?.profile
        // Hedef yoksa paneli kapat
        if (target == null) {
            // Kapat
            nudgeTarget = null
        } else {
            // Mesaj seçme paneli
            NudgeSheet(
                // Hedefin nick'i
                nick = target.nick,
                // Elementi
                element = target.element,
                // Avatarı
                avatar = target.avatar,
                // Mesaj seçildi: gönder, sonucu panele bildir
                onSend = { message, onResult -> viewModel.onNudge(otherUid = targetUid, myNick = myProfile.nick, message = message, onResult = onResult) },
                // Panel kapandı
                onDismiss = { nudgeTarget = null }
            )
        }
    }
}

// Arkadaş listesi kartı (Tümü ve Çalışanlar sekmeleri)
@Composable
private fun FriendListCard(
    // Gösterilecek kişiler
    entries: List<FriendEntry>,
    // Durum (sayaç ve meşgul kişiler)
    state: FriendsUiState,
    // Şu an
    nowMillis: Long,
    // Liste boşken gösterilecek metin
    emptyText: String,
    // Profil aç
    onOpenFriend: (String) -> Unit,
    // Dürt
    onNudge: (String) -> Unit
) {
    // Bölüm kartı, sağ üstte "3 / 50"
    SectionCard(
        // "Arkadaşlarım"
        title = stringResource(R.string.friends_list_title),
        // Kullanılan yer
        action = {
            // "3 / 50"
            Text(
                // Metin
                text = stringResource(R.string.friends_list_count, state.usedSlots, SocialLimits.MAX_FRIENDS),
                // Küçük etiket
                style = MaterialTheme.typography.labelMedium,
                // İkincil renk (kart zemini üzerinde kontrast kontrol edildi)
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    ) {
        // Boşsa açıklama
        if (entries.isEmpty()) {
            // Boş durum metni
            Text(text = emptyText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // Her kişi
        entries.forEach { entry ->
            // Profil okunabildiyse tam satır, okunamadıysa sade satır
            val profile = entry.profile
            // Profil yoksa
            if (profile == null) {
                // Sade satır
                RequestRow(entry = entry, busy = false, actions = {})
            } else {
                // Arkadaş satırı
                FriendRow(
                    // Profil
                    profile = profile,
                    // Şu an
                    nowMillis = nowMillis,
                    // Profili aç
                    onClick = { onOpenFriend(entry.uid) },
                    // Dürt
                    onNudge = { onNudge(entry.uid) },
                    // Dürtme gönderiliyor mu
                    busy = entry.uid in state.busyUids
                )
            }
        }
    }
}

// Bekleyen sekmesi: gelen istekler (kabul, reddet) ve gönderilen istekler (geri al)
@Composable
private fun PendingCards(
    // Durum
    state: FriendsUiState,
    // Kabul
    onAccept: (String) -> Unit,
    // Reddet veya geri al
    onRemove: (String) -> Unit
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Hiç istek yoksa
    if (state.incoming.isEmpty() && state.outgoing.isEmpty()) {
        // Boş kart
        SectionCard(title = stringResource(R.string.friends_tab_pending)) {
            // "Bekleyen istek yok."
            Text(text = stringResource(R.string.friends_pending_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // Dur
        return
    }
    // Kartlar alt alta
    Column(verticalArrangement = Arrangement.spacedBy(spacing.medium)) {
        // Gelen istekler
        if (state.incoming.isNotEmpty()) {
            // Bölüm kartı
            SectionCard(title = stringResource(R.string.friends_incoming_title)) {
                // Her istek
                state.incoming.forEach { entry ->
                    // İstek satırı: kabul ve reddet
                    RequestRow(
                        // Kişi
                        entry = entry,
                        // İşlem sürüyor mu
                        busy = entry.uid in state.busyUids,
                        // Sağdaki butonlar
                        actions = {
                            // Reddet (ikon)
                            IconButton(onClick = { onRemove(entry.uid) }, enabled = entry.uid !in state.busyUids) {
                                // Kapat ikonu
                                Icon(painter = painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.friends_reject))
                            }
                            // Kabul et
                            Button(onClick = { onAccept(entry.uid) }, enabled = entry.uid !in state.busyUids) {
                                // "Kabul et"
                                Text(text = stringResource(R.string.friends_accept))
                            }
                        }
                    )
                }
            }
        }
        // Gönderilen istekler
        if (state.outgoing.isNotEmpty()) {
            // Bölüm kartı
            SectionCard(title = stringResource(R.string.friends_outgoing_title), subtitle = stringResource(R.string.friends_outgoing_subtitle)) {
                // Her istek
                state.outgoing.forEach { entry ->
                    // İstek satırı: geri al
                    RequestRow(
                        // Kişi
                        entry = entry,
                        // İşlem sürüyor mu
                        busy = entry.uid in state.busyUids,
                        // Sağdaki buton
                        actions = {
                            // "Geri al"
                            TextButton(onClick = { onRemove(entry.uid) }, enabled = entry.uid !in state.busyUids) {
                                // Metin
                                Text(text = stringResource(R.string.friends_cancel_request))
                            }
                        }
                    )
                }
            }
        }
    }
}

// İstek satırı: küçük avatar, nick ve sağda butonlar
@Composable
private fun RequestRow(
    // Kişi
    entry: FriendEntry,
    // İşlem sürüyor
    busy: Boolean,
    // Sağdaki butonlar
    actions: @Composable () -> Unit
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Satır
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.small)) {
        // Profil varsa avatar
        entry.profile?.let { profile -> FriendAvatar(profile = profile, working = false, width = REQUEST_AVATAR_WIDTH) }
        // Nick (profil yoksa "Profil yüklenemedi")
        Text(
            // Metin
            text = entry.profile?.nick ?: stringResource(R.string.friends_profile_missing),
            // Stil
            style = MaterialTheme.typography.titleSmall,
            // Kalan genişlik
            modifier = Modifier.weight(1f),
            // Tek satır
            maxLines = 1,
            // Sığmazsa üç nokta
            overflow = TextOverflow.Ellipsis
        )
        // İşlem sürüyorsa küçük gösterge
        if (busy) CircularProgressIndicator(modifier = Modifier.size(BUSY_INDICATOR_SIZE))
        // Butonlar
        actions()
    }
}

// İstek satırındaki avatarın genişliği
private val REQUEST_AVATAR_WIDTH = 36.dp

// Meşgul göstergesinin boyutu
private val BUSY_INDICATOR_SIZE = 20.dp
