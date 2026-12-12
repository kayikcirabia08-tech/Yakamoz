package com.rabis.yakamoz.domain.model

// Unvanın nadirliği (çıkartmanın çerçevesi buna göre çizilir)
enum class TitleRarity {
    // Sıradan: sade kenar
    COMMON,

    // Nadir: kenarda ince parıltı
    RARE,

    // Efsanevi: yavaşça dönen ışıltılı hale
    LEGENDARY
}

// Davranışla kazanılan unvanlar. Firestore'a adıyla yazılır.
// Liste ve şartlar firestore.rules içindeki titleIds() ve validTitles ile birebir aynı tutulmalıdır.
enum class Title(
    // Nadirlik
    val rarity: TitleRarity,
    // Gizli mi (kazanılana kadar "???" görünür)
    val hidden: Boolean = false
) {
    // İlk Kıvılcım: ilk puanlı odak seansı (başlangıç unvanı)
    FIRST_SPARK(TitleRarity.COMMON),

    // İlk Adım: ilk puanlı görev (başlangıç unvanı)
    FIRST_STEP(TitleRarity.COMMON),

    // Yol Arkadaşı: ilk arkadaş (başlangıç unvanı)
    COMPANION(TitleRarity.COMMON),

    // Isınma Turu: toplam 100 puan (başlangıç unvanı)
    WARM_UP(TitleRarity.COMMON),

    // Kararlı: 3 günlük seri (başlangıç unvanı)
    STEADY(TitleRarity.COMMON),

    // Karınca: 30 günlük seri
    ANT(TitleRarity.COMMON),

    // Kaplumbağa: 100 günlük seri
    TORTOISE(TitleRarity.LEGENDARY),

    // Anka Kuşu: en az 7 günlük seri bozulduktan sonra yeniden 30 günlük seri
    PHOENIX(TitleRarity.RARE),

    // Baykuş: 00:00-04:00 arası başlayan seanslarda toplam 20 saat odak
    OWL(TitleRarity.RARE),

    // Tan Kuşu: 05:00-08:00 arası başlayan seanslarda toplam 20 saat odak
    DAWN_BIRD(TitleRarity.RARE),

    // Dalgıç: bir oturumda arka arkaya 4 odak
    DIVER(TitleRarity.COMMON),

    // Ateşböceği: bir arkadaşla aynı anda 10 odak (ortak odalarla gelecek, şimdilik kazanılamaz)
    FIREFLY(TitleRarity.RARE),

    // Örümcek: 10 farklı kişiyle arkadaş olmak
    SPIDER(TitleRarity.COMMON),

    // Çınar: 1 yıllık hesap ve en az 100 farklı günde puan
    PLANE_TREE(TitleRarity.LEGENDARY),

    // Gizli - Ayı: 30 gün odak puanı almadan sonra geri dönmek (kış uykusundan uyanış)
    BEAR(TitleRarity.RARE, hidden = true),

    // Gizli - Pi: toplam puanın tam 314 olması
    PI(TitleRarity.RARE, hidden = true),

    // Gizli - Yılbaşı Kuşu: 1 Ocak 00:00-02:00 arasında puanlı bir odak bitirmek
    NEW_YEAR_BIRD(TitleRarity.LEGENDARY, hidden = true),

    // Gizli - Sabır Taşı: 10 kez 60 dakikalık odağı tamamlamak
    PATIENCE_STONE(TitleRarity.RARE, hidden = true)
}

// Unvan şartlarının sayıları (firestore.rules içindeki sayılarla aynı tutulmalı)
object TitleLimits {
    // Yol Arkadaşı için arkadaş sayısı
    const val COMPANION_FRIENDS = 1
    // Isınma Turu için toplam puan
    const val WARM_UP_POINTS = 100L
    // Kararlı için seri
    const val STEADY_STREAK = 3
    // Karınca için seri
    const val ANT_STREAK = 30
    // Kaplumbağa için seri
    const val TORTOISE_STREAK = 100
    // Anka Kuşu için yeni seri
    const val PHOENIX_STREAK = 30
    // Anka Kuşu için bozulan serinin en kısa uzunluğu
    const val PHOENIX_LOST_STREAK = 7
    // Baykuş ve Tan Kuşu için dakika (20 saat)
    const val TIME_OF_DAY_MINUTES = 1_200L
    // Baykuş saat aralığı (başlangıç dahil, bitiş hariç, Türkiye saati)
    const val NIGHT_FROM_HOUR = 0
    const val NIGHT_TO_HOUR = 4
    // Tan Kuşu saat aralığı
    const val DAWN_FROM_HOUR = 5
    const val DAWN_TO_HOUR = 8
    // Dalgıç için zincir uzunluğu
    const val DIVER_CHAIN = 4
    // Zincire sayılan odağın en kısa planlanan süresi (dakika)
    const val CHAIN_MIN_PLANNED_MINUTES = 25
    // İki odak arasındaki en uzun ara (dakika): mola en fazla 30 dakika, biraz da pay
    const val CHAIN_MAX_GAP_MINUTES = 40L
    // Örümcek için arkadaş sayısı
    const val SPIDER_FRIENDS = 10
    // Ateşböceği için aynı anda yapılan odak sayısı
    const val FIREFLY_SESSIONS = 10
    // Çınar için hesap yaşı (gün)
    const val PLANE_TREE_DAYS = 365L
    // Çınar için puan alınan gün sayısı
    const val PLANE_TREE_ACTIVE_DAYS = 100
    // Ayı için puansız gün sayısı
    const val BEAR_GAP_DAYS = 30L
    // Pi için toplam puan
    const val PI_POINTS = 314L
    // Sabır Taşı için tamamlanan uzun odak sayısı
    const val PATIENCE_SESSIONS = 10
    // Uzun odağın süresi (dakika)
    const val PATIENCE_MINUTES = 60
    // Vitrinde en fazla unvan
    const val MAX_SHOWCASE = 3
}

// Unvanlar için profilde tutulan sayaçlar. Sadece puan işlemlerinde güncellenir, kurallar her artışı doğrular.
data class TitleCounters(
    // En uzun seri
    val bestStreak: Int = 0,
    // En az 7 günlük bir seri bozulup yeniden başladı mı (Anka Kuşu)
    val streakComeback: Boolean = false,
    // 00:00-04:00 arası başlayan seanslardan kazanılan dakika
    val nightMinutes: Long = 0L,
    // 05:00-08:00 arası başlayan seanslardan kazanılan dakika
    val dawnMinutes: Long = 0L,
    // Arka arkaya tamamlanan odak sayısı
    val focusChain: Int = 0,
    // Zincirdeki son odağın bitişi (sunucu saati, milisaniye)
    val focusChainEndedAtMillis: Long? = null,
    // Tamamlanan 60 dakikalık odak sayısı
    val longSessions: Int = 0,
    // Puan kazanılan farklı gün sayısı
    val activeDays: Int = 0,
    // Son puan kazanılan gün
    val activeLastDay: Long? = null,
    // Arkadaş olunan farklı kişi sayısı (arkadaşlıktan çıkınca azalmaz)
    val friendCount: Int = 0,
    // Hiç puanlı görev tamamlandı mı (profilde lastTaskReward alanı var mı; İlk Adım)
    val hasTaskReward: Boolean = false,
    // Ortak odadaki bir üyeyle en az 15 dakika üst üste gelen puanlı odak sayısı (Ateşböceği)
    val fireflySessions: Int = 0
)

// Kullanıcının unvanları: kazanılanlar, aktif unvan ve vitrin
data class TitleState(
    // Kazanılan unvanlar (kazanılma sırasıyla)
    val earned: List<Title> = emptyList(),
    // Nick'in yanında görünen aktif unvan (yoksa null)
    val active: Title? = null,
    // Vitrinde gösterilen unvanlar (en fazla 3)
    val showcase: List<Title> = emptyList()
) {
    // Sınıfa ait yardımcılar
    companion object {
        // Hiç unvanı olmayan kullanıcı
        val None = TitleState()
    }
}
