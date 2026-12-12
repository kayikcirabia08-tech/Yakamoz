package com.rabis.yakamoz.feature.social

import androidx.annotation.StringRes
import com.rabis.yakamoz.domain.model.UserProfile

// Arkadaşlar ekranının durumu
data class FriendsUiState(
    // Arkadaşlık kayıtları henüz gelmedi
    val loading: Boolean = true,
    // Arkadaşlık kayıtları okunamadı
    val loadFailed: Boolean = false,
    // Gelen istekler
    val incoming: List<FriendEntry> = emptyList(),
    // Gönderilen ve henüz kabul edilmemiş istekler
    val outgoing: List<FriendEntry> = emptyList(),
    // Arkadaşlar (çalışanlar önce, sonra ada göre)
    val friends: List<FriendEntry> = emptyList(),
    // Kod alanına yazılan metin
    val code: String = "",
    // Kodla ekleme sürüyor
    val adding: Boolean = false,
    // Üzerinde işlem süren kişiler (butonlar bu sırada pasif)
    val busyUids: Set<String> = emptySet()
) {
    // Sınıra sayılan kişi sayısı: arkadaşlar ve gönderilen istekler
    val usedSlots: Int
        // İkisinin toplamı
        get() = friends.size + outgoing.size
}

// Listede bir kişi: kimliği ve (okunabildiyse) profili
data class FriendEntry(
    // Kişinin kimliği
    val uid: String,
    // Profili (henüz gelmediyse veya okunamadıysa null)
    val profile: UserProfile?
)

// Ekranın altında kısa süre görünen bilgi mesajı
data class SocialMessage(
    // Metin
    @StringRes val textRes: Int,
    // Metindeki %d veya %s yerine konacak değer (yoksa null)
    val arg: Any? = null
)
