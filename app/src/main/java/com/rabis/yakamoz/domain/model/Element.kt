package com.rabis.yakamoz.domain.model

// Kullanıcının kimliği olan dört element. Profil oluşturulurken seçilir ve kilitlenir.
// Firestore'a bu adlarla (ör. "FIRE") yazılır, o yüzden adlar değiştirilmemeli.
// Görünüm teması (AppTheme) bundan bağımsızdır.
enum class Element {
    // Ateş
    FIRE,

    // Su
    WATER,

    // Toprak
    EARTH,

    // Hava
    AIR
}
