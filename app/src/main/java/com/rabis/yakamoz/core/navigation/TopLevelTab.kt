package com.rabis.yakamoz.core.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.rabis.yakamoz.R
import kotlinx.serialization.Serializable

// Konteynerlar sekmesinin rotası
@Serializable
data object ContainersRoute

// Odak sekmesinin rotası
@Serializable
data object FocusRoute

// Koç sekmesinin rotası
@Serializable
data object CoachRoute

// Profil sekmesinin rotası
@Serializable
data object ProfileRoute

// Alt navigasyon çubuğundaki dört sekme. Sıralama, çubuktaki soldan sağa sıralamadır.
enum class TopLevelTab(
    // Sekmenin rotası (NavHost'ta hangi ekranın açılacağını belirler)
    val route: Any,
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
        route = ContainersRoute,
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
        route = ProfileRoute,
        // "Profil"
        labelRes = R.string.tab_profile,
        // Dolu ikon
        selectedIconRes = R.drawable.ic_tab_profile_filled,
        // Boş ikon
        unselectedIconRes = R.drawable.ic_tab_profile_outlined
    )
}
