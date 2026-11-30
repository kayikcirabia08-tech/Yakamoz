package com.rabis.yakamoz.feature.auth

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.rabis.yakamoz.R
import com.rabis.yakamoz.domain.model.EmailValidationResult
import com.rabis.yakamoz.domain.model.PasswordValidationResult

// Giriş, kayıt ve şifre sıfırlama ekranlarında ortak kullanılan e-posta alanı
@Composable
fun EmailField(
    // Alandaki yazı
    value: String,
    // Kullanıcı yazdıkça çağrılır
    onValueChange: (String) -> Unit,
    // Alanın altında gösterilecek kontrol hatası (yoksa null)
    error: EmailValidationResult?,
    // Klavyedeki eylem tuşu (İleri veya Tamam)
    imeAction: ImeAction,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier,
    // İşlem sürerken alan pasif olur
    enabled: Boolean = true,
    // Klavyedeki eylem tuşuna basılınca çağrılır. Null ise varsayılan davranış (sonraki alana geç) kullanılır.
    onImeAction: (() -> Unit)? = null,
    // Kayıt ekranında true: otomatik doldurma sistemine bunun yeni bir hesap olduğunu söyler
    isNewAccount: Boolean = false
) {
    // Gösterilecek hata mesajının kaynak kimliği (hata yoksa null)
    val errorRes = error?.toMessageResOrNull()
    // Otomatik doldurma türü: hem e-posta hem kullanıcı adı (şifre yöneticileri hesabı e-postayla eşler)
    val autofillType = if (isNewAccount) {
        // Kayıt: yeni kullanıcı adı olarak kaydedilsin
        ContentType.NewUsername + ContentType.EmailAddress
    } else {
        // Giriş: kayıtlı kullanıcı adı önerilsin
        ContentType.Username + ContentType.EmailAddress
    }
    // Çerçeveli metin alanı
    OutlinedTextField(
        // Alandaki yazı
        value = value,
        // Yazı değişince çağrılacak fonksiyon
        onValueChange = onValueChange,
        // Alan genişliği ve otomatik doldurma işareti
        modifier = modifier
            // Alan ekran genişliğini kaplasın
            .fillMaxWidth()
            // Android'in otomatik doldurma sistemi bu alanı e-posta/kullanıcı adı olarak tanısın
            .semantics { contentType = autofillType },
        // Alanın aktif olup olmadığı
        enabled = enabled,
        // Alanın üstündeki etiket: "E-posta"
        label = { Text(text = stringResource(R.string.auth_email_label)) },
        // Hata varsa alanın çerçevesi ve etiketi hata renginde görünür
        isError = errorRes != null,
        // Hata varsa alanın altında hata mesajını göster
        supportingText = errorRes?.let { res -> { Text(text = stringResource(res)) } },
        // Alan tek satır olsun
        singleLine = true,
        // E-postaya uygun klavye aç, otomatik düzeltmeyi kapat
        keyboardOptions = KeyboardOptions(
            // @ işaretli e-posta klavyesi
            keyboardType = KeyboardType.Email,
            // Klavyedeki eylem tuşu
            imeAction = imeAction,
            // E-posta adreslerinde otomatik düzeltme istenmez
            autoCorrectEnabled = false
        ),
        // Eylem tuşu davranışı: verilen fonksiyon varsa onu çalıştır, yoksa varsayılanı kullan
        keyboardActions = if (onImeAction != null) KeyboardActions(onAny = { onImeAction() }) else KeyboardActions.Default
    )
}

// Giriş ve kayıt ekranlarında ortak kullanılan şifre alanı ("Göster/Gizle" düğmeli)
@Composable
fun PasswordField(
    // Alandaki yazı
    value: String,
    // Kullanıcı yazdıkça çağrılır
    onValueChange: (String) -> Unit,
    // Alanın altında gösterilecek kontrol hatası (yoksa null)
    error: PasswordValidationResult?,
    // Şifre açık mı gösteriliyor
    isPasswordVisible: Boolean,
    // "Göster/Gizle" düğmesine basılınca çağrılır
    onToggleVisibility: () -> Unit,
    // Klavyedeki eylem tuşuna basılınca çağrılır (ör. giriş yap)
    onImeAction: () -> Unit,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier,
    // İşlem sürerken alan pasif olur
    enabled: Boolean = true,
    // Hata yokken alanın altında gösterilecek yardımcı metin (ör. "En az 8 karakter")
    @StringRes helperRes: Int? = null,
    // Kayıt ekranında true: şifre yöneticisi yeni ve güçlü bir şifre önerebilir
    isNewPassword: Boolean = false
) {
    // Hata varsa hata mesajı, yoksa yardımcı metin gösterilir
    val errorRes = error?.toMessageResOrNull()
    // Alanın altında gösterilecek metnin kaynak kimliği
    val supportingRes = errorRes ?: helperRes
    // Otomatik doldurma türü: kayıtta yeni şifre, girişte kayıtlı şifre
    val autofillType = if (isNewPassword) ContentType.NewPassword else ContentType.Password
    // Çerçeveli metin alanı
    OutlinedTextField(
        // Alandaki yazı
        value = value,
        // Yazı değişince çağrılacak fonksiyon
        onValueChange = onValueChange,
        // Alan genişliği ve otomatik doldurma işareti
        modifier = modifier
            // Alan ekran genişliğini kaplasın
            .fillMaxWidth()
            // Android'in otomatik doldurma sistemi bu alanı şifre olarak tanısın
            .semantics { contentType = autofillType },
        // Alanın aktif olup olmadığı
        enabled = enabled,
        // Alanın üstündeki etiket: "Şifre"
        label = { Text(text = stringResource(R.string.auth_password_label)) },
        // Hata varsa alanın çerçevesi hata renginde görünür
        isError = errorRes != null,
        // Alanın altındaki hata mesajı veya yardımcı metin
        supportingText = supportingRes?.let { res -> { Text(text = stringResource(res)) } },
        // Şifre gizliyse karakterler nokta olarak gösterilir
        visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        // Alanın sağ ucundaki "Göster/Gizle" düğmesi
        trailingIcon = {
            // Basılınca şifrenin görünürlüğünü değiştir
            TextButton(onClick = onToggleVisibility, enabled = enabled) {
                // Duruma göre "Gizle" veya "Göster" yaz
                Text(
                    // Şifre görünüyorsa "Gizle", gizliyse "Göster"
                    text = stringResource(
                        if (isPasswordVisible) R.string.auth_password_hide else R.string.auth_password_show
                    )
                )
            }
        },
        // Alan tek satır olsun
        singleLine = true,
        // Şifreye uygun klavye aç, eylem tuşu "Tamam" olsun
        keyboardOptions = KeyboardOptions(
            // Şifre klavyesi (öneri ve otomatik düzeltme kapalı)
            keyboardType = KeyboardType.Password,
            // Klavyedeki eylem tuşu "Tamam"
            imeAction = ImeAction.Done
        ),
        // "Tamam" tuşuna basılınca verilen işlemi çalıştır
        keyboardActions = KeyboardActions(onDone = { onImeAction() })
    )
}
