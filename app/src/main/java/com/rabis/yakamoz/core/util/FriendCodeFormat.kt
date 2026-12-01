package com.rabis.yakamoz.core.util

import com.rabis.yakamoz.domain.usecase.GenerateFriendCodeUseCase

// Arkadaşlık kodunu ekranda okunması kolay olsun diye ortasından tireyle böler: "ABCDEF" -> "ABC-DEF".
// Firestore'a her zaman tiresiz kaydedilir, tire sadece gösterim içindir.
fun formatFriendCodeForDisplay(code: String): String =
    // Beklenen uzunluktaysa ortadan böl, değilse olduğu gibi göster
    if (code.length == GenerateFriendCodeUseCase.CODE_LENGTH) {
        // Kodun ilk yarısı
        val half = code.length / 2
        // İki yarıyı tireyle birleştir
        "${code.substring(0, half)}-${code.substring(half)}"
    } else {
        // Beklenmeyen uzunluk: dokunma
        code
    }
