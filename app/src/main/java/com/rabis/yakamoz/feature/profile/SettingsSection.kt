package com.rabis.yakamoz.feature.profile

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.ui.SectionCard
import com.rabis.yakamoz.domain.model.AppTheme

// Ayarlar bölümü: e-posta doğrulama hatırlatması, tema, bildirimler, hesap ve çıkış
@Composable
fun SettingsSection(
    // Ekran durumu (e-posta, tema, bildirim tercihleri)
    state: ProfileUiState,
    // Tema seçildi
    onThemeSelected: (AppTheme) -> Unit,
    // Dürtme bildirimi anahtarı
    onNotifyNudgesChange: (Boolean) -> Unit,
    // İstek bildirimi anahtarı
    onNotifyRequestsChange: (Boolean) -> Unit,
    // Çıkış onaylandı
    onSignOutConfirmed: () -> Unit
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Çıkış onay penceresi açık mı (ekran döndürülse de korunur)
    var showSignOutDialog by rememberSaveable { mutableStateOf(false) }
    // Kartlar alt alta
    Column(verticalArrangement = Arrangement.spacedBy(spacing.medium)) {
        // E-posta doğrulanmadıysa en üstte bilgi kartı. Doğrulanınca kart küçülerek kaybolur.
        AnimatedVisibility(visible = state.email != null && !state.isEmailVerified) {
            // Doğrulama kartı
            VerifyEmailCard(email = state.email.orEmpty())
        }
        // Tema seçici kartı
        ThemeCard(selectedTheme = state.selectedTheme, onThemeSelected = onThemeSelected)
        // Bildirimler
        NotificationsCard(
            // Dürtme bildirimleri açık mı
            notifyNudges = state.notifyNudges,
            // İstek bildirimleri açık mı
            notifyRequests = state.notifyRequests,
            // Anahtarlar
            onNotifyNudgesChange = onNotifyNudgesChange,
            // Anahtarlar
            onNotifyRequestsChange = onNotifyRequestsChange
        )
        // Hesap: e-posta (sadece burada görünür) ve çıkış
        SectionCard(title = stringResource(R.string.settings_account_title), subtitle = stringResource(R.string.settings_email_hint)) {
            // E-posta okunduysa göster
            state.email?.let { email -> Text(text = email, style = MaterialTheme.typography.bodyLarge) }
            // Çıkış butonu: hata renginde, önce onay ister
            OutlinedButton(
                // Onay penceresini aç
                onClick = { showSignOutDialog = true },
                // Tam genişlik
                modifier = Modifier.fillMaxWidth(),
                // Yazı ve ikon hata renginde (kart zemini üzerinde kontrast kontrol edildi)
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                // Çıkış ikonu
                Icon(painter = painterResource(R.drawable.ic_logout), contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                // İkon ile yazı arasındaki standart boşluk
                Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                // "Çıkış yap"
                Text(text = stringResource(R.string.profile_sign_out))
            }
        }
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

// Bildirimler kartı: iznin durumu (gerekirse izin veya ayarlar butonu) ve iki anahtar
@Composable
private fun NotificationsCard(
    // Dürtme bildirimleri açık mı
    notifyNudges: Boolean,
    // İstek bildirimleri açık mı
    notifyRequests: Boolean,
    // Dürtme anahtarı
    onNotifyNudgesChange: (Boolean) -> Unit,
    // İstek anahtarı
    onNotifyRequestsChange: (Boolean) -> Unit
) {
    // Bağlam (izin ve ayarlar için)
    val context = LocalContext.current
    // Bildirim gösterilebilir mi (ekrana her dönüşte yeniden bakılır, kullanıcı ayarlardan değiştirmiş olabilir)
    var enabled by remember { mutableStateOf(context.notificationsAllowed()) }
    // Ekran öne gelince tekrar bak
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { enabled = context.notificationsAllowed() }
    // Bu ekranda izin bir kez istendi mi (ikinci kez sistem penceresi çıkmayabilir, o zaman ayarlar açılır)
    var asked by rememberSaveable { mutableStateOf(false) }
    // Android 13 ve üstünde izin isteme penceresi
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        // Sonucu yaz
        enabled = granted && context.notificationsAllowed()
    }
    // Bölüm kartı
    SectionCard(title = stringResource(R.string.settings_notifications_title)) {
        // İzin durumu
        Text(
            // Duruma göre metin
            text = stringResource(if (enabled) R.string.settings_notifications_granted else R.string.settings_notifications_denied),
            // Gövde stili
            style = MaterialTheme.typography.bodyMedium,
            // İzin yoksa hata rengi, varsa ikincil renk (kart zemini üzerinde kontrast kontrol edildi)
            color = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
        )
        // İzin yoksa buton
        if (!enabled) {
            // Önce izin penceresi (Android 13+ ve henüz sorulmadıysa), sonra uygulamanın bildirim ayarları
            val canAsk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !asked
            // Buton
            FilledTonalButton(onClick = {
                // Sorulabiliyorsa
                if (canAsk) {
                    // Soruldu olarak işaretle
                    asked = true
                    // Sistem penceresi
                    launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    // Uygulamanın bildirim ayarlarını aç
                    context.startActivity(
                        // Bildirim ayarları sayfası
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            // Bu uygulama
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            // Ayrı görev olarak
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }) {
                // "İzin ver" veya "Ayarları aç"
                Text(text = stringResource(if (canAsk) R.string.settings_notifications_allow else R.string.settings_notifications_open_settings))
            }
        }
        // Dürtme bildirimleri anahtarı
        SwitchRow(
            // "Dürtme bildirimleri"
            title = stringResource(R.string.settings_notify_nudges),
            // Açıklama
            description = stringResource(R.string.settings_notify_nudges_desc),
            // Durum
            checked = notifyNudges,
            // Değişince
            onCheckedChange = onNotifyNudgesChange
        )
        // İstek bildirimleri anahtarı
        SwitchRow(
            // "Arkadaşlık isteği bildirimleri"
            title = stringResource(R.string.settings_notify_requests),
            // Açıklama
            description = stringResource(R.string.settings_notify_requests_desc),
            // Durum
            checked = notifyRequests,
            // Değişince
            onCheckedChange = onNotifyRequestsChange
        )
    }
}

// Başlık, açıklama ve sağda anahtar
@Composable
private fun SwitchRow(
    // Başlık
    title: String,
    // Açıklama
    description: String,
    // Açık mı
    checked: Boolean,
    // Değişince
    onCheckedChange: (Boolean) -> Unit
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Satır
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.medium)) {
        // Yazılar
        Column(modifier = Modifier.weight(1f)) {
            // Başlık
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            // Açıklama (ikincil renk, kart zemini üzerinde kontrast kontrol edildi)
            Text(text = description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // Anahtar (yazılar zaten okunduğu için ekran okuyucu satırı birlikte okur)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

// Bildirim gösterilebilir mi (Android 13+ izni ve uygulamanın bildirim ayarı)
private fun Context.notificationsAllowed(): Boolean {
    // Android 13 ve üstünde çalışma anı izni
    val permitted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        // İzin verildi mi
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    // İzin ve ayar birlikte
    return permitted && NotificationManagerCompat.from(this).areNotificationsEnabled()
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
            Text(text = stringResource(R.string.profile_verify_email_body, email), style = MaterialTheme.typography.bodyMedium)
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
        // "Çıkış yap"
        confirmButton = { TextButton(onClick = onConfirm) { Text(text = stringResource(R.string.sign_out_dialog_confirm)) } },
        // "Vazgeç"
        dismissButton = { TextButton(onClick = onDismiss) { Text(text = stringResource(R.string.sign_out_dialog_cancel)) } }
    )
}
