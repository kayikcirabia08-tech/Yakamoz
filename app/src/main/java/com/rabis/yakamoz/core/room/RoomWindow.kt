package com.rabis.yakamoz.core.room

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import com.rabis.yakamoz.core.scene.ThemeScene

// Pencereden görünen manzara: temanın yaşayan sahnesi.
// Sahne düz bir dikdörtgende çizilir, sonra bir dönüşüm matrisiyle sağ duvarın eğimine uydurulur (eğme, "skew").
// Örnek: dikdörtgenin sağa giden kenarı ekranda sağ aşağı eğik gider, tıpkı duvarın kendisi gibi.
// Sahne ekranın paylaşılan saatini kullanır, ayrı bir saat açmaz.
@Composable
internal fun RoomWindowScene(
    // Odanın izometrik dönüşümü
    projection: IsoProjection
) {
    // Piksel ve dp çevirisi için ekran yoğunluğu
    val density = LocalDensity.current
    // Pencere açıklığının genişliği (piksel, duvar boyunca)
    val widthPx = (WINDOW_X1 - WINDOW_X0) * projection.unit
    // Pencere açıklığının yüksekliği (piksel)
    val heightPx = (WINDOW_Z1 - WINDOW_Z0) * projection.unit
    // Pencerenin sol üst köşesinin ekrandaki yeri
    val topLeft = projection.point(WINDOW_X0, 0f, WINDOW_Z1)
    // Sahneyi taşıyan kutu (odanın sol üstünde durur, dönüşüm onu pencereye taşır)
    Box(
        // Kutunun ayarları
        modifier = Modifier
            // Pencere açıklığı boyutu
            .size(with(density) { widthPx.toDp() }, with(density) { heightPx.toDp() })
            // Dönüşüm matrisi sadece boyut veya konum değişince oluşturulur
            .drawWithCache {
                // Eğme matrisi: yatay eksen duvar boyunca (sağ aşağı), dikey eksen düz aşağı
                val matrix = Matrix().apply {
                    // Yatay birim ekranda yataya bu kadar gider
                    values[Matrix.ScaleX] = COS30
                    // Yatay birim ekranda aşağıya bu kadar gider (duvarın eğimi)
                    values[Matrix.SkewY] = SIN30
                    // Pencerenin sol üst köşesine taşı (yatay)
                    values[Matrix.TranslateX] = topLeft.x
                    // Pencerenin sol üst köşesine taşı (dikey)
                    values[Matrix.TranslateY] = topLeft.y
                }
                // Her çizimde: dönüştür, pencereye kırp, sahneyi çiz
                onDrawWithContent {
                    // Dönüşümü uygula
                    withTransform({
                        // Eğme ve taşıma
                        transform(matrix)
                        // Sahne pencere açıklığının dışına taşmasın
                        clipRect(0f, 0f, size.width, size.height)
                    }) {
                        // Sahneyi çiz
                        this@onDrawWithContent.drawContent()
                    }
                }
            }
    ) {
        // Temanın yaşayan sahnesi
        ThemeScene()
    }
}
