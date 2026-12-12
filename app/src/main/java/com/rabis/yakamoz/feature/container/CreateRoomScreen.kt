package com.rabis.yakamoz.feature.container

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.room.SharedIsometricRoom
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.ui.SceneTextScrim
import com.rabis.yakamoz.domain.model.RoomWall
import com.rabis.yakamoz.domain.model.SharedRoomLimits
import com.rabis.yakamoz.domain.model.UserProfile
import com.rabis.yakamoz.domain.model.isUnlocked
import com.rabis.yakamoz.feature.room.optionLabelRes
import com.rabis.yakamoz.feature.social.FriendAvatar

// "Oda kur" ekranı: oda adı, koltuk sayısı (2-8), duvar rengi, canlı önizleme ve davet edilecek arkadaşlar.
// Sadece arkadaşlar davet edilebilir; davet edilen kişi daveti gelen kutusundan alır ve kabul edince üye olur.
@Composable
fun CreateRoomScreen(
    // Kullanıcının toplam puanı (duvar renklerinin kilidi)
    totalPoints: Long,
    // Geri
    onBack: () -> Unit,
    // Oda kurulunca odayı aç
    onCreated: (String) -> Unit,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier,
    // Ekranın ViewModel'i (Hilt verir)
    viewModel: CreateRoomViewModel = hiltViewModel()
) {
    // Ekran durumu
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Oda adı (ekran döndürülünce de korunur)
    var name by rememberSaveable { mutableStateOf("") }
    // Alt mesajlar
    val snackbarHostState = remember { SnackbarHostState() }
    // Metinler için bağlam
    val context = LocalContext.current
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Olayları işle
    LaunchedEffect(viewModel) {
        // Her olay için
        viewModel.events.collect { event ->
            // Türüne göre
            when (event) {
                // Kuruldu: odayı aç (gönderilemeyen davetler oda ekranındaki "Davet et" ile tekrar gönderilebilir)
                is CreateRoomEvent.Created -> onCreated(event.roomId)
                // Kurulamadı
                CreateRoomEvent.Failed -> snackbarHostState.showSnackbar(context.getString(R.string.create_room_failed))
            }
        }
    }
    // İçerik ve alt mesajlar
    androidx.compose.foundation.layout.Box(modifier = modifier.fillMaxSize()) {
        // Kaydırılabilir liste
        LazyColumn(
            // Tüm alan
            modifier = Modifier.fillMaxSize(),
            // Kenar boşlukları
            contentPadding = PaddingValues(horizontal = spacing.screenHorizontal, vertical = spacing.small),
            // Kartlar arası boşluk
            verticalArrangement = Arrangement.spacedBy(spacing.medium)
        ) {
            // Geri ve başlık
            item {
                // Alt alta
                Column(verticalArrangement = Arrangement.spacedBy(spacing.small)) {
                    // Geri butonu (opak zeminli)
                    FilledTonalIconButton(onClick = onBack) {
                        // Geri oku
                        Icon(painter = painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.container_back))
                    }
                    // Başlık koruyucu zeminde
                    SceneTextScrim {
                        // "Oda kur"
                        Text(text = stringResource(R.string.create_room_title), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                    }
                }
            }
            // Ayarlar kartı
            item {
                // Opak kart
                FormCard {
                    // Canlı önizleme (kurucu ve seçilen arkadaşların koltukları dolu görünmez, sadece koltuk sayısı)
                    SharedIsometricRoom(
                        // Duvar
                        wall = state.wall,
                        // Koltuklar
                        capacity = state.seats,
                        // Henüz kimse yok
                        seats = emptyList(),
                        // Boyut
                        modifier = Modifier.fillMaxWidth().height(PREVIEW_HEIGHT)
                    )
                    // Oda adı
                    OutlinedTextField(
                        // Değer
                        value = name,
                        // Değişince
                        onValueChange = { value ->
                            // Sınırı aşmadan sakla
                            name = value.take(SharedRoomLimits.MAX_NAME_LENGTH)
                            // Hata varsa kalksın
                            viewModel.onNameChanged()
                        },
                        // Tam genişlik
                        modifier = Modifier.fillMaxWidth(),
                        // "Oda adı"
                        label = { Text(stringResource(R.string.create_room_name_label)) },
                        // Tek satır
                        singleLine = true,
                        // Hata
                        isError = state.nameError,
                        // Hata mesajı veya sayaç
                        supportingText = {
                            // Hata varsa mesaj, yoksa karakter sayısı
                            Text(
                                // Metin
                                text = if (state.nameError) stringResource(R.string.create_room_name_error)
                                else stringResource(R.string.create_room_name_counter, name.length, SharedRoomLimits.MAX_NAME_LENGTH)
                            )
                        },
                        // Cümle başı büyük harf
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                    )
                    // "Koltuk sayısı"
                    Text(text = stringResource(R.string.create_room_seats_label), style = MaterialTheme.typography.titleSmall)
                    // 2-8 arası parçalı seçici
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        // Seçenekler
                        val options = (SharedRoomLimits.MIN_SEATS..SharedRoomLimits.MAX_SEATS).toList()
                        // Her seçenek
                        options.forEachIndexed { index, seats ->
                            // Bir parça
                            SegmentedButton(
                                // Seçili mi
                                selected = state.seats == seats,
                                // Seç
                                onClick = { viewModel.onSeatsChanged(seats) },
                                // Şekil
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                                // Seçili işareti yer kaplamasın, sayılar sığsın
                                icon = {},
                                // Dar iç boşluk
                                contentPadding = PaddingValues(horizontal = spacing.extraSmall)
                            ) {
                                // Sayı
                                Text(text = seats.toString())
                            }
                        }
                    }
                    // "Duvar rengi"
                    Text(text = stringResource(R.string.create_room_wall_label), style = MaterialTheme.typography.titleSmall)
                    // Duvar seçenekleri yan yana, sığmazsa alt satıra geçer
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.small), modifier = Modifier.fillMaxWidth()) {
                        // Her duvar
                        RoomWall.entries.forEach { wall ->
                            // Açık mı (kurucunun puanıyla)
                            val unlocked = wall.isUnlocked(totalPoints)
                            // Seçim çipi
                            FilterChip(
                                // Seçili mi
                                selected = state.wall == wall,
                                // Seç
                                onClick = { viewModel.onWallChanged(wall) },
                                // Kilitliyse seçilemez
                                enabled = unlocked,
                                // Ad
                                label = { Text(stringResource(wall.optionLabelRes())) },
                                // Kilitliyse kilit ikonu
                                leadingIcon = if (unlocked) null else {
                                    // Kilit
                                    { Icon(painter = painterResource(R.drawable.ic_lock), contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
                                }
                            )
                        }
                    }
                }
            }
            // Davet başlığı
            item {
                // Koruyucu zeminde
                SceneTextScrim {
                    // "Arkadaşlarını davet et (1/3)"
                    Text(
                        // Metin
                        text = stringResource(R.string.create_room_invite_label, state.selected.size, state.maxInvites),
                        // Başlık stili
                        style = MaterialTheme.typography.titleMedium,
                        // Zemin üzerindeki yazı rengi
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
            // Arkadaş listesi
            val friends = state.friends
            // Duruma göre
            when {
                // Yükleniyor
                friends == null -> item {
                    // Gösterge ortada
                    androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                }
                // Hiç arkadaş yok
                friends.isEmpty() -> item {
                    // Opak kart
                    FormCard {
                        // Açıklama
                        Text(text = stringResource(R.string.create_room_no_friends), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                // Arkadaşlar
                else -> items(friends, key = { it.uid }) { friend ->
                    // Satır
                    FriendPickRow(
                        // Profil
                        profile = friend,
                        // Seçili mi
                        selected = friend.uid in state.selected,
                        // Seçilebilir mi (yer varsa veya zaten seçiliyse)
                        enabled = friend.uid in state.selected || state.selected.size < state.maxInvites,
                        // Seçimi değiştir
                        onToggle = { viewModel.onToggleFriend(friend.uid) }
                    )
                }
            }
            // Kur butonu
            item {
                // Sağa yaslı
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = spacing.small), horizontalArrangement = Arrangement.End) {
                    // "Odayı kur"
                    Button(onClick = { viewModel.onCreate(name) }, enabled = !state.busy && name.isNotBlank()) {
                        // Kuruluyorsa gösterge, değilse yazı
                        if (state.busy) {
                            // Küçük gösterge
                            CircularProgressIndicator(modifier = Modifier.size(PROGRESS_SIZE), strokeWidth = PROGRESS_STROKE)
                        } else {
                            // Yazı (davet sayısıyla)
                            Text(
                                text = if (state.selected.isEmpty()) stringResource(R.string.create_room_submit)
                                else pluralStringResource(R.plurals.create_room_submit_with_invites, state.selected.size, state.selected.size)
                            )
                        }
                    }
                }
            }
        }
        // Alt mesajlar
        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

// Ekrandaki opak kartların ortak görünümü
@Composable
private fun FormCard(
    // Kartın içeriği
    content: @Composable () -> Unit
) {
    // Opak kart
    Card(
        // Tam genişlik
        modifier = Modifier.fillMaxWidth(),
        // Kart şekli
        shape = MaterialTheme.shapes.large,
        // Kart zemini
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        // İçerik alt alta
        Column(modifier = Modifier.padding(YakamozTheme.spacing.large), verticalArrangement = Arrangement.spacedBy(YakamozTheme.spacing.medium)) {
            // İçerik
            content()
        }
    }
}

// Davet edilecek arkadaş satırı: avatar, ad ve onay kutusu (satırın tamamı dokunulabilir)
@Composable
private fun FriendPickRow(
    // Arkadaşın profili
    profile: UserProfile,
    // Seçili mi
    selected: Boolean,
    // Seçilebilir mi
    enabled: Boolean,
    // Seçimi değiştir
    onToggle: () -> Unit
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Opak kart
    Card(
        // Tam genişlik ve dokunulabilir satır
        modifier = Modifier
            // Tam genişlik
            .fillMaxWidth()
            // Onay kutusu gibi davranır
            .toggleable(value = selected, enabled = enabled, role = Role.Checkbox, onValueChange = { onToggle() }),
        // Kart şekli
        shape = MaterialTheme.shapes.medium,
        // Kart zemini
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        // Yan yana
        Row(
            // İç boşluk
            modifier = Modifier.padding(horizontal = spacing.medium, vertical = spacing.small),
            // Dikeyde ortala
            verticalAlignment = Alignment.CenterVertically,
            // Aradaki boşluk
            horizontalArrangement = Arrangement.spacedBy(spacing.medium)
        ) {
            // Avatar
            FriendAvatar(profile = profile, working = false, width = PICK_AVATAR_WIDTH)
            // Ad
            Text(text = profile.nick, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            // Onay kutusu (dokunuşu satır alır)
            Checkbox(checked = selected, onCheckedChange = null, enabled = enabled)
        }
    }
}

// Önizlemenin yüksekliği
private val PREVIEW_HEIGHT = 170.dp

// Arkadaş satırındaki avatarın genişliği
private val PICK_AVATAR_WIDTH = 36.dp

// Butondaki göstergenin boyutu
private val PROGRESS_SIZE = 18.dp

// Butondaki göstergenin çizgi kalınlığı
private val PROGRESS_STROKE = 2.dp
