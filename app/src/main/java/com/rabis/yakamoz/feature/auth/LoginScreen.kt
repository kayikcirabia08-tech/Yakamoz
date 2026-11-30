package com.rabis.yakamoz.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.domain.model.AppTheme
import com.rabis.yakamoz.domain.model.AuthError

// Giriş ekranı. ViewModel'i Hilt'ten alır ve durumunu LoginContent'e iletir.
// Arka plan (zemin ve ışıklar) AuthNavHost'tan gelir, bu ekran şeffaftır.
@Composable
fun LoginScreen(
    // "Kayıt ol" bağlantısına basılınca kayıt ekranına geçmek için çağrılır
    onNavigateToRegister: () -> Unit,
    // Hilt'in oluşturduğu ViewModel
    viewModel: LoginViewModel = hiltViewModel()
) {
    // Ekran durumunu yaşam döngüsüne uygun şekilde dinle
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    // Google hesap seçme penceresini açan fonksiyon. Sonuç ViewModel'e iletilir.
    val launchGoogleSignIn = rememberGoogleSignInLauncher(onResult = viewModel::onGoogleCredentialResult)
    // Android'in otomatik doldurma yöneticisi (cihazda yoksa null)
    val autofillManager = LocalAutofillManager.current
    // Ekran kapanırken çalışacak temizlik işi
    DisposableEffect(autofillManager) {
        // Ekran ekrandan kalktığında
        onDispose {
            // Giriş isteği sürerken ekran kalktıysa giriş başarılı olmuş ve ana ekran açılmıştır.
            // Otomatik doldurma sistemine işlemin bittiğini bildir, böylece "şifre kaydedilsin mi?" sorulabilir.
            if (viewModel.uiState.value.isLoading) autofillManager?.commit()
        }
    }
    // Ekranı çiz
    LoginContent(
        // Güncel durum
        state = uiState,
        // E-posta değişince
        onEmailChange = viewModel::onEmailChange,
        // Şifre değişince
        onPasswordChange = viewModel::onPasswordChange,
        // Göster/Gizle
        onTogglePasswordVisibility = viewModel::onTogglePasswordVisibility,
        // Giriş yap
        onSignInClick = viewModel::onSignInClick,
        // Şifremi unuttum
        onForgotPasswordClick = viewModel::onForgotPasswordClick,
        // Kayıt ekranına geç
        onRegisterClick = onNavigateToRegister,
        // Google: başka işlem sürmüyorsa pencereyi aç
        onGoogleClick = { if (viewModel.onGoogleSignInStarted()) launchGoogleSignIn() }
    )
    // Durumda diyalog bilgisi varsa şifre sıfırlama diyaloğunu göster
    uiState.resetDialog?.let { dialogState ->
        // Şifre sıfırlama diyaloğu
        PasswordResetDialog(
            // Diyalog durumu
            state = dialogState,
            // E-posta değişince
            onEmailChange = viewModel::onResetEmailChange,
            // Gönder
            onSendClick = viewModel::onSendResetClick,
            // Kapat
            onDismiss = viewModel::onDismissResetDialog
        )
    }
}

// Giriş ekranının görünümü. ViewModel bilmez, bu sayede önizlemede de çizilebilir.
@Composable
private fun LoginContent(
    // Ekran durumu
    state: LoginUiState,
    // E-posta değişince çağrılır
    onEmailChange: (String) -> Unit,
    // Şifre değişince çağrılır
    onPasswordChange: (String) -> Unit,
    // Göster/Gizle düğmesine basılınca çağrılır
    onTogglePasswordVisibility: () -> Unit,
    // Giriş yap butonuna basılınca çağrılır
    onSignInClick: () -> Unit,
    // Şifremi unuttum bağlantısına basılınca çağrılır
    onForgotPasswordClick: () -> Unit,
    // Kayıt ol bağlantısına basılınca çağrılır
    onRegisterClick: () -> Unit,
    // "Google ile devam et" butonuna basılınca çağrılır
    onGoogleClick: () -> Unit,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Ortak düzen: üstte marka, ortada kart, altta kayıt bağlantısı
    AuthFormLayout(
        // Kart başlığı: "Giriş yap"
        titleRes = R.string.login_title,
        // Kart açıklaması: "Tekrar hoş geldin"
        subtitleRes = R.string.login_subtitle,
        // Görünüm ayarları
        modifier = modifier,
        // Kartın altındaki "Hesabın yok mu? Kayıt ol" bağlantısı
        footer = {
            // Kayıt ekranına geçiren bağlantı
            TextButton(onClick = onRegisterClick, enabled = !state.isBusy) {
                // Bağlantı metni
                Text(text = stringResource(R.string.login_no_account))
            }
        }
    ) {
        // E-posta alanı, klavyede "İleri" tuşu şifre alanına geçer
        EmailField(
            // Alandaki yazı
            value = state.email,
            // Yazı değişince
            onValueChange = onEmailChange,
            // Alanın hatası
            error = state.emailError,
            // Klavyede "İleri" tuşu
            imeAction = ImeAction.Next,
            // Giriş sürerken alan pasif
            enabled = !state.isBusy
        )
        // Şifre alanı, klavyede "Tamam" tuşu giriş yapar
        PasswordField(
            // Alandaki yazı
            value = state.password,
            // Yazı değişince
            onValueChange = onPasswordChange,
            // Alanın hatası
            error = state.passwordError,
            // Şifre görünür mü
            isPasswordVisible = state.isPasswordVisible,
            // Göster/Gizle
            onToggleVisibility = onTogglePasswordVisibility,
            // "Tamam" tuşu giriş yapar
            onImeAction = onSignInClick,
            // Giriş sürerken alan pasif
            enabled = !state.isBusy
        )
        // "Şifremi unuttum" bağlantısı, sağa yaslı
        TextButton(
            // Basılınca diyaloğu aç
            onClick = onForgotPasswordClick,
            // Sağa yasla
            modifier = Modifier.align(Alignment.End),
            // Giriş sürerken pasif
            enabled = !state.isBusy
        ) {
            // Bağlantı metni
            Text(text = stringResource(R.string.login_forgot_password))
        }
        // Firebase'den genel bir hata geldiyse göster
        state.authError?.let { error ->
            // Hata mesajı, hata renginde
            Text(
                // Hatanın kullanıcı dostu mesajı
                text = stringResource(error.toMessageRes()),
                // Hata rengi (kart zemini üzerinde kontrast kontrol edildi)
                color = MaterialTheme.colorScheme.error,
                // Gövde metni stili
                style = MaterialTheme.typography.bodyMedium
            )
        }
        // İstek sürüyorsa ilerleme çubuğu göster
        if (state.isBusy) {
            // Kart genişliğinde, süresi belirsiz ilerleme çubuğu
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        // "Giriş yap" butonu
        Button(
            // Basılınca giriş yap
            onClick = onSignInClick,
            // Kart genişliğini kapla
            modifier = Modifier.fillMaxWidth(),
            // Giriş sürerken pasif
            enabled = !state.isBusy
        ) {
            // Buton metni
            Text(text = stringResource(R.string.login_button))
        }
        // "veya" ayracı ve "Google ile devam et" butonu
        GoogleSignInSection(onClick = onGoogleClick, enabled = !state.isBusy)
    }
}

// "Şifremi unuttum" diyaloğu
@Composable
private fun PasswordResetDialog(
    // Diyalog durumu
    state: PasswordResetDialogState,
    // E-posta değişince çağrılır
    onEmailChange: (String) -> Unit,
    // Gönder butonuna basılınca çağrılır
    onSendClick: () -> Unit,
    // Diyalog kapatılınca çağrılır
    onDismiss: () -> Unit
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Material diyalog kutusu
    AlertDialog(
        // Diyaloğun dışına veya geri tuşuna basılınca kapat
        onDismissRequest = onDismiss,
        // Diyalog başlığı: "Şifre sıfırlama"
        title = { Text(text = stringResource(R.string.reset_title)) },
        // Diyaloğun içeriği
        text = {
            // İçerik ögelerini alt alta diz
            Column(verticalArrangement = Arrangement.spacedBy(spacing.small)) {
                // İstek tamamlandıysa sadece bilgi mesajını göster
                if (state.isSent) {
                    // "Bu adrese kayıtlı bir hesap varsa..." mesajı
                    Text(text = stringResource(R.string.reset_sent))
                } else {
                    // Açıklama: "Hesabının e-posta adresini gir..."
                    Text(text = stringResource(R.string.reset_message))
                    // E-posta alanı, klavyede "Tamam" tuşu gönderir
                    EmailField(
                        // Alandaki yazı
                        value = state.email,
                        // Yazı değişince
                        onValueChange = onEmailChange,
                        // Alanın hatası
                        error = state.emailError,
                        // Klavyede "Tamam" tuşu
                        imeAction = ImeAction.Done,
                        // Gönderilirken alan pasif
                        enabled = !state.isSending,
                        // "Tamam" tuşu gönderir
                        onImeAction = onSendClick
                    )
                    // Gönderim hatası varsa göster
                    state.authError?.let { error ->
                        // Hata mesajı, hata renginde
                        Text(text = stringResource(error.toMessageRes()), color = MaterialTheme.colorScheme.error)
                    }
                    // Gönderiliyorsa ilerleme çubuğu göster
                    if (state.isSending) {
                        // Diyalog genişliğinde ilerleme çubuğu
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        },
        // Sağdaki ana buton
        confirmButton = {
            // Gönderildiyse "Tamam", gönderilmediyse "Gönder"
            if (state.isSent) {
                // Diyaloğu kapatan buton
                TextButton(onClick = onDismiss) { Text(text = stringResource(R.string.reset_close)) }
            } else {
                // Sıfırlama e-postasını gönderen buton
                TextButton(onClick = onSendClick, enabled = !state.isSending) {
                    // Buton metni: "Gönder"
                    Text(text = stringResource(R.string.reset_send))
                }
            }
        },
        // Soldaki vazgeç butonu, sadece gönderim yapılmadıysa görünür
        dismissButton = if (state.isSent) {
            // Gönderildiyse ikinci butona gerek yok
            null
        } else {
            // "Vazgeç" butonu
            { TextButton(onClick = onDismiss) { Text(text = stringResource(R.string.reset_cancel)) } }
        }
    )
}

// Android Studio önizlemesi: arka planı ve hata mesajı ile giriş ekranı
@Preview(showBackground = true)
@Composable
private fun LoginContentPreview() {
    // Su temasıyla göster
    YakamozTheme(appTheme = AppTheme.WATER) {
        // Zemin ve ışıklar
        AuthBackground {
            // Örnek durumla ekranı çiz
            LoginContent(
                // E-posta yazılmış ve genel hata alınmış durum
                state = LoginUiState(email = "ornek@mail.com", authError = AuthError.INVALID_CREDENTIALS),
                // Önizlemede butonlar bir şey yapmaz
                onEmailChange = {},
                // Önizlemede boş
                onPasswordChange = {},
                // Önizlemede boş
                onTogglePasswordVisibility = {},
                // Önizlemede boş
                onSignInClick = {},
                // Önizlemede boş
                onForgotPasswordClick = {},
                // Önizlemede boş
                onRegisterClick = {},
                // Önizlemede boş
                onGoogleClick = {}
            )
        }
    }
}
