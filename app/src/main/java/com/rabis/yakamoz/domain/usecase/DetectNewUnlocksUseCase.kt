package com.rabis.yakamoz.domain.usecase

import com.rabis.yakamoz.domain.model.ALL_UNLOCKABLES
import com.rabis.yakamoz.domain.model.CustomizationSlot
import com.rabis.yakamoz.domain.model.Unlockable
import javax.inject.Inject

// Puan arttığında aradaki eşiklerde açılan eşyaları bulur. Yeni eşya kutlaması bunu kullanır.
// Örnek: puan 20'den 70'e çıkarsa masa lambası (30), gözlük (40) ve saksı çiçeği (60) açılmıştır.
// Puan sistemi gelince, telefonda saklanan "en son görülen puan" ile güncel puan arasında çağrılacak.
class DetectNewUnlocksUseCase @Inject constructor() {

    // Sınıf bir fonksiyon gibi çağrılabilsin diye "invoke" kullanılır
    operator fun invoke(
        // Daha önce görülen toplam puan
        previousPoints: Long,
        // Güncel toplam puan
        currentPoints: Long
    ): List<Pair<CustomizationSlot, Unlockable>> =
        // Puan artmadıysa yeni eşya yok, arttıysa eşiği aralığa düşen eşyalar (eşiğe göre sıralı)
        if (currentPoints <= previousPoints) emptyList()
        else ALL_UNLOCKABLES.filter { (_, item) -> item.cost in (previousPoints + 1)..currentPoints }
}
