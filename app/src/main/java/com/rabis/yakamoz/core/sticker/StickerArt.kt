package com.rabis.yakamoz.core.sticker

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import com.rabis.yakamoz.core.theme.StickerColors
import com.rabis.yakamoz.domain.model.Title
import kotlin.math.cos
import kotlin.math.sin

// Çıkartmanın tek bir parçası: bir şekil ve rengi.
// stroke 0 ise şekil doldurulur, değilse o kalınlıkta çizgi olarak çizilir.
// outlined true ise parçanın çevresine kalın beyaz kenar çizilir; göz, ağız gibi küçük ayrıntılarda false'tur.
internal class StickerPiece(
    // Şekil (piksel cinsinden, çıkartmanın sol üst köşesine göre)
    val path: Path,
    // Renk
    val color: Color,
    // Çizgi kalınlığı (piksel, 0 ise dolu şekil)
    val stroke: Float = 0f,
    // Beyaz kenar alsın mı
    val outlined: Boolean = true
)

// Bir çıkartmanın bütün parçaları ve kenar kalınlığı. Bir kez üretilir, her karede yeniden kullanılır.
internal class StickerArt(
    // Parçalar, çizilme sırasıyla (öndekiler sonda)
    val pieces: List<StickerPiece>,
    // Beyaz kenarın kalınlığı (piksel)
    val border: Float
)

// Çıkartmanın çizimini verilen boyutta (piksel) üretir. Şekiller 100x100'lük bir kutuda tanımlanır ve ölçeklenir.
internal fun buildStickerArt(title: Title, sizePx: Float): StickerArt {
    // Ölçekli şekil üreticisi
    val b = StickerBuilder(scale = sizePx / UNIT_BOX)
    // Unvana göre çizim
    when (title) {
        // Gülen küçük alev
        Title.FIRST_SPARK -> b.firstSpark()
        // Ayak izleri ve gülen büyük ayak izi
        Title.FIRST_STEP -> b.firstStep()
        // El ele iki küçük arkadaş
        Title.COMPANION -> b.companion()
        // Gülen termometre
        Title.WARM_UP -> b.warmUp()
        // Üç günü işaretlenmiş takvim
        Title.STEADY -> b.steady()
        // Kitap taşıyan karınca
        Title.ANT -> b.ant()
        // Sırtında kitaplarla kaplumbağa
        Title.TORTOISE -> b.tortoise()
        // Alevden kanatlı anka kuşu
        Title.PHOENIX -> b.phoenix()
        // Gözlüklü baykuş
        Title.OWL -> b.owl()
        // Doğan güneşin önünde küçük kuş
        Title.DAWN_BIRD -> b.dawnBird()
        // Maskeli dalgıç
        Title.DIVER -> b.diver()
        // Kuyruğu parlayan ateşböceği
        Title.FIREFLY -> b.firefly()
        // Ağ ören örümcek
        Title.SPIDER -> b.spider()
        // Yaşlı çınar
        Title.PLANE_TREE -> b.planeTree()
        // Gece şapkalı uykucu ayı
        Title.BEAR -> b.bear()
        // Pi işaretli turta
        Title.PI -> b.pie()
        // Parti şapkalı yılbaşı kuşu
        Title.NEW_YEAR_BIRD -> b.newYearBird()
        // Üstünde kum saati olan sabır taşı
        Title.PATIENCE_STONE -> b.patienceStone()
    }
    // Hazır çizim
    return StickerArt(pieces = b.pieces, border = BORDER_UNITS * b.scale)
}

// 100x100'lük kutuda şekil tanımlayıp piksele çeviren yardımcı
internal class StickerBuilder(
    // Bir birimin piksel karşılığı
    val scale: Float
) {
    // Üretilen parçalar
    val pieces = mutableListOf<StickerPiece>()

    // Birimi piksele çevir
    private fun p(x: Float, y: Float) = Offset(x * scale, y * scale)

    // Daire
    fun circle(cx: Float, cy: Float, r: Float, color: Color, outlined: Boolean = true) {
        // Daire şekli
        val path = Path().apply { addOval(Rect(center = p(cx, cy), radius = r * scale)) }
        // Ekle
        pieces += StickerPiece(path, color, outlined = outlined)
    }

    // Elips (sol, üst, sağ, alt)
    fun oval(l: Float, t: Float, r: Float, bottom: Float, color: Color, outlined: Boolean = true) {
        // Elips şekli
        val path = Path().apply { addOval(Rect(p(l, t), p(r, bottom))) }
        // Ekle
        pieces += StickerPiece(path, color, outlined = outlined)
    }

    // Köşeleri yuvarlak dikdörtgen
    fun rect(l: Float, t: Float, r: Float, bottom: Float, radius: Float, color: Color, outlined: Boolean = true) {
        // Şekil
        val path = Path().apply {
            // Yuvarlak köşeli dikdörtgen
            addRoundRect(RoundRect(Rect(p(l, t), p(r, bottom)), CornerRadius(radius * scale)))
        }
        // Ekle
        pieces += StickerPiece(path, color, outlined = outlined)
    }

    // Çokgen (köşeleri x, y sırasıyla)
    fun poly(color: Color, vararg xy: Float, outlined: Boolean = true) {
        // Şekil
        val path = Path().apply {
            // İlk köşe
            moveTo(xy[0] * scale, xy[1] * scale)
            // Diğer köşeler
            var i = 2
            // Sırayla
            while (i < xy.size) {
                // Köşeye çizgi
                lineTo(xy[i] * scale, xy[i + 1] * scale)
                // Sonraki köşe
                i += 2
            }
            // Kapat
            close()
        }
        // Ekle
        pieces += StickerPiece(path, color, outlined = outlined)
    }

    // Düz çizgi
    fun line(x1: Float, y1: Float, x2: Float, y2: Float, width: Float, color: Color, outlined: Boolean = true) {
        // Şekil
        val path = Path().apply { moveTo(x1 * scale, y1 * scale); lineTo(x2 * scale, y2 * scale) }
        // Ekle
        pieces += StickerPiece(path, color, stroke = width * scale, outlined = outlined)
    }

    // Kavisli çizgi (başlangıç, kontrol noktası, bitiş)
    fun curve(x1: Float, y1: Float, cx: Float, cy: Float, x2: Float, y2: Float, width: Float, color: Color, outlined: Boolean = false) {
        // Şekil
        val path = Path().apply { moveTo(x1 * scale, y1 * scale); quadraticTo(cx * scale, cy * scale, x2 * scale, y2 * scale) }
        // Ekle
        pieces += StickerPiece(path, color, stroke = width * scale, outlined = outlined)
    }

    // Kavisli kenarlı kapalı şekil (alev, kanat gibi): başlangıç ve (kontrol, bitiş) çiftleri
    fun blob(color: Color, startX: Float, startY: Float, vararg controlAndEnd: Float, outlined: Boolean = true) {
        // Şekil
        val path = Path().apply {
            // Başlangıç
            moveTo(startX * scale, startY * scale)
            // Her kavis dört sayı: kontrol x, y ve bitiş x, y
            var i = 0
            // Sırayla (dört sayısı tam olan kavisler)
            while (i + 3 < controlAndEnd.size) {
                // Kavis
                quadraticTo(controlAndEnd[i] * scale, controlAndEnd[i + 1] * scale, controlAndEnd[i + 2] * scale, controlAndEnd[i + 3] * scale)
                // Sonraki kavis
                i += 4
            }
            // Sonda iki sayı kaldıysa (yanlış yazılmış şekil) çökmek yerine o noktaya düz çizgi çek
            if (i + 1 < controlAndEnd.size) lineTo(controlAndEnd[i] * scale, controlAndEnd[i + 1] * scale)
            // Kapat
            close()
        }
        // Ekle
        pieces += StickerPiece(path, color, outlined = outlined)
    }

    // Sevimli göz: beyaz daire ve bakan göz bebeği
    fun eye(cx: Float, cy: Float, r: Float, lookX: Float = 0f, lookY: Float = 0f) {
        // Gözün beyazı
        circle(cx, cy, r, StickerColors.eyeWhite, outlined = false)
        // Göz bebeği
        circle(cx + lookX * r * 0.35f, cy + lookY * r * 0.35f, r * 0.58f, StickerColors.ink, outlined = false)
        // Parıltı
        circle(cx + lookX * r * 0.35f - r * 0.2f, cy + lookY * r * 0.35f - r * 0.22f, r * 0.2f, StickerColors.eyeWhite, outlined = false)
    }

    // Kapalı göz (uyku veya huzur): aşağı kavisli çizgi
    fun closedEye(cx: Float, cy: Float, w: Float) {
        // Kavis
        curve(cx - w, cy, cx, cy + w * 0.8f, cx + w, cy, 1.8f, StickerColors.ink)
    }

    // Gülümseme
    fun smile(cx: Float, cy: Float, w: Float) {
        // Kavis
        curve(cx - w, cy, cx, cy + w * 0.9f, cx + w, cy, 1.6f, StickerColors.ink)
    }

    // Yanak
    fun blush(cx: Float, cy: Float, r: Float) {
        // Pembe yanak
        circle(cx, cy, r, StickerColors.blush, outlined = false)
    }

    // Dört köşeli küçük ışıltı (yıldız)
    fun sparkle(cx: Float, cy: Float, r: Float, color: Color, outlined: Boolean = false) {
        // İnce yıldız
        poly(color, cx, cy - r, cx + r * 0.28f, cy - r * 0.28f, cx + r, cy, cx + r * 0.28f, cy + r * 0.28f,
            cx, cy + r, cx - r * 0.28f, cy + r * 0.28f, cx - r, cy, cx - r * 0.28f, cy - r * 0.28f, outlined = outlined)
    }
}

// --- Unvan çizimleri. Koordinatlar 100x100'lük kutuda; çerçevenin dairesi ortada, yarıçapı 42. ---

// İlk Kıvılcım: gülen küçük bir alev ve etrafında kıvılcımlar
private fun StickerBuilder.firstSpark() {
    // Dış alev (kırmızı)
    blob(StickerColors.flameRed, 50f, 22f, 72f, 46f, 70f, 62f, 68f, 80f, 50f, 80f, 32f, 80f, 30f, 62f, 28f, 46f, 50f, 22f)
    // Orta alev (turuncu)
    blob(StickerColors.flameOrange, 50f, 36f, 64f, 52f, 63f, 64f, 62f, 76f, 50f, 76f, 38f, 76f, 37f, 64f, 36f, 52f, 50f, 36f, outlined = false)
    // İç alev (sarı)
    blob(StickerColors.flameYellow, 50f, 50f, 58f, 60f, 57f, 68f, 56f, 74f, 50f, 74f, 44f, 74f, 43f, 68f, 42f, 60f, 50f, 50f, outlined = false)
    // Gözler
    eye(44f, 62f, 3.5f)
    eye(56f, 62f, 3.5f)
    // Gülümseme
    smile(50f, 68f, 3f)
    // Yanaklar
    blush(40f, 67f, 2f)
    blush(60f, 67f, 2f)
    // Kıvılcımlar
    sparkle(26f, 34f, 5f, StickerColors.flameYellow)
    sparkle(76f, 30f, 4f, StickerColors.flameOrange)
    sparkle(80f, 58f, 3f, StickerColors.flameYellow)
}

// İlk Adım: arkada iki küçük ayak izi, önde gülen büyük bir ayak izi
private fun StickerBuilder.firstStep() {
    // Küçük ayak izleri (yol)
    oval(18f, 66f, 28f, 80f, StickerColors.brownLight, outlined = false)
    oval(30f, 52f, 40f, 66f, StickerColors.brownLight, outlined = false)
    // Büyük ayak tabanı
    oval(44f, 36f, 74f, 78f, StickerColors.skin)
    // Parmaklar (büyükten küçüğe)
    circle(48f, 30f, 5f, StickerColors.skin)
    circle(57f, 26f, 4.2f, StickerColors.skin)
    circle(65f, 26f, 3.8f, StickerColors.skin)
    circle(72f, 29f, 3.4f, StickerColors.skin)
    // Gözler
    eye(54f, 52f, 3.5f)
    eye(65f, 52f, 3.5f)
    // Gülümseme
    smile(59.5f, 59f, 3f)
    // Yanaklar
    blush(50f, 58f, 2f)
    blush(69f, 58f, 2f)
}

// Yol Arkadaşı: el ele tutuşan iki yuvarlak arkadaş ve üstlerinde kalp
private fun StickerBuilder.companion() {
    // Tutuşan eller (iki gövdenin arasında)
    line(40f, 62f, 60f, 62f, 3f, StickerColors.ink)
    // Soldaki arkadaş (mavi)
    circle(34f, 58f, 14f, StickerColors.blueLight)
    // Sağdaki arkadaş (pembe)
    circle(66f, 58f, 14f, StickerColors.pink)
    // Soldakinin gözleri ve gülümsemesi
    eye(30f, 55f, 2.8f, lookX = 0.5f)
    eye(38f, 55f, 2.8f, lookX = 0.5f)
    smile(34f, 62f, 2.6f)
    // Sağdakinin gözleri ve gülümsemesi
    eye(62f, 55f, 2.8f, lookX = -0.5f)
    eye(70f, 55f, 2.8f, lookX = -0.5f)
    smile(66f, 62f, 2.6f)
    // Üstte küçük kalp (iki daire ve üçgen)
    circle(46.5f, 31f, 4.5f, StickerColors.bookRed, outlined = false)
    circle(53.5f, 31f, 4.5f, StickerColors.bookRed, outlined = false)
    poly(StickerColors.bookRed, 42.2f, 32.5f, 57.8f, 32.5f, 50f, 41f, outlined = false)
}

// Isınma Turu: yüzü olan gülen bir termometre
private fun StickerBuilder.warmUp() {
    // Termometrenin camı
    rect(42f, 20f, 58f, 66f, 8f, StickerColors.paper)
    // Alttaki hazne
    circle(50f, 70f, 12f, StickerColors.bookRed)
    // Yükselen sıcaklık
    rect(46.5f, 34f, 53.5f, 66f, 3.5f, StickerColors.bookRed, outlined = false)
    // Ölçek çizgileri
    for (y in listOf(30f, 38f, 46f, 54f)) line(58f, y, 63f, y, 1.6f, StickerColors.ink, outlined = false)
    // Haznedeki yüz
    eye(46f, 69f, 2.8f)
    eye(54f, 69f, 2.8f)
    // Gülümseme
    smile(50f, 74f, 2.4f)
    // Sıcaklık ışıltıları
    sparkle(30f, 36f, 4f, StickerColors.flameOrange)
    sparkle(72f, 72f, 3.5f, StickerColors.flameYellow)
}

// Kararlı: üç günü yeşil tikle işaretlenmiş küçük bir takvim yaprağı
private fun StickerBuilder.steady() {
    // Takvimin sayfası
    rect(24f, 28f, 76f, 76f, 6f, StickerColors.paper)
    // Üstteki kırmızı şerit
    rect(24f, 28f, 76f, 40f, 6f, StickerColors.bookRed, outlined = false)
    // Asma halkaları
    rect(34f, 22f, 38f, 33f, 2f, StickerColors.ink, outlined = false)
    rect(62f, 22f, 66f, 33f, 2f, StickerColors.ink, outlined = false)
    // Üç günün kutuları ve tikleri
    for (x in listOf(32f, 46f, 60f)) {
        // Kutu
        rect(x, 46f, x + 9f, 55f, 2f, StickerColors.greenLight, outlined = false)
        // Tik
        line(x + 1.8f, 50.5f, x + 4f, 53f, 1.8f, StickerColors.greenDark, outlined = false)
        line(x + 4f, 53f, x + 7.5f, 47.5f, 1.8f, StickerColors.greenDark, outlined = false)
    }
    // Gözler
    eye(43f, 64f, 3f)
    eye(57f, 64f, 3f)
    // Gülümseme
    smile(50f, 70f, 2.6f)
    // Yanaklar
    blush(37f, 69f, 2f)
    blush(63f, 69f, 2f)
}

// Karınca: sırtında kırmızı bir kitap taşıyor
private fun StickerBuilder.ant() {
    // Bacaklar (gövdenin arkasında)
    for (x in listOf(40f, 50f, 60f)) line(x, 66f, x - 5f, 78f, 2.6f, StickerColors.brownDark)
    // Karın
    circle(64f, 64f, 11f, StickerColors.brown)
    // Göğüs
    circle(49f, 63f, 7f, StickerColors.brown)
    // Baş
    circle(34f, 57f, 10f, StickerColors.brown)
    // Antenler
    curve(30f, 48f, 24f, 38f, 20f, 36f, 2.2f, StickerColors.brownDark, outlined = true)
    curve(37f, 47f, 38f, 37f, 34f, 32f, 2.2f, StickerColors.brownDark, outlined = true)
    // Sırtındaki kitap: kapak ve sayfalar
    poly(StickerColors.bookRed, 42f, 40f, 72f, 34f, 75f, 47f, 45f, 53f)
    poly(StickerColors.paper, 45f, 47f, 73f, 41f, 74f, 45f, 46f, 51f, outlined = false)
    // Kitabı tutan ön bacak
    line(44f, 60f, 46f, 50f, 2.6f, StickerColors.brownDark)
    // Göz ve gülümseme
    eye(31f, 55f, 4f, lookX = -0.4f)
    smile(33f, 61f, 3f)
    // Yanak
    blush(38f, 60f, 2f)
}

// Kaplumbağa: kabuğunun üstünde iki kitap
private fun StickerBuilder.tortoise() {
    // Ayaklar
    oval(28f, 66f, 40f, 78f, StickerColors.greenLight)
    oval(58f, 66f, 70f, 78f, StickerColors.greenLight)
    // Baş
    circle(78f, 60f, 9f, StickerColors.greenLight)
    // Kabuk (yarım kubbe)
    blob(StickerColors.green, 20f, 70f, 20f, 38f, 49f, 38f, 78f, 38f, 78f, 70f)
    // Kabuğun desenleri
    circle(40f, 56f, 5f, StickerColors.greenDark, outlined = false)
    circle(56f, 54f, 5f, StickerColors.greenDark, outlined = false)
    circle(48f, 64f, 4f, StickerColors.greenDark, outlined = false)
    // Alttaki kitap
    rect(32f, 30f, 66f, 39f, 2f, StickerColors.bookBlue)
    // Üstteki kitap
    rect(36f, 22f, 62f, 30f, 2f, StickerColors.bookYellow)
    // Sayfa çizgileri
    line(34f, 34.5f, 64f, 34.5f, 1.4f, StickerColors.paper, outlined = false)
    line(38f, 26f, 60f, 26f, 1.4f, StickerColors.paper, outlined = false)
    // Göz ve gülümseme
    eye(80f, 58f, 3.5f, lookX = 0.3f)
    smile(80f, 64f, 2.5f)
}

// Anka Kuşu: alevden kanatlar
private fun StickerBuilder.phoenix() {
    // Sol kanat (dış kırmızı, iç turuncu)
    blob(StickerColors.flameRed, 44f, 56f, 20f, 58f, 14f, 30f, 30f, 40f, 34f, 26f, 42f, 34f, 44f, 44f)
    blob(StickerColors.flameOrange, 44f, 56f, 28f, 54f, 24f, 40f, 34f, 46f, 38f, 36f, 43f, 40f, 44f, 48f, outlined = false)
    // Sağ kanat
    blob(StickerColors.flameRed, 56f, 56f, 80f, 58f, 86f, 30f, 70f, 40f, 66f, 26f, 58f, 34f, 56f, 44f)
    blob(StickerColors.flameOrange, 56f, 56f, 72f, 54f, 76f, 40f, 66f, 46f, 62f, 36f, 57f, 40f, 56f, 48f, outlined = false)
    // Kuyruk alevi
    blob(StickerColors.flameOrange, 44f, 66f, 40f, 84f, 50f, 88f, 60f, 84f, 56f, 66f)
    // Gövde
    circle(50f, 58f, 12f, StickerColors.flameYellow)
    // Baş
    circle(50f, 40f, 9f, StickerColors.flameYellow)
    // Tepe alevi
    blob(StickerColors.flameRed, 46f, 32f, 44f, 22f, 50f, 18f, 52f, 26f, 54f, 32f)
    // Gaga
    poly(StickerColors.flameOrange, 48f, 43f, 52f, 43f, 50f, 47f, outlined = false)
    // Gözler
    eye(46f, 39f, 2.6f)
    eye(54f, 39f, 2.6f)
}

// Baykuş: yuvarlak gözlüklü
private fun StickerBuilder.owl() {
    // Kulak tüyleri
    poly(StickerColors.brown, 30f, 34f, 34f, 20f, 42f, 30f)
    poly(StickerColors.brown, 70f, 34f, 66f, 20f, 58f, 30f)
    // Gövde
    oval(28f, 24f, 72f, 82f, StickerColors.brown)
    // Göğüs
    oval(38f, 50f, 62f, 78f, StickerColors.cream, outlined = false)
    // Göğüs tüyleri
    curve(44f, 60f, 47f, 63f, 50f, 60f, 1.4f, StickerColors.brownLight)
    curve(50f, 60f, 53f, 63f, 56f, 60f, 1.4f, StickerColors.brownLight)
    curve(47f, 67f, 50f, 70f, 53f, 67f, 1.4f, StickerColors.brownLight)
    // Gözler
    eye(41f, 41f, 6.5f)
    eye(59f, 41f, 6.5f)
    // Gözlük çerçeveleri ve köprü
    pieces += ring(41f, 41f, 8.5f, 2.2f)
    pieces += ring(59f, 41f, 8.5f, 2.2f)
    line(49.5f, 40f, 50.5f, 40f, 2.2f, StickerColors.ink, outlined = false)
    // Gaga
    poly(StickerColors.flameOrange, 47f, 48f, 53f, 48f, 50f, 54f, outlined = false)
    // Ayaklar
    line(44f, 82f, 44f, 86f, 2.4f, StickerColors.flameOrange)
    line(56f, 82f, 56f, 86f, 2.4f, StickerColors.flameOrange)
}

// Halka (gözlük çerçevesi gibi): sadece kenar çizgisi
private fun StickerBuilder.ring(cx: Float, cy: Float, r: Float, width: Float): StickerPiece =
    // Daire yolu, çizgi olarak
    StickerPiece(
        // Şekil
        path = Path().apply { addOval(Rect(center = Offset(cx * scale, cy * scale), radius = r * scale)) },
        // Mürekkep rengi
        color = StickerColors.ink,
        // Çizgi
        stroke = width * scale,
        // Kenarsız
        outlined = false
    )

// Tan Kuşu: doğan güneşin önünde küçük bir kuş
private fun StickerBuilder.dawnBird() {
    // Güneş ışınları
    for (i in 0 until 7) {
        // Açı (üst yarım daire)
        val a = Math.toRadians(180.0 + 15.0 + i * 25.0)
        // Işın
        line(50f + 24f * cos(a).toFloat(), 64f + 24f * sin(a).toFloat(), 50f + 32f * cos(a).toFloat(), 64f + 32f * sin(a).toFloat(), 3f, StickerColors.flameYellow)
    }
    // Güneş
    circle(50f, 64f, 20f, StickerColors.flameYellow)
    // Kuşun kuyruğu
    poly(StickerColors.blue, 34f, 62f, 24f, 56f, 26f, 66f)
    // Kuşun gövdesi
    circle(44f, 62f, 13f, StickerColors.blue)
    // Kanat
    oval(36f, 60f, 50f, 70f, StickerColors.blueLight, outlined = false)
    // Gaga
    poly(StickerColors.flameOrange, 56f, 58f, 63f, 60f, 56f, 63f)
    // Göz
    eye(49f, 57f, 3f, lookX = 0.5f)
    // Yanak
    blush(51f, 63f, 2f)
}

// Dalgıç: maske, şnorkel ve kabarcıklar
private fun StickerBuilder.diver() {
    // Kabarcıklar
    circle(80f, 24f, 4f, StickerColors.blueLight)
    circle(74f, 14f, 2.6f, StickerColors.blueLight)
    circle(84f, 36f, 2.4f, StickerColors.blueLight)
    // Şnorkel borusu
    line(70f, 58f, 70f, 28f, 4.5f, StickerColors.flameOrange)
    // Yüz
    circle(48f, 56f, 22f, StickerColors.skin)
    // Maske bandı
    rect(25f, 44f, 72f, 50f, 3f, StickerColors.blue, outlined = false)
    // Maske camı
    rect(32f, 40f, 64f, 56f, 6f, StickerColors.blue)
    rect(35f, 43f, 61f, 53f, 4f, StickerColors.glass, outlined = false)
    // Gözler camın arkasında
    eye(43f, 48f, 3f)
    eye(54f, 48f, 3f)
    // Şnorkelin ağızlığı
    rect(56f, 62f, 72f, 67f, 2.5f, StickerColors.flameOrange, outlined = false)
    // Yanaklar
    blush(34f, 62f, 3f)
}

// Ateşböceği: parlayan kuyruk
private fun StickerBuilder.firefly() {
    // Kuyruğun ışığı (geniş, yumuşak)
    circle(64f, 64f, 16f, StickerColors.glow, outlined = false)
    // Kanatlar
    oval(30f, 26f, 50f, 46f, StickerColors.blueLight)
    oval(44f, 22f, 62f, 42f, StickerColors.blueLight)
    // Parlayan kuyruk
    circle(64f, 64f, 11f, StickerColors.flameYellow)
    // Gövde
    oval(32f, 42f, 60f, 64f, StickerColors.purpleDark)
    // Baş
    circle(32f, 46f, 10f, StickerColors.purpleDark)
    // Antenler
    curve(28f, 37f, 22f, 26f, 18f, 26f, 2f, StickerColors.purpleDark, outlined = true)
    curve(34f, 36f, 34f, 26f, 30f, 22f, 2f, StickerColors.purpleDark, outlined = true)
    // Gözler
    eye(28f, 45f, 3f, lookX = -0.3f)
    eye(36f, 45f, 3f, lookX = -0.3f)
    // Küçük ışıltılar
    sparkle(80f, 50f, 4f, StickerColors.flameYellow)
    sparkle(76f, 80f, 3f, StickerColors.flameYellow)
}

// Örümcek: ağın ortasında sevimli bir örümcek
private fun StickerBuilder.spider() {
    // Ağın ipleri (merkezden dışa)
    for (i in 0 until 8) {
        // Açı
        val a = Math.toRadians(i * 45.0 + 22.5)
        // İp
        line(50f, 50f, 50f + 34f * cos(a).toFloat(), 50f + 34f * sin(a).toFloat(), 1.4f, StickerColors.web)
    }
    // Ağın halkaları (sekizgen)
    for (r in listOf(14f, 24f, 33f)) {
        // Köşeler
        val xy = FloatArray(16)
        // Her köşe
        for (i in 0 until 8) {
            // Açı
            val a = Math.toRadians(i * 45.0 + 22.5)
            // Köşe
            xy[i * 2] = 50f + r * cos(a).toFloat()
            xy[i * 2 + 1] = 50f + r * sin(a).toFloat()
        }
        // Halka çizgisi
        pieces += StickerPiece(
            // Kapalı çokgen yolu
            path = Path().apply {
                // İlk köşe
                moveTo(xy[0] * scale, xy[1] * scale)
                // Diğerleri
                for (i in 1 until 8) lineTo(xy[i * 2] * scale, xy[i * 2 + 1] * scale)
                // Kapat
                close()
            },
            // İp rengi
            color = StickerColors.web,
            // İnce çizgi
            stroke = 1.4f * scale
        )
    }
    // Bacaklar
    for (side in listOf(-1f, 1f)) for (k in 0 until 4) {
        // Yükseklik
        val y = 52f + k * 4f
        // Bacak
        curve(50f, y, 50f + side * 14f, y - 10f + k * 2f, 50f + side * 20f, y + 4f, 2.4f, StickerColors.purpleDark, outlined = true)
    }
    // Gövde
    circle(50f, 58f, 11f, StickerColors.purple)
    // Baş
    circle(50f, 46f, 9f, StickerColors.purple)
    // İp (yukarıdan sarkan)
    line(50f, 37f, 50f, 16f, 1.4f, StickerColors.web)
    // Gözler
    eye(46.5f, 45f, 3.2f)
    eye(53.5f, 45f, 3.2f)
    // Gülümseme
    smile(50f, 50f, 2.5f)
}

// Çınar: kalın gövdeli, geniş tepeli yaşlı ağaç
private fun StickerBuilder.planeTree() {
    // Kökler
    poly(StickerColors.brown, 36f, 84f, 44f, 70f, 56f, 70f, 64f, 84f)
    // Gövde
    rect(42f, 52f, 58f, 82f, 4f, StickerColors.brown)
    // Gövdedeki kovuk
    oval(46f, 64f, 52f, 72f, StickerColors.brownDark, outlined = false)
    // Tepe (üst üste yapraklı daireler)
    circle(34f, 44f, 15f, StickerColors.greenDark)
    circle(66f, 44f, 15f, StickerColors.greenDark)
    circle(50f, 30f, 18f, StickerColors.green)
    circle(42f, 46f, 13f, StickerColors.green)
    circle(58f, 46f, 13f, StickerColors.green)
    // Yaprak parıltıları
    circle(44f, 26f, 3f, StickerColors.greenLight, outlined = false)
    circle(62f, 40f, 2.5f, StickerColors.greenLight, outlined = false)
    // Bilge yüz: huzurlu kapalı gözler ve gülümseme
    closedEye(46f, 58f, 2.5f)
    closedEye(54f, 58f, 2.5f)
    smile(50f, 62f, 2.5f)
}

// Ayı: gece şapkalı, uykulu
private fun StickerBuilder.bear() {
    // Kulaklar
    circle(32f, 40f, 8f, StickerColors.brown)
    circle(68f, 40f, 8f, StickerColors.brown)
    // Baş
    circle(50f, 56f, 22f, StickerColors.brown)
    // Ağız çevresi
    oval(40f, 58f, 60f, 72f, StickerColors.brownLight, outlined = false)
    // Burun
    oval(46.5f, 59f, 53.5f, 63.5f, StickerColors.ink, outlined = false)
    // Uykulu gözler
    closedEye(41f, 53f, 3.5f)
    closedEye(59f, 53f, 3.5f)
    // Gece şapkası
    blob(StickerColors.purple, 30f, 40f, 40f, 20f, 70f, 16f, 66f, 30f, 70f, 40f)
    // Şapka bandı
    rect(28f, 37f, 72f, 43f, 3f, StickerColors.paper)
    // Ponpon
    circle(72f, 16f, 5f, StickerColors.paper)
    // Uyku harfleri yerine küçük yıldız
    sparkle(80f, 34f, 4f, StickerColors.flameYellow)
}

// Pi: π işaretli turta
private fun StickerBuilder.pie() {
    // Tabak
    oval(16f, 56f, 84f, 78f, StickerColors.paper)
    // Turtanın yan yüzü
    blob(StickerColors.crust, 22f, 52f, 22f, 74f, 50f, 74f, 78f, 74f, 78f, 52f)
    // Turtanın üstü
    oval(22f, 38f, 78f, 62f, StickerColors.filling)
    // Kenar hamuru
    pieces += StickerPiece(
        // Elips yolu
        path = Path().apply { addOval(Rect(Offset(22f * scale, 38f * scale), Offset(78f * scale, 62f * scale))) },
        // Hamur rengi
        color = StickerColors.crust,
        // Kalın çizgi
        stroke = 4f * scale,
        // Kenarsız
        outlined = false
    )
    // π: üst çizgi ve iki ayak
    line(40f, 46f, 60f, 46f, 3f, StickerColors.paper, outlined = false)
    line(45f, 46f, 44f, 56f, 3f, StickerColors.paper, outlined = false)
    curve(55f, 46f, 54f, 56f, 59f, 56f, 3f, StickerColors.paper)
    // Buhar
    curve(36f, 32f, 32f, 26f, 36f, 20f, 2f, StickerColors.web)
    curve(64f, 32f, 60f, 26f, 64f, 20f, 2f, StickerColors.web)
}

// Yılbaşı Kuşu: parti şapkası ve konfeti
private fun StickerBuilder.newYearBird() {
    // Konfetiler
    rect(18f, 30f, 24f, 34f, 1f, StickerColors.confettiA)
    rect(76f, 26f, 82f, 30f, 1f, StickerColors.confettiB)
    rect(80f, 62f, 85f, 66f, 1f, StickerColors.confettiC)
    rect(16f, 68f, 21f, 72f, 1f, StickerColors.pink)
    sparkle(26f, 18f, 4f, StickerColors.confettiB)
    // Gövde
    circle(50f, 62f, 18f, StickerColors.teal)
    // Kanat
    oval(34f, 60f, 50f, 72f, StickerColors.blueLight, outlined = false)
    // Parti şapkası
    poly(StickerColors.pink, 40f, 46f, 52f, 18f, 62f, 46f)
    // Şapkanın çizgileri
    line(44f, 38f, 58f, 38f, 2f, StickerColors.flameYellow, outlined = false)
    line(47f, 30f, 55f, 30f, 2f, StickerColors.flameYellow, outlined = false)
    // Ponpon
    circle(52f, 17f, 4f, StickerColors.flameYellow)
    // Gaga
    poly(StickerColors.flameOrange, 66f, 58f, 74f, 61f, 66f, 64f)
    // Göz
    eye(58f, 56f, 3.5f, lookX = 0.4f)
    // Yanak
    blush(60f, 64f, 2.2f)
}

// Sabır Taşı: üstünde kum saati olan huzurlu bir taş
private fun StickerBuilder.patienceStone() {
    // Taş
    blob(StickerColors.stone, 18f, 72f, 18f, 52f, 50f, 52f, 82f, 52f, 82f, 72f, 82f, 84f, 50f, 84f, 18f, 84f, 18f, 72f)
    // Taşın parıltısı
    oval(28f, 58f, 40f, 63f, StickerColors.stoneLight, outlined = false)
    // Kum saatinin camı (üst ve alt üçgen)
    poly(StickerColors.glass, 38f, 22f, 62f, 22f, 50f, 36f)
    poly(StickerColors.glass, 50f, 36f, 62f, 50f, 38f, 50f)
    // Kum (altta)
    poly(StickerColors.sand, 50f, 40f, 58f, 50f, 42f, 50f, outlined = false)
    // Kum (üstte kalan)
    poly(StickerColors.sand, 44f, 26f, 56f, 26f, 50f, 32f, outlined = false)
    // Ahşap üst ve alt tahtalar
    rect(34f, 18f, 66f, 23f, 2f, StickerColors.brown)
    rect(34f, 49f, 66f, 54f, 2f, StickerColors.brown)
    // Huzurlu yüz
    closedEye(40f, 68f, 3f)
    closedEye(60f, 68f, 3f)
    smile(50f, 73f, 3f)
    // Yanaklar
    blush(33f, 73f, 2.6f)
    blush(67f, 73f, 2.6f)
}

// Şekillerin tanımlandığı kutunun boyu
internal const val UNIT_BOX = 100f

// Beyaz kenarın kalınlığı (birim)
private const val BORDER_UNITS = 3.6f
