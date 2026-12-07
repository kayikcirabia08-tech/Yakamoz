package com.rabis.yakamoz.feature.container

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.ui.SceneTextScrim
import com.rabis.yakamoz.domain.model.DailyMotivation
import com.rabis.yakamoz.domain.model.DayPeriod
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

// Konteynerlar sekmesinin üstündeki selamlama: günün saatine göre "Günaydın, <nick>" gibi bir başlık
// ve altında her gün değişen kısa bir motivasyon cümlesi.
// Yazılar sahnenin doğrudan üstünde durduğu için yumuşak koruyucu zemin (SceneTextScrim) üzerine konur.
// Saat, uygulama her öne geldiğinde ve her saat başında yeniden okunur, böylece selamlama güncel kalır.
@Composable
fun GreetingHeader(
    // Kullanıcının takma adı
    nick: String,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Şu anki tarih ve saat
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    // Uygulama her öne geldiğinde saati yeniden oku (ör. gece açık bırakılıp sabah dönülünce)
    LifecycleResumeEffect(Unit) {
        // Saati güncelle
        now = LocalDateTime.now()
        // Arka plana geçerken yapılacak bir temizlik yok
        onPauseOrDispose { }
    }
    // Ekran açık kalırsa bir sonraki saat başında selamlamayı güncelle
    LaunchedEffect(now) {
        // Bir sonraki saat başı
        val nextHour = now.truncatedTo(ChronoUnit.HOURS).plusHours(1)
        // O ana kadar bekle (bir saniye pay bırakılır)
        delay(Duration.between(now, nextHour).toMillis() + CLOCK_MARGIN_MILLIS)
        // Saati güncelle
        now = LocalDateTime.now()
    }
    // Günün bölümü
    val period = DayPeriod.fromHour(now.hour)
    // Tüm motivasyon cümleleri
    val motivations = stringArrayResource(R.array.daily_motivations)
    // Bugünün cümlesi
    val motivation = motivations[DailyMotivation.indexFor(now.toLocalDate().toEpochDay(), motivations.size)]
    // Yazıların arkasındaki yumuşak koruyucu zemin
    SceneTextScrim(modifier = modifier) {
        // Selamlama ve cümle alt alta
        Column(verticalArrangement = Arrangement.spacedBy(YakamozTheme.spacing.extraSmall)) {
            // "Günaydın, Rabis"
            Text(
                // Selamlama metni
                text = stringResource(period.greetingRes, nick),
                // Büyük başlık stili
                style = MaterialTheme.typography.headlineSmall,
                // Zemin üzerindeki yazı rengi (koruyucu zeminde kontrast kontrol edildi)
                color = MaterialTheme.colorScheme.onBackground
            )
            // Günün cümlesi
            Text(
                // Cümle
                text = motivation,
                // Gövde metni stili
                style = MaterialTheme.typography.bodyMedium,
                // İkincil yazı rengi (koruyucu zeminde kontrast kontrol edildi)
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// Günün bölümüne göre selamlama metni
@get:StringRes
private val DayPeriod.greetingRes: Int
    // Bölüme göre doğru metni seç
    get() = when (this) {
        // "Gece kuşu musun, ...?"
        DayPeriod.NIGHT_OWL -> R.string.greeting_night_owl
        // "Günaydın, ..."
        DayPeriod.MORNING -> R.string.greeting_morning
        // "İyi günler, ..."
        DayPeriod.AFTERNOON -> R.string.greeting_afternoon
        // "İyi akşamlar, ..."
        DayPeriod.EVENING -> R.string.greeting_evening
        // "İyi geceler, ..."
        DayPeriod.NIGHT -> R.string.greeting_night
    }

// Saat başı güncellemesinde bırakılan pay (milisaniye)
private const val CLOCK_MARGIN_MILLIS = 1_000L
