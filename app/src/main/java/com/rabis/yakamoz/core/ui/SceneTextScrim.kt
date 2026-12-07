package com.rabis.yakamoz.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import com.rabis.yakamoz.core.theme.SCENE_SCRIM_ALPHA
import com.rabis.yakamoz.core.theme.YakamozTheme

// Yaşayan sahnenin doğrudan üstünde duran yazılar için yumuşak koruyucu zemin.
// Zemin, temanın arka plan rengindedir ve SCENE_SCRIM_ALPHA kadar opaktır. Kenarları iki ince katmanla
// yumuşatılır, böylece bir kutu gibi değil, sahnenin o bölgede sakinleşmesi gibi görünür.
// Parçacıklar arkasından geçerken söner, yazının kontrastı bozulmaz.
// Kontrast betiği (tools/check_contrast.py) yazıları bu zeminin en kötü durumu üzerinde kontrol eder.
// Kullanım: selamlama, slogan, sahne üstündeki bağlantılar. Opak kartların içindeki yazılar için gerekmez.
@Composable
fun SceneTextScrim(
    // Dışarıdan verilebilecek görünüm ayarları
    modifier: Modifier = Modifier,
    // İçeriğin zemin içindeki hizası
    contentAlignment: Alignment = Alignment.TopStart,
    // Zeminin üzerindeki yazılar
    content: @Composable () -> Unit
) {
    // Zemin rengi: temanın arka planı
    val color = MaterialTheme.colorScheme.background
    // Köşe yuvarlaklığı: büyük bento kart şekli
    val shape = MaterialTheme.shapes.large
    // Tema boşluk değerlerine kısa erişim
    val spacing = YakamozTheme.spacing
    // Kenar yumuşatma genişliği
    val feather = spacing.small
    // Zemini çizen ve içeriği taşıyan kutu
    Box(
        // Kutunun ayarları
        modifier = modifier
            // Zemini içeriğin arkasına çiz (şekiller sadece boyut değişince hesaplanır)
            .drawWithCache {
                // Yumuşatma genişliği (piksel)
                val featherPx = feather.toPx()
                // En dıştaki, en soluk katman
                val outerOutline = shape.createOutline(Size(size.width + featherPx * 2f, size.height + featherPx * 2f), layoutDirection, this)
                // Ortadaki katman
                val middleOutline = shape.createOutline(Size(size.width + featherPx, size.height + featherPx), layoutDirection, this)
                // Asıl zemin
                val innerOutline = shape.createOutline(size, layoutDirection, this)
                // Her çizimde çalışan kısım
                onDrawBehind {
                    // Dış katman, kutunun dışına taşar
                    translate(left = -featherPx, top = -featherPx) {
                        // En soluk katman
                        drawOutline(outline = outerOutline, color = color, alpha = SCENE_SCRIM_ALPHA * OUTER_LAYER_SHARE)
                    }
                    // Orta katman
                    translate(left = -featherPx / 2f, top = -featherPx / 2f) {
                        // Yarı soluk katman
                        drawOutline(outline = middleOutline, color = color, alpha = SCENE_SCRIM_ALPHA * MIDDLE_LAYER_SHARE)
                    }
                    // Asıl zemin (kontrast hesabı bu katmanın saydamlığıyla yapılır)
                    drawOutline(outline = innerOutline, color = color, alpha = SCENE_SCRIM_ALPHA)
                }
            }
            // Yazı ile zeminin kenarı arasındaki boşluk
            .padding(horizontal = spacing.medium, vertical = spacing.small),
        // İçeriğin hizası
        contentAlignment = contentAlignment
    ) {
        // Yazılar
        content()
    }
}

// Dış katmanın asıl zemine göre saydamlık oranı
private const val OUTER_LAYER_SHARE = 0.3f

// Orta katmanın asıl zemine göre saydamlık oranı
private const val MIDDLE_LAYER_SHARE = 0.5f
