package com.rabis.yakamoz.domain.model

// Oturum açmış kullanıcının profilinin o anki durumu
sealed interface ProfileState {

    // Profil henüz okunuyor (veya sadece önbellekten "yok" cevabı geldi, sunucu bekleniyor)
    data object Loading : ProfileState

    // Sunucu profilin olmadığını doğruladı: profil oluşturma ekranı gösterilmeli
    data object Missing : ProfileState

    // Profil var
    data class Ready(
        // Kullanıcının profili
        val profile: UserProfile
    ) : ProfileState

    // Profil okunamadı (izin reddi, bozuk veri vb.). Tekrar denenebilir.
    data object Error : ProfileState
}
