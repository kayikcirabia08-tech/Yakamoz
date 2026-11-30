package com.rabis.yakamoz.feature.auth

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
import com.rabis.yakamoz.domain.model.PasswordValidationResult

// Kayıt ekranı. ViewModel'i Hilt'ten alır ve durumunu RegisterContent'e iletir.
// Arka plan (zemin ve ışıklar) AuthNavHost'tan gelir, bu ekran şeffaftır.
@Composable
fun RegisterScreen(
    // "Zaten hesabın var mı? Giriş yap" bağlantısına basılınca giriş ekranına dönmek için çağrılır
    onNavigateToLogin: () -> Unit,
    // Hilt'in oluşturduğu ViewModel
    viewModel: RegisterViewModel = hiltViewModel()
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
            // Kayıt isteği sürerken ekran kalktıysa kayıt başarılı olmuş ve ana ekran açılmıştır.
            // Otomatik doldurma sistemine bildir, böylece yeni hesap şifre yöneticisine kaydedilebilir.
            if (viewModel.uiState.value.isLoading) autofillManager?.commit()
        }
    }
    // Ekranı çiz
    RegisterContent(
        // Güncel durum
        state = uiState,
        // E-posta değişince
        onEmailChange = viewModel::onEmailChange,
        // Şifre değişince
        onPasswordChange = viewModel::onPasswordChange,
        // Göster/Gizle
        onTogglePasswordVisibility = viewModel::onTogglePasswordVisibility,
        // Kayıt ol
        onRegisterClick = viewModel::onRegisterClick,
        // Giriş ekranına dön
        onLoginClick = onNavigateToLogin,
        // Google: başka işlem sürmüyorsa pencereyi aç
        onGoogleClick = { if (viewModel.onGoogleSignInStarted()) launchGoogleSignIn() }
    )
}

// Kayıt ekranının görünümü. ViewModel bilmez, bu sayede önizlemede de çizilebilir.
@Composable
private fun RegisterContent(
    // Ekran durumu
    state: RegisterUiState,
    // E-posta değişince çağrılır
    onEmailChange: (String) -> Unit,
    // Şifre değişince çağrılır
    onPasswordChange: (String) -> Unit,
    // Göster/Gizle düğmesine basılınca çağrılır
    onTogglePasswordVisibility: () -> Unit,
    // Kayıt ol butonuna basılınca çağrılır
    onRegisterClick: () -> Unit,
    // Giriş yap bağlantısına basılınca çağrılır
    onLoginClick: () -> Unit,
    // "Google ile devam et" butonuna basılınca çağrılır
    onGoogleClick: () -> Unit,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Ortak düzen: üstte marka, ortada kart, altta giriş bağlantısı
    AuthFormLayout(
        // Kart başlığı: "Hesap oluştur"
        titleRes = R.string.register_title,
        // Kart açıklaması: profilin sonra oluşturulacağını anlatır
        subtitleRes = R.string.register_subtitle,
        // Görünüm ayarları
        modifier = modifier,
        // Kartın altındaki "Zaten hesabın var mı? Giriş yap" bağlantısı
        footer = {
            // Giriş ekranına döndüren bağlantı
            TextButton(onClick = onLoginClick, enabled = !state.isBusy) {
                // Bağlantı metni
                Text(text = stringResource(R.string.register_have_account))
            }
        }
    ) {
        // E-posta alanı, yeni hesap olarak işaretli
        EmailField(
            // Alandaki yazı
            value = state.email,
            // Yazı değişince
            onValueChange = onEmailChange,
            // Alanın hatası
            error = state.emailError,
            // Klavyede "İleri" tuşu
            imeAction = ImeAction.Next,
            // Kayıt sürerken alan pasif
            enabled = !state.isBusy,
            // Şifre yöneticisine bunun yeni bir hesap olduğunu söyle
            isNewAccount = true
        )
        // Şifre alanı, yeni şifre olarak işaretli ve altında "En az 8 karakter" yazar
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
            // "Tamam" tuşu kayıt olur
            onImeAction = onRegisterClick,
            // Kayıt sürerken alan pasif
            enabled = !state.isBusy,
            // Hata yokken gösterilecek yardımcı metin
            helperRes = R.string.register_password_helper,
            // Şifre yöneticisi güçlü bir şifre önerebilsin
            isNewPassword = true
        )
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
        // "Kayıt ol" butonu
        Button(
            // Basılınca kayıt ol
            onClick = onRegisterClick,
            // Kart genişliğini kapla
            modifier = Modifier.fillMaxWidth(),
            // Kayıt sürerken pasif
            enabled = !state.isBusy
        ) {
            // Buton metni
            Text(text = stringResource(R.string.register_button))
        }
        // "veya" ayracı ve "Google ile devam et" butonu
        GoogleSignInSection(onClick = onGoogleClick, enabled = !state.isBusy)
    }
}

// Android Studio önizlemesi: kısa şifre hatası görünen kayıt ekranı
@Preview(showBackground = true)
@Composable
private fun RegisterContentPreview() {
    // Hava Gökyüzü temasıyla göster
    YakamozTheme(appTheme = AppTheme.AIR_SKY) {
        // Zemin ve ışıklar
        AuthBackground {
            // Örnek durumla ekranı çiz
            RegisterContent(
                // Şifre kısa girilmiş durum
                state = RegisterUiState(email = "ornek@mail.com", passwordError = PasswordValidationResult.TOO_SHORT),
                // Önizlemede butonlar bir şey yapmaz
                onEmailChange = {},
                // Önizlemede boş
                onPasswordChange = {},
                // Önizlemede boş
                onTogglePasswordVisibility = {},
                // Önizlemede boş
                onRegisterClick = {},
                // Önizlemede boş
                onLoginClick = {},
                // Önizlemede boş
                onGoogleClick = {}
            )
        }
    }
}
