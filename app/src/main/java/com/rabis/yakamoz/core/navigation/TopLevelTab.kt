package com.rabis.yakamoz.core.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.rabis.yakamoz.R
import kotlinx.serialization.Serializable

// Konteynerlar sekmesinin grafı: sekmenin kendi ekran yığını (liste ve konteyner ekranı)
@Serializable
data object ContainersGraph

// Konteynerlar sekmesinin ilk ekranı (selamlama ve konteyner listesi)
@Serializable
data object ContainersRoute

// Tek bir konteynerin ekranı
@Serializable
data class ContainerRoute(
    // Açılacak konteynerin kimliği
    val containerId: String
)

// Odak sekmesinin rotası
@Serializable
data object FocusRoute

// Koç sekmesinin rotası
@Serializable
data object CoachRoute

// Profil sekmesinin grafı: sekmenin kendi ekran yığını (profil, arkadaş ekleme, arkadaş profili, profili düzenle, unvanlar)
@Serializable
data object ProfileGraph

// Profil sekmesinin ilk ekranı
@Serializable
data object ProfileRoute

// Arkadaş Ekle ekranı (Profil sekmesinin Arkadaşlar bölümünden açılır)
@Serializable
data object AddFriendRoute

// "Profili düzenle" ekranı
@Serializable
data object EditProfileRoute

// Unvanlar ekranı (Profil'den ve unvan kutlamasından açılır)
@Serializable
data object TitlesRoute

// Bir arkadaşın profili ve masası
@Serializable
data class FriendProfileRoute(
    // Arkadaşın kimliği
    val uid: String
)

// "Oda kur" ekranı (Konteynerlar sekmesinden açılır)
@Serializable
data object CreateRoomRoute

// Ortak odanın panosu (ortak yapılacaklar, etkinlikler, hatırlatmalar). Oda ekranından açılır.
@Serializable
data class RoomBoardRoute(
    // Odanın kimliği
    val roomId: String
)

// Bir konteynerin arşiv ekranı (7 günden eski tamamlanan görevler)
@Serializable
data class ArchiveRoute(
    // Arşivi açılacak konteynerin kimliği
    val containerId: String
)

// "Odamı düzenle" ekranı. Konteynerlar ve Profil sekmelerinden açılır, açıkken alt çubuk gizlenir.
@Serializable
data class RoomEditorRoute(
    // Ekranın hangi bölümle açılacağı (CustomizationSection adı, ör. "DESK")
    val section: String
)

// Alt navigasyon çubuğundaki dört sekme. Sıralama, çubuktaki soldan sağa sıralamadır.
enum class TopLevelTab(
    // Sekmenin rotası (NavHost'ta hangi ekranın açılacağını belirler)
    val route: Any,
    // Sekmenin ilk ekranının rotası (seçili sekmeye tekrar basınca buraya dönülür)
    val rootRoute: Any,
    // Sekmenin altında yazan ad
    @StringRes val labelRes: Int,
    // Sekme seçiliyken gösterilen dolu ikon
    @DrawableRes val selectedIconRes: Int,
    // Sekme seçili değilken gösterilen boş (çizgi) ikon
    @DrawableRes val unselectedIconRes: Int
) {
    // Konteynerlar: görevler ve notlar (başlangıç sekmesi)
    CONTAINERS(
        // Rota
        route = ContainersGraph,
        // İlk ekran
        rootRoute = ContainersRoute,
        // "Konteynerlar"
        labelRes = R.string.tab_containers,
        // Dolu ikon
        selectedIconRes = R.drawable.ic_tab_containers_filled,
        // Boş ikon
        unselectedIconRes = R.drawable.ic_tab_containers_outlined
    ),

    // Odak: Pomodoro
    FOCUS(
        // Rota
        route = FocusRoute,
        // İlk ekran
        rootRoute = FocusRoute,
        // "Odak"
        labelRes = R.string.tab_focus,
        // Dolu ikon
        selectedIconRes = R.drawable.ic_tab_focus_filled,
        // Boş ikon
        unselectedIconRes = R.drawable.ic_tab_focus_outlined
    ),

    // Koç: öneriler ve istatistikler
    COACH(
        // Rota
        route = CoachRoute,
        // İlk ekran
        rootRoute = CoachRoute,
        // "Koç"
        labelRes = R.string.tab_coach,
        // Dolu ikon
        selectedIconRes = R.drawable.ic_tab_coach_filled,
        // Boş ikon
        unselectedIconRes = R.drawable.ic_tab_coach_outlined
    ),

    // Profil: kullanıcı bilgileri ve ayarlar
    PROFILE(
        // Rota
        route = ProfileGraph,
        // İlk ekran
        rootRoute = ProfileRoute,
        // "Profil"
        labelRes = R.string.tab_profile,
        // Dolu ikon
        selectedIconRes = R.drawable.ic_tab_profile_filled,
        // Boş ikon
        unselectedIconRes = R.drawable.ic_tab_profile_outlined
    )
}
