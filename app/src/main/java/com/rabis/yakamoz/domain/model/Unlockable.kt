package com.rabis.yakamoz.domain.model

// Puanla açılan bir seçenek (avatar aksesuarı, masa eşyası veya oda eşyası).
// Puan harcanmaz: kullanıcının toplam puanı eşiğe ulaşınca seçenek kalıcı olarak açılır.
// Eşikler firestore.rules içindeki listelerle birebir aynı tutulmalıdır.
interface Unlockable {
    // Açılması için gereken toplam puan (0 ise baştan açık)
    val cost: Long

    // "Yok" seçeneği mi (yuvayı boş bırakır)
    val isEmpty: Boolean

    // Firestore'a yazılan ad (enum adı)
    val name: String
}

// Seçenek bu puanla açık mı
fun Unlockable.isUnlocked(points: Long): Boolean = cost <= points

// Bir yuvanın kendiliğinden gösterilecek seçeneği: açık olan en ucuz gerçek eşya, hiçbiri açık değilse boş seçenek.
// Kullanıcı henüz kaydetmediyse kullanılır, böylece eşik geçilince eşya kendiliğinden belirir.
fun <T : Unlockable> autoPick(options: List<T>, points: Long): T =
    // Açık gerçek eşyaların en ucuzu
    options.filter { !it.isEmpty && it.isUnlocked(points) }.minByOrNull { it.cost }
        // Yoksa boş seçenek (her boş seçenekli yuvada vardır)
        ?: options.first { it.isEmpty }

// Kayıtlı seçimi puana göre çözer: seçim yoksa veya kilitliyse yuvanın kendiliğinden seçeneği kullanılır
fun <T : Unlockable> resolveChoice(saved: T?, options: List<T>, points: Long): T =
    // Kayıtlı ve açık seçim, yoksa kendiliğinden seçenek
    saved?.takeIf { it.isUnlocked(points) } ?: autoPick(options, points)
