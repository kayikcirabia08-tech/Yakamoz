package com.rabis.yakamoz.core.scene

import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

// Sahnelerin ve kutlama efektinin ortak, nesne üretmeyen yardımcıları.
// Buradaki fonksiyonlar her karede çağrılır, bu yüzden hiçbiri yeni nesne oluşturmaz.

// Tam tur (2π)
internal const val TWO_PI = (2 * PI).toFloat()

// Bir sayının ondalık kısmı (0..1). Ekrandan çıkan parçacığı öbür kenardan geri sokmak için kullanılır.
internal fun fract(value: Float): Float =
    // Sayıdan aşağı yuvarlanmış halini çıkar
    value - floor(value)

// 0 ile 1 arasında yavaşça gidip gelen dalga
internal fun wave01(
    // Geçen süre (saniye)
    time: Float,
    // Bir tam gidip gelmenin süresi (saniye)
    periodSeconds: Float,
    // Başlangıç açısı (aynı anda hareket etmesinler diye her nesneye farklı verilir)
    phase: Float = 0f
): Float =
    // Sinüsü -1..1 aralığından 0..1 aralığına taşı
    HALF + HALF * sin(time * TWO_PI / periodSeconds + phase)

// Kenarda yumuşak sönme: değer 0'a veya 1'e yaklaştıkça 0'a iner, ortada 1 olur
internal fun edgeFade(
    // 0..1 arası konum
    position: Float,
    // Sönmenin başladığı bölgenin genişliği (0..1)
    width: Float
): Float =
    // İki kenara olan uzaklığın küçüğü, en fazla 1
    minOf(position / width, (1f - position) / width, 1f).coerceAtLeast(0f)

// Bir tam sayıdan (ör. olay sırası) her seferinde aynı çıkan, 0..1 arası "rastgele görünen" değer üretir.
// Random nesnesi oluşturmadığı için her karede güvenle çağrılabilir.
internal fun hash01(
    // Kaynak sayı (ör. kaçıncı kayan yıldız olduğu)
    value: Int,
    // Aynı kaynaktan farklı değerler almak için ek sayı
    salt: Int
): Float {
    // İki sayıyı büyük asal sayılarla karıştır
    var h = value * HASH_PRIME_A + salt * HASH_PRIME_B
    // Bitleri karıştır
    h = (h xor (h ushr HASH_SHIFT_A)) * HASH_PRIME_C
    // Bir kez daha karıştır
    h = h xor (h ushr HASH_SHIFT_B)
    // İşaret bitini at ve 0..1 aralığına çevir
    return (h and Int.MAX_VALUE) / Int.MAX_VALUE.toFloat()
}

// Sahnelerdeki tek bir parçacığın (köz, ışık, toz, yıldız) sabit özellikleri.
// Konumlar ekranın genişlik/yüksekliğine oranla (0..1) tutulur, boyutlar dp cinsindendir.
internal class SceneParticle(
    // Başlangıç yatay konumu (0 sol kenar, 1 sağ kenar)
    val x: Float,
    // Başlangıç dikey konumu (0 üst kenar, 1 alt kenar)
    val y: Float,
    // Yarıçap (dp)
    val radiusDp: Float,
    // Saniyede ekranın ne kadarı kadar yol aldığı
    val speed: Float,
    // Sağa sola salınma genişliği (ekran genişliğine oranla)
    val sway: Float,
    // Salınma hızı (radyan/saniye)
    val swaySpeed: Float,
    // Bir parlayıp sönme döngüsünün süresi (saniye)
    val twinklePeriod: Float,
    // Parçacıklar aynı anda hareket etmesin diye başlangıç açısı
    val phase: Float,
    // Ulaşabileceği en yüksek saydamlık
    val maxAlpha: Float,
    // Renk ve davranış çeşitliliği için 0..1 arası değer (ör. 0.7'den büyükse ikinci renk)
    val variant: Float
)

// Parçacıkları sabit bir tohumla bir kez üretir. Tohum sabit olduğu için desen her açılışta aynıdır.
internal fun createParticles(
    // Parçacık sayısı
    count: Int,
    // Rastgele sayı tohumu
    seed: Int,
    // En küçük yarıçap (dp)
    minRadiusDp: Float,
    // En büyük yarıçap (dp)
    maxRadiusDp: Float,
    // Ekranı baştan sona en hızlı geçme süresi (saniye)
    minTravelSeconds: Float,
    // Ekranı baştan sona en yavaş geçme süresi (saniye)
    maxTravelSeconds: Float,
    // En yüksek saydamlığın alt sınırı
    minAlpha: Float,
    // En yüksek saydamlığın üst sınırı
    maxAlpha: Float,
    // En kısa parlama döngüsü (saniye)
    minTwinkleSeconds: Float = DEFAULT_MIN_TWINKLE_SECONDS,
    // En uzun parlama döngüsü (saniye)
    maxTwinkleSeconds: Float = DEFAULT_MAX_TWINKLE_SECONDS
): Array<SceneParticle> {
    // Sabit tohumlu rastgele sayı üreteci (sadece bir kez, sahne ilk açılırken çalışır)
    val random = Random(seed)
    // İki sınır arasında rastgele değer üreten küçük yardımcı
    fun between(min: Float, max: Float): Float = min + random.nextFloat() * (max - min)
    // İstenen sayıda parçacık üret
    return Array(count) {
        // Tek bir parçacığın değerleri
        SceneParticle(
            // Ekranın herhangi bir yerinde başla
            x = random.nextFloat(),
            // Ekranın herhangi bir yüksekliğinde başla
            y = random.nextFloat(),
            // Yarıçap
            radiusDp = between(minRadiusDp, maxRadiusDp),
            // Hız: ekranı geçme süresinin tersi
            speed = 1f / between(minTravelSeconds, maxTravelSeconds),
            // Salınma genişliği
            sway = between(MIN_SWAY, MAX_SWAY),
            // Salınma hızı
            swaySpeed = between(MIN_SWAY_SPEED, MAX_SWAY_SPEED),
            // Parlama döngüsü
            twinklePeriod = between(minTwinkleSeconds, maxTwinkleSeconds),
            // Başlangıç açısı
            phase = random.nextFloat() * TWO_PI,
            // En yüksek saydamlık
            maxAlpha = between(minAlpha, maxAlpha),
            // Çeşitlilik değeri
            variant = random.nextFloat()
        )
    }
}

// Sinüsü 0..1 aralığına taşımak için kullanılan yarım
private const val HALF = 0.5f

// Karıştırma için kullanılan büyük asal sayılar ve kaydırma miktarları
private const val HASH_PRIME_A = 374_761_393
private const val HASH_PRIME_B = 668_265_263
private const val HASH_PRIME_C = 1_274_126_177
private const val HASH_SHIFT_A = 13
private const val HASH_SHIFT_B = 16

// Salınma genişliğinin alt ve üst sınırı (ekran genişliğine oranla)
private const val MIN_SWAY = 0.01f
private const val MAX_SWAY = 0.03f

// Salınma hızının alt ve üst sınırı (radyan/saniye)
private const val MIN_SWAY_SPEED = 0.2f
private const val MAX_SWAY_SPEED = 0.6f

// Varsayılan parlama döngüsü sınırları (saniye)
private const val DEFAULT_MIN_TWINKLE_SECONDS = 3f
private const val DEFAULT_MAX_TWINKLE_SECONDS = 7f
