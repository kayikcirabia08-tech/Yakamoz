package com.rabis.yakamoz.domain.usecase

import com.rabis.yakamoz.domain.model.FocusPresence
import com.rabis.yakamoz.domain.model.FocusSpan
import com.rabis.yakamoz.domain.model.SharedRoomLimits

// Ateşböceği unvanının "aynı anda" kuralları. firestore.rules içindeki validFirefly ile aynı hesabı yapar.
// İki odak en az 15 dakika üst üste gelmelidir. Ortak odadaki üyenin odağı şu an sürüyorsa aralığı
// başlangıcından şimdiye (en fazla planlanan bitişe) kadardır; bittiyse profilindeki son puanlı odaktır.
object FireflyRules {

    // Bir dakikanın milisaniyesi
    private const val MINUTE_MILLIS = 60_000L

    // Üyenin karşılaştırılacak odak aralığı: sürüyorsa şu anki, değilse son puanlı odak (ikisi de yoksa null)
    fun partnerSpan(
        // Üyenin şu anki odağı (profildeki çalışıyor alanları)
        current: FocusPresence?,
        // Üyenin son puanlı odağı
        last: FocusSpan?,
        // Şu an
        nowMillis: Long
    ): FocusSpan? {
        // Şu an süren bir odak varsa (kural da önce buna bakar)
        if (current != null) {
            // Planlanan bitiş
            val plannedEnd = current.startedAtMillis + current.plannedMinutes * MINUTE_MILLIS
            // Aralık: başlangıçtan şimdiye veya planlanan bitişe (hangisi önceyse)
            return FocusSpan(startMillis = current.startedAtMillis, endMillis = minOf(nowMillis, plannedEnd))
        }
        // Yoksa son puanlı odak
        return last
    }

    // İki aralığın üst üste geldiği süre (milisaniye, örtüşmüyorsa 0)
    fun overlapMillis(a: FocusSpan, b: FocusSpan): Long =
        // Bitişlerin küçüğü eksi başlangıçların büyüğü
        (minOf(a.endMillis, b.endMillis) - maxOf(a.startMillis, b.startMillis)).coerceAtLeast(0L)

    // Uygulamanın Ateşböceği'ni önermesi için yeterli mi (kuraldaki 15 dakikayı saat farkına rağmen geçsin diye 16 dakika)
    fun isSafeOverlap(mine: FocusSpan, partner: FocusSpan): Boolean =
        // En az 16 dakika
        overlapMillis(mine, partner) >= SharedRoomLimits.FIREFLY_OVERLAP_SAFE_MINUTES * MINUTE_MILLIS
}
