package com.rabis.yakamoz.feature.social

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rabis.yakamoz.R
import com.rabis.yakamoz.domain.model.AvatarMood
import com.rabis.yakamoz.core.avatar.ElementSpirit
import com.rabis.yakamoz.core.avatar.SPIRIT_HEIGHT_RATIO
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.core.ui.StreakBadge
import com.rabis.yakamoz.core.ui.currentStreakStatus
import com.rabis.yakamoz.domain.model.FocusPresence
import com.rabis.yakamoz.domain.model.Level
import com.rabis.yakamoz.domain.model.NudgeMessage
import com.rabis.yakamoz.domain.model.UserProfile
import com.rabis.yakamoz.feature.profile.nameRes
import kotlin.math.ceil

// Bir kişinin küçük avatarı. Çalışıyorsa çalışma halinde, değilse boşta.
@Composable
fun FriendAvatar(
    // Kişinin profili
    profile: UserProfile,
    // Şu an çalışıyor mu
    working: Boolean,
    // Genişlik (yükseklik genişlikten hesaplanır)
    width: Dp,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Element ruhu
    ElementSpirit(
        // Element
        element = profile.element,
        // Avatar
        avatar = profile.avatar,
        // Boyut: genişlik ve üstte kalp için boşluk
        modifier = modifier.size(width = width, height = width * SPIRIT_HEIGHT_RATIO),
        // Çalışıyorsa çalışma hali
        mood = if (working) AvatarMood.FOCUSING else AvatarMood.IDLE
    )
}

// Kişinin seviyesi: "Kor · 2. seviye"
@Composable
fun levelText(profile: UserProfile): String {
    // Puandan seviye
    val level = Level.fromPoints(profile.totalPoints)
    // Elemente göre seviye adı ve numarası
    return stringResource(R.string.profile_level_title, stringResource(level.nameRes(profile.element)), level.number)
}

// "Çalışıyor · 12 dk kaldı" veya "Şu an çalışmıyor". Çalışıyorsa ana renkte, değilse ikincil renkte.
@Composable
fun WorkingStatusText(
    // Kişinin şu anki odak seansı (yoksa null)
    presence: FocusPresence?,
    // Şu anki zaman
    nowMillis: Long,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Çalışıyor mu
    val working = presence?.isWorkingAt(nowMillis) == true
    // Metin
    val text = if (working && presence != null) {
        // Planlanan bitişe kalan dakika (yukarı yuvarlanır, en az 1)
        val minutes = ceil((presence.startedAtMillis + presence.plannedMinutes * MINUTE_MILLIS - nowMillis) / MINUTE_MILLIS.toDouble()).toInt().coerceAtLeast(1)
        // "Çalışıyor · 12 dk kaldı"
        pluralStringResource(R.plurals.friend_working_remaining, minutes, minutes)
    } else {
        // "Şu an çalışmıyor"
        stringResource(R.string.friend_not_working)
    }
    // Yazı
    Text(
        // Metin
        text = text,
        // Küçük etiket stili
        style = MaterialTheme.typography.labelMedium,
        // Çalışıyorsa ana renk, değilse ikincil renk (ikisi de kart zemini üzerinde kontrast kontrol edildi)
        color = if (working) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        // Görünüm ayarları
        modifier = modifier
    )
}

// Arkadaş listesindeki bir satır: avatar, nick, seviye, seri, çalışıyor bilgisi ve sağda dürtme butonu.
// Satıra dokununca arkadaşın profili açılır.
@Composable
fun FriendRow(
    // Kişinin profili
    profile: UserProfile,
    // Şu anki zaman
    nowMillis: Long,
    // Satıra dokununca
    onClick: () -> Unit,
    // Dürt butonuna basınca
    onNudge: () -> Unit,
    // Dürtme gönderiliyor (buton pasif)
    busy: Boolean
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Ekran okuyucunun okuyacağı eylem adı
    val openLabel = stringResource(R.string.friend_open_profile_action)
    // Çalışıyor mu
    val working = profile.focusPresence?.isWorkingAt(nowMillis) == true
    // Satır
    Row(
        // Satırın ayarları
        modifier = Modifier
            // Tam genişlik
            .fillMaxWidth()
            // Dokununca profili aç
            .clickable(onClick = onClick)
            // Ekran okuyucuya eylemin adını söyle
            .semantics { onClick(label = openLabel, action = null) }
            // Dikey iç boşluk
            .padding(vertical = spacing.extraSmall),
        // Dikeyde ortala
        verticalAlignment = Alignment.CenterVertically,
        // Ögeler arasına boşluk
        horizontalArrangement = Arrangement.spacedBy(spacing.small)
    ) {
        // Küçük avatar
        FriendAvatar(profile = profile, working = working, width = ROW_AVATAR_WIDTH)
        // Bilgiler alt alta
        Column(
            // Kalan genişlik
            modifier = Modifier.weight(1f),
            // Satırlar arasına küçük boşluk
            verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)
        ) {
            // Nick
            Text(text = profile.nick, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            // Seviye
            Text(text = levelText(profile), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            // Seri ve çalışıyor bilgisi yan yana
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.small)) {
                // Seri kapsülü
                StreakBadge(element = profile.element, status = currentStreakStatus(profile.streak))
                // Çalışıyor bilgisi
                WorkingStatusText(presence = profile.focusPresence, nowMillis = nowMillis, modifier = Modifier.weight(1f, fill = false))
            }
        }
        // Dürt butonu
        IconButton(onClick = onNudge, enabled = !busy) {
            // El sallama ikonu
            Icon(
                // İkon dosyası
                painter = painterResource(R.drawable.ic_nudge),
                // Ekran okuyucu: "Ece adlı arkadaşını dürt"
                contentDescription = stringResource(R.string.friend_nudge_description, profile.nick),
                // Ana renkte
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

// Satırdaki avatarın genişliği
private val ROW_AVATAR_WIDTH = 48.dp

// Bir dakika (milisaniye)
private const val MINUTE_MILLIS = 60_000L
