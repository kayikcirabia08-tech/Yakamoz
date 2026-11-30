package com.rabis.yakamoz.feature.auth

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme
import kotlinx.coroutines.launch

// Google hesabı seçme penceresinin sonucu
sealed interface GoogleCredentialResult {

    // Kullanıcı bir hesap seçti, Firebase'e verilecek kimlik jetonu geldi
    data class Success(
        // Google'ın verdiği kimlik jetonu
        val idToken: String
    ) : GoogleCredentialResult

    // Kullanıcı pencereyi kapattı (mesaj gösterilmez)
    data object Cancelled : GoogleCredentialResult

    // Telefonda hiç Google hesabı yok
    data object NoAccount : GoogleCredentialResult

    // Beklenmeyen başka bir hata
    data object Failed : GoogleCredentialResult
}

// Google hesabı seçme penceresini açan bir fonksiyon döndürür.
// Credential Manager penceresi açık bir ekrana (Activity) bağlı olduğu için bu kod ekran katmanında durur.
// ViewModel'e Activity verilmez (bellek sızıntısı olur), ViewModel'e sadece sonuç iletilir.
@Composable
fun rememberGoogleSignInLauncher(
    // Pencere kapanınca sonucu alacak fonksiyon
    onResult: (GoogleCredentialResult) -> Unit
): () -> Unit {
    // Pencereyi açabilmek için ekranın bağlamı (Activity)
    val context = LocalContext.current
    // Ekran açık kaldığı sürece yaşayan coroutine alanı
    val scope = rememberCoroutineScope()
    // Her zaman en güncel sonuç fonksiyonunu kullan
    val currentOnResult by rememberUpdatedState(onResult)
    // Butona basılınca çağrılacak fonksiyonu döndür
    return {
        // Pencereyi arka planda aç ve sonucu bekle
        scope.launch {
            // Sonucun iletilip iletilmediği
            var delivered = false
            // Pencere işini yürüt
            try {
                // Hesap seçme penceresini aç ve sonucu al
                val result = requestGoogleIdToken(context)
                // Sonuç iletildi olarak işaretle
                delivered = true
                // Sonucu ViewModel'e ilet
                currentOnResult(result)
            } finally {
                // Ekran bu arada kapandıysa (ör. telefon döndürüldü) iş iptal olur.
                // ViewModel "yükleniyor" durumunda takılı kalmasın diye iptal olarak bildir.
                if (!delivered) currentOnResult(GoogleCredentialResult.Cancelled)
            }
        }
    }
}

// Credential Manager ile Google hesabı seçtirir ve kimlik jetonunu döndürür
private suspend fun requestGoogleIdToken(context: Context): GoogleCredentialResult {
    // "Google ile giriş yap" isteği. Web istemci kimliği google-services.json'dan otomatik üretilir.
    val googleOption = GetSignInWithGoogleOption.Builder(
        // Firebase'in jetonu doğrulayabilmesi için web istemci kimliği
        serverClientId = context.getString(R.string.default_web_client_id)
    ).build()
    // Credential Manager'a gönderilecek istek
    val request = GetCredentialRequest.Builder()
        // İsteğe Google seçeneğini ekle
        .addCredentialOption(googleOption)
        // İsteği oluştur
        .build()
    // Hata durumlarını yakalayarak pencereyi aç
    return try {
        // Hesap seçme penceresini aç ve kullanıcının seçimini bekle
        val response = CredentialManager.create(context).getCredential(context, request)
        // Gelen kimlik bilgisi
        val credential = response.credential
        // Gelen bilgi bir Google kimlik jetonu mu
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            // Jetonu ayrıştır ve başarı olarak döndür
            GoogleCredentialResult.Success(GoogleIdTokenCredential.createFrom(credential.data).idToken)
        } else {
            // Beklenmeyen türde bir bilgi geldi
            GoogleCredentialResult.Failed
        }
    } catch (_: GetCredentialCancellationException) {
        // Kullanıcı pencereyi kapattı
        GoogleCredentialResult.Cancelled
    } catch (_: NoCredentialException) {
        // Telefonda Google hesabı yok
        GoogleCredentialResult.NoAccount
    } catch (_: GoogleIdTokenParsingException) {
        // Jeton ayrıştırılamadı
        GoogleCredentialResult.Failed
    } catch (_: GetCredentialException) {
        // Credential Manager'dan gelen diğer hatalar
        GoogleCredentialResult.Failed
    }
}

// Formun altındaki "veya" ayracı ve "Google ile devam et" butonu.
// GEÇİCİ: Google'ın marka kurallarına göre resmi "G" logosu eklenecek (açık konular listesinde).
@Composable
fun GoogleSignInSection(
    // Butona basılınca çağrılır
    onClick: () -> Unit,
    // Başka bir işlem sürerken buton pasif olur
    enabled: Boolean,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // "veya" ayracı: iki yanında çizgi olan yazı
    Row(
        // Ayraç kart genişliğini kaplasın
        modifier = modifier.fillMaxWidth(),
        // Ögeleri dikeyde ortala
        verticalAlignment = Alignment.CenterVertically,
        // Çizgiler ile yazı arasında küçük boşluk
        horizontalArrangement = Arrangement.spacedBy(spacing.small)
    ) {
        // Sol çizgi, kalan alanın yarısını kaplar
        HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
        // "veya" yazısı, ikincil yazı renginde
        Text(
            // Ayraç metni
            text = stringResource(R.string.auth_or),
            // Küçük etiket stili
            style = MaterialTheme.typography.labelLarge,
            // İkincil yazı rengi (kart zemini üzerinde kontrast kontrol edildi)
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        // Sağ çizgi, kalan alanın yarısını kaplar
        HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
    }
    // "Google ile devam et" butonu
    OutlinedButton(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
        // Buton metni
        Text(text = stringResource(R.string.auth_google_continue))
    }
}
