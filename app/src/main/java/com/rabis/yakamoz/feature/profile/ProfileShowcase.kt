package com.rabis.yakamoz.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rabis.yakamoz.core.sticker.TitleSticker
import com.rabis.yakamoz.core.theme.YakamozTheme
import com.rabis.yakamoz.domain.model.ProfileAbout
import com.rabis.yakamoz.domain.model.Title

// Aktif unvan satırı: küçük çıkartma ve unvanın adı (ana renkte). Unvan yoksa hiçbir şey çizilmez.
@Composable
fun ActiveTitleLine(
    // Aktif unvan
    title: Title?,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier
) {
    // Unvan yoksa çizme
    if (title == null) return
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Yan yana
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.extraSmall)) {
        // Küçük çıkartma (adı yanında yazdığı için ekran okuyucuya ayrıca okunmaz)
        TitleSticker(title = title, modifier = Modifier.size(ACTIVE_STICKER_SIZE))
        // Unvanın adı (ana renk, kart zemini üzerinde kontrast kontrol edildi)
        Text(text = stringResource(title.nameRes()), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
    }
}

// Vitrin: en fazla üç çıkartma, altlarında adları
@Composable
fun ShowcaseRow(
    // Vitrindeki unvanlar
    showcase: List<Title>,
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier,
    // Çıkartmanın boyu
    stickerSize: Dp = SHOWCASE_STICKER_SIZE
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Yan yana, ortalı
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        // Her unvan
        showcase.forEach { title ->
            // Çıkartma ve ad alt alta
            Column(
                // Sabit genişlik (adlar hizalı dursun)
                modifier = Modifier.width(stickerSize + spacing.large),
                // Ortala
                horizontalAlignment = Alignment.CenterHorizontally,
                // Küçük boşluk
                verticalArrangement = Arrangement.spacedBy(spacing.extraSmall)
            ) {
                // Çıkartma
                TitleSticker(title = title, modifier = Modifier.size(stickerSize))
                // Ad
                Text(
                    // Unvanın adı
                    text = stringResource(title.nameRes()),
                    // Küçük etiket
                    style = MaterialTheme.typography.labelMedium,
                    // Ortalı
                    textAlign = TextAlign.Center,
                    // En fazla iki satır
                    maxLines = 2,
                    // Sığmazsa üç nokta
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// Kendini tanıtma alanı: yazı, etiketler ve çalışma zamanı. emptyText null ise boşken hiçbir şey çizilmez.
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutContent(
    // Kendini tanıtma alanı
    about: ProfileAbout,
    // Boşken gösterilecek metin (null ise gösterilmez)
    emptyText: String? = null
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Boşsa
    if (about.isEmpty) {
        // Boş metni göster (varsa)
        if (emptyText != null) Text(text = emptyText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        // Dur
        return
    }
    // Alt alta
    Column(verticalArrangement = Arrangement.spacedBy(spacing.small)) {
        // Yazı varsa
        if (about.text.isNotBlank()) Text(text = about.text, style = MaterialTheme.typography.bodyMedium)
        // Etiketler ve çalışma zamanı kapsüller halinde, sığmayınca alt satıra geçer
        if (about.tags.isNotEmpty() || about.studyTime != null) {
            // Akan satır
            FlowRow(horizontalArrangement = Arrangement.spacedBy(spacing.small), verticalArrangement = Arrangement.spacedBy(spacing.small)) {
                // Çalışma zamanı önce, vurgulu kapsülde
                about.studyTime?.let { time -> InfoPill(text = stringResource(time.labelRes()), emphasized = true) }
                // Etiketler
                about.tags.forEach { tag -> InfoPill(text = stringResource(tag.labelRes()), emphasized = false) }
            }
        }
    }
}

// Küçük bilgi kapsülü (tıklanamaz)
@Composable
private fun InfoPill(
    // Yazı
    text: String,
    // Vurgulu mu (çalışma zamanı)
    emphasized: Boolean
) {
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Opak kapsül
    Surface(
        // Küçük köşe
        shape = MaterialTheme.shapes.small,
        // Vurguluysa üçüncül kutu, değilse ikincil kutu rengi
        color = if (emphasized) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
        // Yazı rengi (kendi zemini üzerinde kontrast kontrol edildi)
        contentColor = if (emphasized) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
    ) {
        // Yazı
        Text(
            // Metin
            text = text,
            // Küçük etiket
            style = MaterialTheme.typography.labelMedium,
            // İç boşluk
            modifier = Modifier.padding(horizontal = spacing.small, vertical = spacing.extraSmall)
        )
    }
}

// Aktif unvan satırındaki çıkartmanın boyu
private val ACTIVE_STICKER_SIZE = 22.dp

// Vitrindeki çıkartmanın varsayılan boyu
private val SHOWCASE_STICKER_SIZE = 64.dp
