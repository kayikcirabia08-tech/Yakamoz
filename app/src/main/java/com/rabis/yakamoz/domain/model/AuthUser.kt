package com.rabis.yakamoz.domain.model

// Giriş yapmış kullanıcının uygulama içindeki temsili.
// Firebase'in FirebaseUser sınıfını bilmez, data katmanı onu bu modele çevirir.
data class AuthUser(
    // Kullanıcının Firebase'deki benzersiz kimliği
    val uid: String,
    // Kullanıcının e-posta adresi (bazı giriş yöntemlerinde boş olabilir)
    val email: String?,
    // Kullanıcı e-postasındaki doğrulama bağlantısına tıkladı mı
    val isEmailVerified: Boolean
)
