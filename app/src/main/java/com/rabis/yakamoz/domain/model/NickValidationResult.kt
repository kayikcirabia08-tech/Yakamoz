package com.rabis.yakamoz.domain.model

// Takma ad (nick) alanının kontrol sonucu
enum class NickValidationResult {
    // Takma ad kullanılabilir
    VALID,

    // Alan boş bırakılmış
    EMPTY,

    // 3 karakterden kısa
    TOO_SHORT,

    // 20 karakterden uzun
    TOO_LONG,

    // İzin verilmeyen karakter içeriyor
    INVALID_CHARACTERS
}
