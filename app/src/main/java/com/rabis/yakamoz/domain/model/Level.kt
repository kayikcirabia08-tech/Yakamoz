package com.rabis.yakamoz.domain.model

// Kullanıcının seviyesi. Toplam puandan hesaplanır, Firestore'a ayrıca yazılmaz.
// Eşikler sadece burada tanımlıdır (CLAUDE.md'de de yazılıdır). Her elementin seviye adları ekranda strings.xml'den gelir.
enum class Level(
    // Seviye numarası (1-5)
    val number: Int,
    // Bu seviyeye ulaşmak için gereken toplam puan
    val minPoints: Long
) {
    // 1. seviye: başlangıç
    ONE(1, 0L),
    // 2. seviye
    TWO(2, 300L),
    // 3. seviye
    THREE(3, 900L),
    // 4. seviye: element değiştirme hakkı açılır
    FOUR(4, 2_400L),
    // 5. seviye: en yüksek
    FIVE(5, 6_000L);

    // Bir sonraki seviye (en yüksekteyse null)
    val next: Level?
        // Sıradaki değer
        get() = entries.getOrNull(ordinal + 1)

    // Sınıfa ait yardımcılar
    companion object {
        // Element değiştirme hakkının açıldığı seviye
        val ELEMENT_CHANGE = FOUR

        // Toplam puana göre seviyeyi bulur
        fun fromPoints(points: Long): Level =
            // Eşiği geçilen en yüksek seviye
            entries.last { points >= it.minPoints }
    }
}

// Seviye ilerlemesi: o anki seviye, bir sonrakine kalan puan ve çubuğun doluluğu
data class LevelProgress(
    // O anki seviye
    val level: Level,
    // Bir sonraki seviyeye kalan puan (en yüksek seviyedeyse null)
    val pointsToNext: Long?,
    // Bu seviyedeki ilerleme (0-1, en yüksek seviyede 1)
    val fraction: Float
) {
    // Sınıfa ait yardımcılar
    companion object {
        // Toplam puandan ilerlemeyi hesaplar
        fun fromPoints(points: Long): LevelProgress {
            // O anki seviye
            val level = Level.fromPoints(points)
            // Sıradaki seviye, yoksa en yüksekte
            val next = level.next ?: return LevelProgress(level, pointsToNext = null, fraction = 1f)
            // Bu seviyenin puan aralığı
            val span = next.minPoints - level.minPoints
            // Bu seviyede kazanılan puan
            val earned = points - level.minPoints
            // İlerlemeyi döndür
            return LevelProgress(level, pointsToNext = next.minPoints - points, fraction = earned.toFloat() / span)
        }
    }
}
