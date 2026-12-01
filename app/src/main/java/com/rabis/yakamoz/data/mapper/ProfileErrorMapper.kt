package com.rabis.yakamoz.data.mapper

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException
import com.rabis.yakamoz.domain.model.ProfileError

// Firestore'dan gelen hatayı uygulamanın ProfileError türüne çevirir
fun Throwable.toProfileError(): ProfileError = when (this) {
    // İnternet yok
    is FirebaseNetworkException -> ProfileError.NETWORK
    // Firestore'a özel hatalar koda göre ayrılır
    is FirebaseFirestoreException -> when (code) {
        // Güvenlik kuralları reddetti
        FirebaseFirestoreException.Code.PERMISSION_DENIED -> ProfileError.PERMISSION_DENIED
        // Sunucuya ulaşılamadı (çevrimdışı)
        FirebaseFirestoreException.Code.UNAVAILABLE -> ProfileError.NETWORK
        // Sunucu zamanında cevap vermedi
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> ProfileError.NETWORK
        // Diğer Firestore hataları
        else -> ProfileError.UNKNOWN
    }
    // Tanımadığımız başka bir hata
    else -> ProfileError.UNKNOWN
}
