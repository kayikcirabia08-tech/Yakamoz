package com.rabis.yakamoz.feature.container

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.ui.SceneTextScrim
import com.rabis.yakamoz.core.ui.SectionCard
import java.time.LocalDate
import java.time.format.DateTimeFormatter

// Arşiv ekranı: 7 günden eski tamamlanan görevler, ay ay gruplanmış.
// Görevler sayfa sayfa yüklenir: listenin sonuna yaklaşınca sıradaki sayfa okunur.
@Composable
fun ArchiveScreen(
    // Geri butonuna basınca çağrılır
    onBack: () -> Unit,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier,
    // Ekranın ViewModel'i (Hilt verir)
    viewModel: ArchiveViewModel = hiltViewModel()
) {
    // Ekran durumunu dinle
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Listenin kaydırma durumu
    val listState = rememberLazyListState()
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Bugünün tarihi
    val today = remember { LocalDate.now() }
    // Ay başlığı biçimi ("Kasım 2026")
    val monthPattern = stringResource(R.string.archive_month_pattern)
    // Telefonun dili
    val locale = LocalConfiguration.current.locales[0]
    // Kalıp veya dil değişmedikçe aynı biçimleyiciyi kullan
    val monthFormatter = remember(monthPattern, locale) { DateTimeFormatter.ofPattern(monthPattern, locale) }
    // Görünen son satır, listenin sonuna LOAD_MORE_THRESHOLD satırdan yakın mı (sadece kaydırınca yeniden hesaplanır)
    val nearEnd by remember(listState) {
        // Kaydırma durumundan türetilen değer
        derivedStateOf {
            // Liste yerleşim bilgisi
            val layout = listState.layoutInfo
            // Son görünen satırın sırası, sondan eşik kadar içeride mi
            (layout.visibleItemsInfo.lastOrNull()?.index ?: 0) >= layout.totalItemsCount - LOAD_MORE_THRESHOLD
        }
    }
    // Sona yakınsa ve yükleme yoksa sıradaki sayfayı iste. Bir sayfa bittiğinde hâlâ sona yakınsa
    // (ör. sayfa ekranı doldurmadıysa) bir sonraki sayfa da kendiliğinden istenir. Hata sonrası otomatik denenmez.
    LaunchedEffect(nearEnd, state.isLoading, state.endReached, state.loadFailed) {
        // Şartlar uygunsa
        if (nearEnd && !state.isLoading && !state.endReached && !state.loadFailed) viewModel.loadNextPage()
    }
    // Kaydırılabilir liste
    LazyColumn(
        // Tüm alanı kapla
        modifier = modifier.fillMaxSize(),
        // Kaydırma durumu
        state = listState,
        // Kenar boşlukları (tüm ekranlarla aynı yatay boşluk)
        contentPadding = PaddingValues(
            // Sol
            start = spacing.screenHorizontal,
            // Sağ
            end = spacing.screenHorizontal,
            // Üst
            top = spacing.small,
            // Alt
            bottom = spacing.medium
        ),
        // Kartlar arasına standart boşluk
        verticalArrangement = Arrangement.spacedBy(spacing.medium)
    ) {
        // Başlık: geri butonu ve koruyucu zemin üzerinde "Arşiv"
        item(key = KEY_HEADER) {
            // Geri butonu ve başlık alt alta
            Column(verticalArrangement = Arrangement.spacedBy(spacing.medium)) {
                // Geri butonu (opak zeminli, sahne üstünde okunur)
                FilledTonalIconButton(onClick = onBack) {
                    // Geri oku
                    Icon(painter = painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.container_back))
                }
                // Başlık sahnenin üstünde durduğu için koruyucu zemin üzerinde
                SceneTextScrim {
                    // Başlık ve açıklama alt alta
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
                        // "Arşiv"
                        Text(
                            // Metin
                            text = stringResource(R.string.archive_title),
                            // Büyük başlık stili
                            style = MaterialTheme.typography.headlineMedium,
                            // Zemin üzerindeki yazı rengi (koruyucu zemin üzerinde kontrast kontrol edildi)
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        // "7 günden eski tamamlanan görevler"
                        Text(
                            // Metin
                            text = stringResource(R.string.archive_subtitle),
                            // Gövde yazı stili
                            style = MaterialTheme.typography.bodyMedium,
                            // İkincil yazı rengi (koruyucu zemin üzerinde kontrast kontrol edildi)
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        // Her ay bir kart
        items(items = state.months, key = { month -> month.month.toString() }) { month ->
            // Ayın kartı, başlığı "Kasım 2026"
            SectionCard(title = monthFormatter.format(month.month), modifier = Modifier.animateItem()) {
                // Ayın görevleri
                month.items.forEach { item ->
                    // Kimliğe bağla
                    key(item.id) {
                        // Görev satırı: tamamlanma tarihiyle, düzenleme yok
                        TaskRow(
                            // Görev
                            item = item,
                            // Bugün (tamamlanmış görevde son tarih gösterilmez, satır yine de ister)
                            referenceDate = today,
                            // İşaret kaldırılınca görev yapılacaklara döner
                            onToggle = { done, _ -> if (!done) viewModel.onMarkNotDone(item) },
                            // Arşivde düzenleme yok, dokununca menü açılır
                            onEdit = null,
                            // Sil (onay penceresi açılır)
                            onDelete = { viewModel.onDeleteRequest(item) },
                            // "Tamamlandı: 3 Kasım"
                            showDoneDate = true
                        )
                    }
                }
            }
        }
        // Arşiv boşsa bilgi kartı
        if (state.isEmpty) {
            // Boş arşiv
            item(key = KEY_EMPTY) {
                // Kart
                SectionCard(title = stringResource(R.string.archive_title)) {
                    // Açıklama
                    Text(
                        // "Arşivin henüz boş..."
                        text = stringResource(R.string.archive_empty),
                        // Gövde yazı stili
                        style = MaterialTheme.typography.bodyMedium,
                        // İkincil yazı rengi (kart zemini üzerinde kontrast kontrol edildi)
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        // Yükleniyorsa dönen gösterge
        if (state.isLoading) {
            // Gösterge
            item(key = KEY_LOADING) {
                // Ortala
                Box(modifier = Modifier.fillMaxWidth().padding(spacing.medium), contentAlignment = Alignment.Center) {
                    // Dönen gösterge
                    CircularProgressIndicator()
                }
            }
        }
        // Yükleme başarısızsa hata ve "Tekrar dene"
        if (state.loadFailed) {
            // Hata kartı
            item(key = KEY_ERROR) {
                // Kart
                SectionCard(title = stringResource(R.string.archive_title)) {
                    // Hata metni
                    Text(
                        // "Arşiv yüklenemedi..."
                        text = stringResource(R.string.archive_load_error),
                        // Gövde yazı stili
                        style = MaterialTheme.typography.bodyMedium,
                        // İkincil yazı rengi
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    // "Tekrar dene"
                    TextButton(onClick = viewModel::loadNextPage) {
                        // Yazı
                        Text(stringResource(R.string.container_retry))
                    }
                }
            }
        }
    }
    // Silme onayı bekleyen görev varsa pencereyi göster
    state.pendingDelete?.let { item ->
        // Silme onay penceresi
        DeleteItemDialog(item = item, onConfirm = viewModel::onDeleteConfirmed, onDismiss = viewModel::onDeleteDismiss)
    }
}

// Başlık satırının anahtarı
private const val KEY_HEADER = "header"

// Boş arşiv kartının anahtarı
private const val KEY_EMPTY = "empty"

// Yükleniyor göstergesinin anahtarı
private const val KEY_LOADING = "loading"

// Hata kartının anahtarı
private const val KEY_ERROR = "error"

// Listenin sonuna kaç satır kala sıradaki sayfanın isteneceği
private const val LOAD_MORE_THRESHOLD = 2
