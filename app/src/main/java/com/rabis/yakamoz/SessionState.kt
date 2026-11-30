package com.rabis.yakamoz

// Uygulamanın oturum durumu. Hangi ekranların (giriş mi, ana ekran mı) gösterileceğine bu karar verir.
sealed interface SessionState {

    // Firebase oturum bilgisini henüz bildirmedi (açılışta birkaç milisaniye)
    data object Loading : SessionState

    // Oturum yok, giriş ve kayıt ekranları gösterilir
    data object SignedOut : SessionState

    // Oturum açık, ana ekran gösterilir
    data object SignedIn : SessionState
}
