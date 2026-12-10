package com.rabis.yakamoz.core.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.rabis.yakamoz.R
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.domain.model.AppTheme
import com.rabis.yakamoz.domain.model.Element
import com.rabis.yakamoz.domain.model.PointLimits
import com.rabis.yakamoz.domain.model.Streak
import com.rabis.yakamoz.domain.model.StreakStatus
import com.rabis.yakamoz.domain.usecase.StreakRules

// Serinin bugünkü hali. Gün, puan sistemiyle aynı şekilde Türkiye saatine göre telefonun saatinden hesaplanır
// (sadece gösterim içindir; seriyi büyütme kararını güvenlik kuralları sunucu saatiyle verir).
fun currentStreakStatus(streak: Streak): StreakStatus =
    // Bugünün gün numarasıyla kuralı uygula
    StreakRules.status(streak = streak, today = PointLimits.dayIndex(System.currentTimeMillis()))

// Çalışma serisi kapsülü: elementin simgesi ve gün sayısı ("alev 5 gün").
// Opak bir zemini vardır (yüzey rengi), bu yüzden hem kartların hem sahnenin üstünde okunur.
// Seri ara verdiyse simge soluk görünür; pausedText verilmişse gün sayısı yerine o yazılır.
@Composable
fun StreakBadge(
    // Kullanıcının elementi (simge)
    element: Element,
    // Serinin bugünkü hali
    status: StreakStatus,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier,
    // Seri ara verdiğinde gün sayısı yerine gösterilecek kısa yazı (null ise "0 gün")
    pausedText: String? = null
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Gösterilecek gün sayısı (seri sürmüyorsa 0)
    val days = (status as? StreakStatus.Active)?.days ?: 0
    // Seri sürüyor mu
    val active = status is StreakStatus.Active
    // Kapsüldeki yazı: ara verdiyse ve kısa yazı verildiyse o, değilse "5 gün"
    val text = if (status is StreakStatus.Paused && pausedText != null) pausedText else pluralStringResource(R.plurals.streak_days, days, days)
    // Ekran okuyucunun okuyacağı açıklama: "5 günlük çalışma serisi"
    val description = pluralStringResource(R.plurals.streak_days_description, days, days)
    // Simge ve yazı yan yana
    Row(
        // Kapsülün görünümü
        modifier = modifier
            // Ekran okuyucu simgeyi ve yazıyı tek bir açıklama olarak okusun
            .clearAndSetSemantics { contentDescription = description }
            // Opak kapsül zemini
            .background(color = MaterialTheme.colorScheme.surface, shape = CircleShape)
            // İç boşluk
            .padding(horizontal = spacing.small + spacing.extraSmall, vertical = spacing.extraSmall),
        // Dikeyde ortala
        verticalAlignment = Alignment.CenterVertically,
        // Simge ile yazı arasına küçük boşluk
        horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall)
    ) {
        // Elementin seri simgesi
        Icon(
            // Simge dosyası
            painter = painterResource(element.streakIconRes()),
            // Açıklama kapsülün kendisinde
            contentDescription = null,
            // Seri sürüyorsa ana renk, değilse soluk ikincil renk
            tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            // Simge boyutu
            modifier = Modifier.size(ICON_SIZE)
        )
        // "5 gün"
        Text(
            // Metin
            text = text,
            // Küçük, belirgin etiket stili
            style = MaterialTheme.typography.labelLarge,
            // Yüzey üzerindeki yazı rengi (kontrast kontrol edildi)
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

// Serinin profilde kapsülün altında gösterilen mesajı (suçlamayan, teşvik eden bir dil)
@Composable
fun streakMessage(status: StreakStatus): String = stringResource(
    // Duruma göre metin
    when (status) {
        // Hiç seri yok
        StreakStatus.None -> R.string.streak_message_none
        // Ara verdi
        StreakStatus.Paused -> R.string.streak_message_paused
        // Sürüyor: bugün de sayıldıysa tebrik, değilse hatırlatma
        is StreakStatus.Active -> if (status.doneToday) R.string.streak_message_done_today else R.string.streak_message_continue
    }
)

// Elementin seri simgesi (Material Symbols Rounded, dolu)
@DrawableRes
private fun Element.streakIconRes(): Int = when (this) {
    // Ateş: alev
    Element.FIRE -> R.drawable.ic_streak_fire
    // Su: dalga
    Element.WATER -> R.drawable.ic_streak_water
    // Toprak: filiz
    Element.EARTH -> R.drawable.ic_streak_earth
    // Hava: rüzgar
    Element.AIR -> R.drawable.ic_streak_air
}

// Simgenin boyutu
private val ICON_SIZE = 18.dp

// Android Studio önizlemesi: sürüyor ve ara vermiş haller
@Preview(showBackground = true)
@Composable
private fun StreakBadgePreview() {
    // Su temasıyla göster
    YakamozTheme(appTheme = AppTheme.WATER) {
        // İki hal yan yana
        Row(horizontalArrangement = Arrangement.spacedBy(YakamozTheme.spacing.small)) {
            // 5 günlük seri
            StreakBadge(element = Element.WATER, status = StreakStatus.Active(days = 5, doneToday = true))
            // Ara vermiş seri, kısa yazıyla
            StreakBadge(element = Element.WATER, status = StreakStatus.Paused, pausedText = stringResource(R.string.streak_paused_short))
        }
    }
}
