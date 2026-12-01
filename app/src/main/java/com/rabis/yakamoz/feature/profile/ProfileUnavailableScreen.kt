package com.rabis.yakamoz.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme

// Profil okunamadığında gösterilen ekran (ör. güvenlik kuralları reddetti veya veri bozuk).
// Firestore dinleyicisi hatadan sonra kapandığı için "Tekrar dene" dinleyiciyi yeniden başlatır.
@Composable
fun ProfileUnavailableScreen(
    // "Tekrar dene" butonuna basılınca çağrılır
    onRetryClick: () -> Unit,
    // "Çıkış yap" bağlantısına basılınca çağrılır
    onSignOutClick: () -> Unit,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Ekranın temel iskeleti
    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        // Ögeleri ekranın ortasına dizen sütun
        Column(
            // Sütunun yerleşim ayarları
            modifier = Modifier
                // Tüm ekranı kapla
                .fillMaxSize()
                // Sistem çubuklarına çarpmamak için boşluk
                .padding(innerPadding)
                // Ekran kenarlarından boşluk
                .padding(spacing.large),
            // Ögeleri dikeyde ortala ve aralarına boşluk koy
            verticalArrangement = Arrangement.spacedBy(spacing.medium, Alignment.CenterVertically),
            // Ögeleri yatayda ortala
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Başlık: "Profilin yüklenemedi"
            Text(
                // Başlık metni
                text = stringResource(R.string.profile_load_error_title),
                // Başlık stili
                style = MaterialTheme.typography.headlineSmall,
                // Ortalı
                textAlign = TextAlign.Center
            )
            // Açıklama
            Text(
                // Açıklama metni
                text = stringResource(R.string.profile_load_error_body),
                // Gövde yazı stili
                style = MaterialTheme.typography.bodyLarge,
                // İkincil yazı rengi
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                // Ortalı
                textAlign = TextAlign.Center
            )
            // "Tekrar dene" butonu
            Button(onClick = onRetryClick, modifier = Modifier.fillMaxWidth()) {
                // Buton metni
                Text(text = stringResource(R.string.profile_retry))
            }
            // "Çıkış yap" bağlantısı
            TextButton(onClick = onSignOutClick) {
                // Bağlantı metni
                Text(text = stringResource(R.string.profile_sign_out))
            }
        }
    }
}
