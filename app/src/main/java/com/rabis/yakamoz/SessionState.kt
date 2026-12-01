package com.rabis.yakamoz

import com.rabis.yakamoz.domain.model.UserProfile

// Uygulamanın oturum durumu. Hangi ekranların gösterileceğine bu karar verir.
sealed interface SessionState {

    // Oturum veya profil bilgisi henüz gelmedi (açılışta kısa bir an)
    data object Loading : SessionState

    // Oturum yok: giriş ve kayıt ekranları gösterilir
    data object SignedOut : SessionState

    // Oturum var ama profil dokümanı yok: profil oluşturma ekranı gösterilir
    data object NeedsProfile : SessionState

    // Oturum var ama profil okunamadı: tekrar deneme ekranı gösterilir
    data object ProfileUnavailable : SessionState

    // Oturum ve profil hazır: ana ekran gösterilir
    data class Ready(
        // Kullanıcının profili
        val profile: UserProfile
    ) : SessionState
}
