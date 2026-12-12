package com.rabis.yakamoz.feature.container

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.ui.SceneTextScrim
import com.rabis.yakamoz.core.ui.SectionCard
import com.rabis.yakamoz.domain.model.BoardContent
import com.rabis.yakamoz.domain.model.BoardState
import com.rabis.yakamoz.domain.model.Rsvp

// Ortak pano ekranı: üstte geri butonu, başlık ve oda adı, altında üç bölümlü seçici (Yapılacaklar, Etkinlikler,
// Hatırlatmalar) ve seçili bölümün kartları. Pano kişisel görevlerden tamamen ayrıdır.
@Composable
fun RoomBoardScreen(
    // Geri dönüş
    onBack: () -> Unit,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier,
    // Ekranın ViewModel'i
    viewModel: RoomBoardViewModel = hiltViewModel()
) {
    // Ekran durumu
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Tema boşlukları
    val spacing = YakamozTheme.spacing
    // Alt mesajlar
    val snackbarHostState = remember { SnackbarHostState() }
    // Bağlam (izin kontrolü ve kısa mesaj için)
    val context = LocalContext.current
    // Bildirim izni bu ekranda bir kez istensin
    var permissionAsked by rememberSaveable { mutableStateOf(false) }
    // Android 13 ve üstünde bildirim izni isteyici (izin verilmese de pano çalışır, sadece alarm bildirimi görünmez)
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    // Etkinlik eklerken veya cevap verirken: izin yoksa bir kez iste
    val askNotificationPermission = {
        // Android 13 ve üstü, daha önce sorulmamış ve izin yok
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permissionAsked &&
            // İzin durumu
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            // Bir daha sorma
            permissionAsked = true
            // İste
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    // Mesaj metinleri (olay geldiğinde kullanılır)
    val rewardedText = stringResource(R.string.board_todo_rewarded)
    // Oda kapandı metni
    val closedText = stringResource(R.string.board_room_closed)
    // Hata metinleri
    val limitText = stringResource(R.string.board_error_limit)
    // İnternet yok
    val networkText = stringResource(R.string.board_error_network)
    // Diğer
    val failedText = stringResource(R.string.board_error_failed)
    // Tek seferlik olayları dinle
    LaunchedEffect(viewModel) {
        // Her olay
        viewModel.events.collect { event ->
            // Türe göre
            when (event) {
                // Puan kazanıldı
                BoardScreenEvent.Rewarded -> snackbarHostState.showSnackbar(rewardedText)
                // Oda kapandı: kısa mesaj ve geri
                BoardScreenEvent.Closed -> {
                    // Mesaj (ekran kapanacağı için Toast)
                    Toast.makeText(context, closedText, Toast.LENGTH_LONG).show()
                    // Geri dön
                    onBack()
                }
                // İşlem sonucu
                is BoardScreenEvent.Result -> when (event.result.messageRes()) {
                    // Başarılı: mesaj yok
                    null -> Unit
                    // Sınır
                    R.string.board_error_limit -> snackbarHostState.showSnackbar(limitText)
                    // İnternet
                    R.string.board_error_network -> snackbarHostState.showSnackbar(networkText)
                    // Diğer
                    else -> snackbarHostState.showSnackbar(failedText)
                }
            }
        }
    }
    // Ekran ve alt mesaj üst üste
    Box(modifier = modifier.fillMaxSize()) {
        // Kaydırılabilir liste
        LazyColumn(
            // Tüm alan
            modifier = Modifier.fillMaxSize(),
            // Kenar boşlukları
            contentPadding = PaddingValues(start = spacing.screenHorizontal, end = spacing.screenHorizontal, top = spacing.small, bottom = spacing.extraLarge),
            // Kartlar arası boşluk
            verticalArrangement = Arrangement.spacedBy(spacing.medium)
        ) {
            // Başlık
            item(key = KEY_HEADER) {
                // Başlık bölümü
                BoardHeader(
                    // Oda adı
                    roomName = state.room?.name.orEmpty(),
                    // Seçili bölüm
                    tab = state.tab,
                    // Geri
                    onBack = onBack,
                    // Bölüm seçimi
                    onTabSelected = viewModel::onTabSelected,
                    // Ekle: seçili bölümün paneli
                    onAdd = {
                        // Bölüme göre panel
                        viewModel.onEditorOpen(
                            // Bölüm
                            when (state.tab) {
                                // Görev
                                BoardTab.TODOS -> BoardEditor.Todo(null)
                                // Etkinlik
                                BoardTab.EVENTS -> BoardEditor.Event(null)
                                // Hatırlatma
                                BoardTab.REMINDERS -> BoardEditor.Reminder(null)
                            }
                        )
                    }
                )
            }
            // Pano durumu
            when (val board = state.board) {
                // Yükleniyor
                BoardState.Loading -> item(key = KEY_LOADING) {
                    // Ortada dönen gösterge
                    Box(modifier = Modifier.fillMaxWidth().padding(spacing.large), contentAlignment = Alignment.Center) {
                        // Gösterge
                        CircularProgressIndicator()
                    }
                }
                // Okunamadı
                BoardState.Failed -> item(key = KEY_ERROR) {
                    // Hata kartı
                    SectionCard(title = stringResource(R.string.board_title)) {
                        // Mesaj
                        Text(text = stringResource(R.string.board_load_error), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                // Hazır: seçili bölüm
                is BoardState.Ready -> item(key = state.tab.name) {
                    // Bölümün kartları
                    BoardTabContent(
                        // Durum
                        state = state,
                        // İçerik
                        content = board.content,
                        // ViewModel
                        viewModel = viewModel,
                        // Cevap verirken izin iste
                        onRsvp = { event, rsvp ->
                            // Katılıyorsa izin iste (hatırlatma bildirimleri için)
                            if (rsvp == Rsvp.YES) askNotificationPermission()
                            // Cevabı yaz
                            viewModel.onRsvp(event, rsvp)
                        }
                    )
                }
            }
        }
        // Alt mesaj
        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }
    // Açık panel
    when (val editor = state.editor) {
        // Panel yok
        null -> Unit
        // Görev paneli
        is BoardEditor.Todo -> TodoEditorSheet(
            // Düzenlenen görev
            todo = editor.todo,
            // Kaydet
            onSave = { title -> viewModel.onTodoSave(editor.todo, title) },
            // Kapat
            onDismiss = viewModel::onEditorDismiss
        )
        // Etkinlik paneli
        is BoardEditor.Event -> EventEditorSheet(
            // Düzenlenen etkinlik
            event = editor.event,
            // Kaydet
            onSave = { draft ->
                // Bildirim izni (hatırlatma bildirimleri için)
                askNotificationPermission()
                // Kaydet
                viewModel.onEventSave(editor.event, draft)
            },
            // Kapat
            onDismiss = viewModel::onEditorDismiss
        )
        // Hatırlatma paneli
        is BoardEditor.Reminder -> ReminderEditorSheet(
            // Düzenlenen hatırlatma
            reminder = editor.reminder,
            // Kaydet
            onSave = { text, date ->
                // Tarihliyse bildirim izni
                if (date != null) askNotificationPermission()
                // Kaydet
                viewModel.onReminderSave(editor.reminder, text, date)
            },
            // Kapat
            onDismiss = viewModel::onEditorDismiss
        )
    }
    // Silme onayı
    state.deletion?.let {
        // Onay penceresi
        AlertDialog(
            // Dışına dokununca kapan
            onDismissRequest = viewModel::onDeleteDismiss,
            // Başlık
            title = { Text(stringResource(R.string.board_delete_title)) },
            // Açıklama
            text = { Text(stringResource(R.string.board_delete_message)) },
            // Sil
            confirmButton = { TextButton(onClick = viewModel::onDeleteConfirm) { Text(stringResource(R.string.board_delete_confirm)) } },
            // Vazgeç
            dismissButton = { TextButton(onClick = viewModel::onDeleteDismiss) { Text(stringResource(R.string.board_cancel)) } }
        )
    }
}

// Başlık: geri ve ekle butonları, koruyucu zeminde başlık ve oda adı, bölüm seçici
@Composable
private fun BoardHeader(
    // Oda adı
    roomName: String,
    // Seçili bölüm
    tab: BoardTab,
    // Geri
    onBack: () -> Unit,
    // Bölüm seçimi
    onTabSelected: (BoardTab) -> Unit,
    // Ekle
    onAdd: () -> Unit
) {
    // Tema boşlukları
    val spacing = YakamozTheme.spacing
    // Dikey dizilim
    Column(verticalArrangement = Arrangement.spacedBy(spacing.medium)) {
        // Butonlar
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // Geri
            FilledTonalIconButton(onClick = onBack) {
                // Geri ikonu
                Icon(painter = painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.container_back))
            }
            // Arada boşluk
            Spacer(modifier = Modifier.weight(1f))
            // Ekle
            FilledTonalIconButton(onClick = onAdd) {
                // Ekle ikonu
                Icon(painter = painterResource(R.drawable.ic_add), contentDescription = stringResource(R.string.board_add))
            }
        }
        // Başlık ve oda adı (sahne üstünde olduğu için koruyucu zeminde)
        SceneTextScrim {
            // Alt alta
            Column(verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
                // "Ortak pano"
                Text(text = stringResource(R.string.board_title), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                // Oda adı
                if (roomName.isNotEmpty()) Text(text = roomName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        // Bölüm seçici (opak)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            // Her bölüm
            BoardTab.entries.forEachIndexed { index, item ->
                // Parça
                SegmentedButton(
                    // Seçili mi
                    selected = item == tab,
                    // Seçim
                    onClick = { onTabSelected(item) },
                    // Sıraya göre köşe
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = BoardTab.entries.size),
                    // Opak renkler (Profil'deki seçiciyle aynı, kontrol edilmiş çiftler)
                    colors = SegmentedButtonDefaults.colors(
                        // Seçili zemin
                        activeContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        // Seçili yazı
                        activeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        // Seçili olmayan zemin
                        inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        // Seçili olmayan yazı
                        inactiveContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    // Onay işareti yok (yazılar sığsın)
                    icon = {}
                ) {
                    // Bölümün adı
                    Text(text = stringResource(item.labelRes()), maxLines = 1)
                }
            }
        }
    }
}

// Seçili bölümün kartları
@Composable
private fun BoardTabContent(
    // Ekran durumu
    state: RoomBoardUiState,
    // Pano içeriği
    content: BoardContent,
    // ViewModel
    viewModel: RoomBoardViewModel,
    // Katılım cevabı
    onRsvp: (com.rabis.yakamoz.domain.model.BoardEvent, Rsvp) -> Unit
) {
    // Oturumdaki kullanıcı
    val myUid = state.myUid.orEmpty()
    // Bölüme göre
    when (state.tab) {
        // Yapılacaklar
        BoardTab.TODOS -> TodoSection(
            // Açık görevler
            open = content.openTodos,
            // Yapılanlar
            done = content.doneTodos,
            // Ben
            myUid = myUid,
            // Kurucu
            ownerId = state.ownerId,
            // Üyeler
            members = state.members,
            // Tamamla
            onComplete = viewModel::onTodoComplete,
            // Geri al
            onUndo = viewModel::onTodoUndo,
            // Düzenle
            onEdit = { todo -> viewModel.onEditorOpen(BoardEditor.Todo(todo)) },
            // Sil
            onDelete = { todo -> viewModel.onDeleteRequest(BoardDeletion.Todo(todo)) }
        )
        // Etkinlikler
        BoardTab.EVENTS -> EventSection(
            // Etkinlikler
            events = content.events,
            // Ben
            myUid = myUid,
            // Kurucu
            ownerId = state.ownerId,
            // Üyeler
            members = state.members,
            // Cevap
            onRsvp = onRsvp,
            // Düzenle
            onEdit = { event -> viewModel.onEditorOpen(BoardEditor.Event(event)) },
            // Sil
            onDelete = { event -> viewModel.onDeleteRequest(BoardDeletion.Event(event)) }
        )
        // Hatırlatmalar
        BoardTab.REMINDERS -> ReminderSection(
            // Hatırlatmalar
            reminders = content.reminders,
            // Ben
            myUid = myUid,
            // Kurucu
            ownerId = state.ownerId,
            // Üyeler
            members = state.members,
            // Düzenle
            onEdit = { reminder -> viewModel.onEditorOpen(BoardEditor.Reminder(reminder)) },
            // Sil
            onDelete = { reminder -> viewModel.onDeleteRequest(BoardDeletion.Reminder(reminder)) }
        )
    }
}

// Bölümün ekrandaki adı
private fun BoardTab.labelRes(): Int = when (this) {
    // Yapılacaklar
    BoardTab.TODOS -> R.string.board_tab_todos
    // Etkinlikler
    BoardTab.EVENTS -> R.string.board_tab_events
    // Hatırlatmalar
    BoardTab.REMINDERS -> R.string.board_tab_reminders
}

// Liste anahtarları
private const val KEY_HEADER = "header"
// Yükleniyor
private const val KEY_LOADING = "loading"
// Hata
private const val KEY_ERROR = "error"
