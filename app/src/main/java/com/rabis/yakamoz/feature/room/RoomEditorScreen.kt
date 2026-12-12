package com.rabis.yakamoz.feature.room

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.room.IsometricRoom
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.ui.SceneTextScrim
import com.rabis.yakamoz.domain.model.Customization
import com.rabis.yakamoz.domain.model.CustomizationSection
import com.rabis.yakamoz.domain.model.CustomizationSlot
import com.rabis.yakamoz.domain.model.Element
import com.rabis.yakamoz.domain.model.UserProfile
import com.rabis.yakamoz.domain.model.unlockCost
import kotlinx.coroutines.launch

// "Odamı düzenle" ekranı: üstte odanın canlı önizlemesi, altında Avatar, Masa ve Oda sekmeleri.
// Her yuvanın seçenekleri yana kayan kartlardır. Açık seçenekler seçilebilir; kilitliler soluk görünür ve kaç puanda
// açılacağını yazar. Seçim değiştikçe önizleme anında güncellenir, "Kaydet" ile tek bir yazmada saklanır.
@Composable
fun RoomEditorScreen(
    // Kullanıcının profili (seçimler ve puan buradan gelir, ayrıca okunmaz)
    profile: UserProfile,
    // Ekranı kapat
    onBack: () -> Unit,
    // Hilt'in oluşturduğu ViewModel
    viewModel: RoomEditorViewModel = hiltViewModel()
) {
    // Ekran durumunu yaşam döngüsüne uygun şekilde dinle
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // "Kaydedilmesin mi?" penceresi açık mı (ekran döndürülse de korunur)
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }
    // İlk açılışta taslağı profilin seçimleriyle başlat
    LaunchedEffect(Unit) {
        // Taslağı başlat (zaten başladıysa bir şey yapmaz)
        viewModel.start(profile)
    }
    // Kaydedilince ekranı kapat
    LaunchedEffect(state.saved) {
        // Kaydedildiyse geri dön
        if (state.saved) onBack()
    }
    // Kaydedilmemiş değişiklik varken geri tuşu önce sorsun
    BackHandler(enabled = state.hasChanges && !state.saved) {
        // Onay penceresini aç
        showDiscardDialog = true
    }
    // Taslak hazırsa ekranı çiz
    val draft = state.draft ?: return
    // Ekranın görünümü
    RoomEditorContent(
        // Kullanıcının elementi
        element = profile.element,
        // Toplam puan
        points = profile.totalPoints,
        // Seçimler
        draft = draft,
        // Durum
        state = state,
        // Geri butonu: değişiklik varsa önce sor
        onBack = { if (state.hasChanges) showDiscardDialog = true else onBack() },
        // Sekme değişimi
        onSectionSelected = viewModel::onSectionSelected,
        // Seçim
        onOptionSelected = viewModel::onOptionSelected,
        // Kaydet
        onSave = { viewModel.onSave(profile.uid) }
    )
    // Kaydetmeden çıkma onayı
    if (showDiscardDialog) {
        // Onay penceresi
        AlertDialog(
            // Dışına basınca pencereyi kapat
            onDismissRequest = { showDiscardDialog = false },
            // "Değişiklikler kaydedilmesin mi?"
            title = { Text(text = stringResource(R.string.room_editor_discard_title)) },
            // "Yaptığın seçimler kaybolacak."
            text = { Text(text = stringResource(R.string.room_editor_discard_body)) },
            // "Kaydetmeden çık"
            confirmButton = {
                // Çıkış butonu
                TextButton(
                    // Pencereyi kapat ve ekrandan çık
                    onClick = {
                        // Pencereyi kapat
                        showDiscardDialog = false
                        // Ekrandan çık
                        onBack()
                    }
                ) {
                    // Buton yazısı
                    Text(text = stringResource(R.string.room_editor_discard_confirm))
                }
            },
            // "Düzenlemeye dön"
            dismissButton = {
                // Vazgeç butonu
                TextButton(onClick = { showDiscardDialog = false }) {
                    // Buton yazısı
                    Text(text = stringResource(R.string.room_editor_discard_dismiss))
                }
            }
        )
    }
}

// Ekranın görünümü. ViewModel bilmez.
@Composable
private fun RoomEditorContent(
    // Kullanıcının elementi
    element: Element,
    // Toplam puan
    points: Long,
    // Seçimler
    draft: Customization,
    // Ekran durumu
    state: RoomEditorUiState,
    // Geri
    onBack: () -> Unit,
    // Sekme seçildi
    onSectionSelected: (CustomizationSection) -> Unit,
    // Açık bir seçenek seçildi
    onOptionSelected: (CustomizationSlot, Enum<*>) -> Unit,
    // Kaydet
    onSave: () -> Unit
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Alttan çıkan kısa mesajların durumu
    val snackbarHostState = remember { SnackbarHostState() }
    // Mesaj göstermek için coroutine alanı
    val scope = rememberCoroutineScope()
    // Metinleri kod içinde okumak için
    val resources = LocalResources.current
    // Kaydetme hatası mesajı
    val errorMessage = state.error?.let { stringResource(R.string.room_editor_save_error) }
    // Hata gelince mesaj göster
    LaunchedEffect(state.error) {
        // Hata varsa göster
        errorMessage?.let { snackbarHostState.showSnackbar(it) }
    }
    // Açık bölümün yuvaları
    val slots = remember(state.section) { CustomizationSlot.entries.filter { it.section == state.section } }
    // Ekranın tamamı
    Box(modifier = Modifier.fillMaxSize()) {
        // Ögeler alt alta
        Column(modifier = Modifier.fillMaxSize()) {
            // Üst sıra: geri butonu ve başlık
            Row(
                // Yatay kenar boşluğu
                modifier = Modifier.padding(horizontal = spacing.screenHorizontal, vertical = spacing.small),
                // Dikeyde ortala
                verticalAlignment = Alignment.CenterVertically,
                // Ögeler arasına boşluk
                horizontalArrangement = Arrangement.spacedBy(spacing.small)
            ) {
                // Geri butonu (opak zeminli, sahne üstünde okunur)
                FilledTonalIconButton(onClick = onBack) {
                    // Geri oku
                    Icon(painter = painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.container_back))
                }
                // Başlık sahnenin üstünde durduğu için koruyucu zemin üzerinde
                SceneTextScrim {
                    // "Odamı düzenle"
                    Text(
                        // Metin
                        text = stringResource(R.string.room_editor_title),
                        // Başlık stili
                        style = MaterialTheme.typography.titleLarge,
                        // Zemin üzerindeki yazı rengi (koruyucu zemin üzerinde kontrast kontrol edildi)
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
            // Odanın canlı önizlemesi (taslaktaki seçimlerle)
            IsometricRoom(
                // Element
                element = element,
                // Taslak avatar
                avatar = draft.avatar,
                // Taslak masa
                desk = draft.desk,
                // Taslak oda
                room = draft.room,
                // Vitrin (mantar panodaki çıkartmalar)
                showcase = draft.showcase,
                // Tam genişlik, sabit yükseklik
                modifier = Modifier
                    // Tam genişlik
                    .fillMaxWidth()
                    // Önizleme yüksekliği
                    .height(PREVIEW_HEIGHT)
            )
            // Seçenek paneli: opak, üst köşeleri yuvarlak
            Surface(
                // Kalan alanı kapla
                modifier = Modifier
                    // Kalan yükseklik
                    .weight(1f)
                    // Tam genişlik
                    .fillMaxWidth(),
                // Panel zemini, temanın standart kart tonu
                color = MaterialTheme.colorScheme.surfaceContainer,
                // Sadece üst köşeler yuvarlak
                shape = MaterialTheme.shapes.large.copy(bottomStart = CornerSize(0), bottomEnd = CornerSize(0))
            ) {
                // Sekmeler, seçenekler ve kaydet butonu
                Column {
                    // Avatar, Masa, Oda sekmeleri
                    PrimaryTabRow(
                        // Açık sekme
                        selectedTabIndex = state.section.ordinal,
                        // Panelle aynı zemin
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        // Her bölüm için bir sekme
                        CustomizationSection.entries.forEach { section ->
                            // Sekme
                            Tab(
                                // Seçili mi
                                selected = section == state.section,
                                // Basınca bölümü değiştir
                                onClick = { onSectionSelected(section) },
                                // Sekme adı
                                text = { Text(text = stringResource(section.titleRes())) }
                            )
                        }
                    }
                    // Her bölümün kendi kaydırma konumu olsun: sekme değişince liste en üstten başlar
                    val listState = key(state.section) { rememberLazyListState() }
                    // Yuvaların listesi
                    LazyColumn(
                        // Bölümün kaydırma konumu
                        state = listState,
                        // Kalan alanı kapla
                        modifier = Modifier.weight(1f),
                        // Kenar boşlukları
                        contentPadding = PaddingValues(vertical = spacing.medium),
                        // Yuvalar arasına boşluk
                        verticalArrangement = Arrangement.spacedBy(spacing.medium)
                    ) {
                        // Üstte puan bilgisi ve bölümün kısa açıklaması
                        item(key = KEY_HEADER) {
                            // Bilgi satırları
                            SectionHeader(section = state.section, points = points)
                        }
                        // Her yuva
                        items(items = slots, key = { it.name }) { slot ->
                            // Yuvanın başlığı ve seçenekleri
                            SlotRow(
                                // Yuva
                                slot = slot,
                                // Seçili seçenek
                                selected = draft.selected(slot),
                                // Toplam puan
                                points = points,
                                // Açık seçenek seçildi
                                onSelect = { option -> onOptionSelected(slot, option) },
                                // Kilitli seçeneğe basıldı: kaç puanda açılacağını söyle
                                onLockedClick = { cost ->
                                    // Mesajı göster
                                    scope.launch {
                                        // Önceki mesajı kapat
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        // "1600 puanda açılacak"
                                        snackbarHostState.showSnackbar(
                                            // Puan sayısına göre doğru çoğul biçim
                                            resources.getQuantityString(R.plurals.room_editor_unlocks_at, cost.toInt(), cost.toInt())
                                        )
                                    }
                                }
                            )
                        }
                    }
                    // Kaydet butonu
                    Button(
                        // Kaydet
                        onClick = onSave,
                        // Değişiklik varsa ve kaydedilmiyorsa basılabilir
                        enabled = state.hasChanges && !state.isSaving,
                        // Tam genişlik, kenar boşluklu
                        modifier = Modifier
                            // Tam genişlik
                            .fillMaxWidth()
                            // Kenar boşluğu
                            .padding(horizontal = spacing.screenHorizontal, vertical = spacing.small)
                    ) {
                        // Kaydediliyorsa küçük bekleme göstergesi
                        if (state.isSaving) {
                            // Dönen gösterge
                            CircularProgressIndicator(
                                // Buton ikonu boyutunda
                                modifier = Modifier.size(PROGRESS_SIZE),
                                // İnce çizgi
                                strokeWidth = PROGRESS_STROKE,
                                // Buton yazısı renginde
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            // "Kaydet"
                            Text(text = stringResource(R.string.room_editor_save))
                        }
                    }
                }
            }
        }
        // Kısa mesajların çıktığı alan, kaydet butonunun üstünde
        SnackbarHost(
            // Mesaj durumu
            hostState = snackbarHostState,
            // Alta ortalanmış
            modifier = Modifier
                // Alta ortala
                .align(Alignment.BottomCenter)
                // Kaydet butonunu örtmesin
                .padding(bottom = SNACKBAR_BOTTOM_PADDING)
        )
    }
}

// Bölümün üstündeki bilgi: kullanıcının puanı ve bölüme göre kısa açıklama
@Composable
private fun SectionHeader(
    // Açık bölüm
    section: CustomizationSection,
    // Toplam puan
    points: Long
) {
    // Bilgi satırları alt alta
    Column(
        // Yatay kenar boşluğu
        modifier = Modifier.padding(horizontal = YakamozTheme.spacing.screenHorizontal),
        // Satırlar arasına küçük boşluk
        verticalArrangement = Arrangement.spacedBy(YakamozTheme.spacing.extraSmall)
    ) {
        // "Şu an 120 puanın var"
        Text(
            // Puan sayısına göre doğru çoğul biçim
            text = pluralStringResource(R.plurals.room_editor_points_now, points.toInt(), points.toInt()),
            // Başlık stili
            style = MaterialTheme.typography.titleSmall,
            // Ana yazı rengi
            color = MaterialTheme.colorScheme.onSurface
        )
        // Bölümün açıklaması (avatarda yok)
        val hint = when (section) {
            // Avatar
            CustomizationSection.AVATAR -> null
            // "Masan seninle her odaya gelir."
            CustomizationSection.DESK -> R.string.room_editor_desk_hint
            // "Oda eşyaları sadece kişisel odanda görünür."
            CustomizationSection.ROOM -> R.string.room_editor_room_hint
        }
        // Açıklama varsa göster
        if (hint != null) {
            // Açıklama
            Text(
                // Metin
                text = stringResource(hint),
                // Gövde stili
                style = MaterialTheme.typography.bodyMedium,
                // İkincil yazı rengi (kart zemini üzerinde kontrast kontrol edildi)
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// Bir yuva: başlık ve yana kayan seçenek kartları
@Composable
private fun SlotRow(
    // Yuva
    slot: CustomizationSlot,
    // Seçili seçenek
    selected: Enum<*>,
    // Toplam puan
    points: Long,
    // Açık seçenek seçildi
    onSelect: (Enum<*>) -> Unit,
    // Kilitli seçeneğe basıldı (eşiğiyle)
    onLockedClick: (Long) -> Unit
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Başlık ve kartlar alt alta
    Column(verticalArrangement = Arrangement.spacedBy(spacing.small)) {
        // Yuvanın başlığı
        Text(
            // Metin
            text = stringResource(slot.titleRes()),
            // Küçük başlık stili
            style = MaterialTheme.typography.labelLarge,
            // İkincil yazı rengi (kart zemini üzerinde kontrast kontrol edildi)
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            // Yatay kenar boşluğu
            modifier = Modifier.padding(horizontal = spacing.screenHorizontal)
        )
        // Seçenekler yan yana, kaydırılabilir
        LazyRow(
            // Kenar boşlukları
            contentPadding = PaddingValues(horizontal = spacing.screenHorizontal),
            // Kartlar arasına boşluk
            horizontalArrangement = Arrangement.spacedBy(spacing.small)
        ) {
            // Her seçenek
            items(items = slot.options, key = { it.name }) { option ->
                // Seçeneğin eşiği
                val cost = option.unlockCost
                // Seçenek kartı
                OptionCard(
                    // Seçeneğin adı
                    label = stringResource(option.optionLabelRes()),
                    // Eşik
                    cost = cost,
                    // Seçili mi
                    selected = option == selected,
                    // Kilitli mi
                    locked = cost > points,
                    // Basınca: açıksa seç, kilitliyse eşiği söyle
                    onClick = { if (cost > points) onLockedClick(cost) else onSelect(option) }
                )
            }
        }
    }
}

// Tek bir seçenek kartı: adı, seçiliyse çerçeveli; kilitliyse soluk, kilit ikonu ve eşik puanıyla
@Composable
private fun OptionCard(
    // Seçeneğin adı
    label: String,
    // Açılma eşiği
    cost: Long,
    // Seçili mi
    selected: Boolean,
    // Kilitli mi
    locked: Boolean,
    // Basılınca
    onClick: () -> Unit
) {
    // Ekran okuyucu için durum: "Seçili" veya "Kilitli"
    val stateText = when {
        // Seçili
        selected -> stringResource(R.string.room_editor_selected)
        // Kilitli
        locked -> stringResource(R.string.room_editor_locked)
        // Diğer
        else -> null
    }
    // Seçilebilen kart
    Surface(
        // Seçili mi
        selected = selected,
        // Basılınca
        onClick = onClick,
        // Kartın ayarları
        modifier = Modifier
            // En az genişlik (kısa adlar da dokunması kolay olsun)
            .widthIn(min = OPTION_MIN_WIDTH)
            // Ekran okuyucu durumu
            .semantics { stateText?.let { stateDescription = it } },
        // Standart kart köşesi
        shape = MaterialTheme.shapes.medium,
        // Seçiliyse ikincil kutu tonu, değilse yüksek kart tonu
        color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        // Seçiliyse ana renkte kalın çerçeve
        border = if (selected) BorderStroke(SELECTED_BORDER_WIDTH, MaterialTheme.colorScheme.primary) else null
    ) {
        // Ad ve (kilitliyse) eşik alt alta
        Column(
            // İç boşluk
            modifier = Modifier.padding(horizontal = YakamozTheme.spacing.medium, vertical = YakamozTheme.spacing.small),
            // Ortala
            horizontalAlignment = Alignment.CenterHorizontally,
            // Satırlar arasına çok küçük boşluk
            verticalArrangement = Arrangement.spacedBy(YakamozTheme.spacing.extraSmall)
        ) {
            // Seçeneğin adı (kilitliyse soluk)
            Text(
                // Metin
                text = label,
                // Etiket stili
                style = MaterialTheme.typography.labelLarge,
                // Seçiliyse ikincil kutu yazı rengi, değilse ana yazı rengi
                color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                // Kilitliyse soluk
                modifier = Modifier.alpha(if (locked) LOCKED_ALPHA else 1f)
            )
            // Kilitliyse kilit ikonu ve eşik
            if (locked) {
                // İkon ve puan yan yana
                Row(
                    // Dikeyde ortala
                    verticalAlignment = Alignment.CenterVertically,
                    // Arada çok küçük boşluk
                    horizontalArrangement = Arrangement.spacedBy(YakamozTheme.spacing.extraSmall)
                ) {
                    // Kilit ikonu
                    Icon(
                        // İkon dosyası
                        painter = painterResource(R.drawable.ic_lock),
                        // Durum zaten ekran okuyucuya söyleniyor
                        contentDescription = null,
                        // Küçük ikon
                        modifier = Modifier.size(LOCK_ICON_SIZE),
                        // İkincil yazı rengi
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    // "1600 puan" (okunabilir kalsın diye soluk değil; kart zemini üzerinde kontrast kontrol edildi)
                    Text(
                        // Puan sayısına göre doğru çoğul biçim
                        text = pluralStringResource(R.plurals.room_editor_cost, cost.toInt(), cost.toInt()),
                        // Küçük etiket stili
                        style = MaterialTheme.typography.labelSmall,
                        // İkincil yazı rengi
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// Önizlemedeki odanın yüksekliği
private val PREVIEW_HEIGHT = 260.dp

// Seçenek kartının en küçük genişliği
private val OPTION_MIN_WIDTH = 88.dp

// Seçili kartın çerçeve kalınlığı
private val SELECTED_BORDER_WIDTH = 2.dp

// Kilit ikonunun boyutu
private val LOCK_ICON_SIZE = 14.dp

// Kaydet butonundaki bekleme göstergesinin boyutu
private val PROGRESS_SIZE = 18.dp

// Bekleme göstergesinin çizgi kalınlığı
private val PROGRESS_STROKE = 2.dp

// Kısa mesajın kaydet butonunun üstünde kalması için alt boşluk
private val SNACKBAR_BOTTOM_PADDING = 72.dp

// Kilitli seçenek adının saydamlığı
private const val LOCKED_ALPHA = 0.45f

// Listedeki bilgi satırının anahtarı
private const val KEY_HEADER = "header"
