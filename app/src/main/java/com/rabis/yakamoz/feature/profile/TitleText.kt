package com.rabis.yakamoz.feature.profile

import androidx.annotation.StringRes
import com.rabis.yakamoz.R
import com.rabis.yakamoz.domain.model.StudyTag
import com.rabis.yakamoz.domain.model.StudyTime
import com.rabis.yakamoz.domain.model.Title
import com.rabis.yakamoz.domain.model.TitleLimits
import com.rabis.yakamoz.domain.model.TitleRarity
import com.rabis.yakamoz.domain.model.UserProfile

// Unvanın ekrandaki adı
@StringRes
fun Title.nameRes(): Int = when (this) {
    // İlk Kıvılcım
    Title.FIRST_SPARK -> R.string.title_name_first_spark
    // İlk Adım
    Title.FIRST_STEP -> R.string.title_name_first_step
    // Yol Arkadaşı
    Title.COMPANION -> R.string.title_name_companion
    // Isınma Turu
    Title.WARM_UP -> R.string.title_name_warm_up
    // Kararlı
    Title.STEADY -> R.string.title_name_steady
    // Karınca
    Title.ANT -> R.string.title_name_ant
    // Kaplumbağa
    Title.TORTOISE -> R.string.title_name_tortoise
    // Anka Kuşu
    Title.PHOENIX -> R.string.title_name_phoenix
    // Baykuş
    Title.OWL -> R.string.title_name_owl
    // Tan Kuşu
    Title.DAWN_BIRD -> R.string.title_name_dawn_bird
    // Dalgıç
    Title.DIVER -> R.string.title_name_diver
    // Ateşböceği
    Title.FIREFLY -> R.string.title_name_firefly
    // Örümcek
    Title.SPIDER -> R.string.title_name_spider
    // Çınar
    Title.PLANE_TREE -> R.string.title_name_plane_tree
    // Ayı
    Title.BEAR -> R.string.title_name_bear
    // Pi
    Title.PI -> R.string.title_name_pi
    // Yılbaşı Kuşu
    Title.NEW_YEAR_BIRD -> R.string.title_name_new_year_bird
    // Sabır Taşı
    Title.PATIENCE_STONE -> R.string.title_name_patience_stone
}

// Unvanın nasıl kazanıldığını anlatan metin
@StringRes
fun Title.descriptionRes(): Int = when (this) {
    // İlk Kıvılcım
    Title.FIRST_SPARK -> R.string.title_desc_first_spark
    // İlk Adım
    Title.FIRST_STEP -> R.string.title_desc_first_step
    // Yol Arkadaşı
    Title.COMPANION -> R.string.title_desc_companion
    // Isınma Turu
    Title.WARM_UP -> R.string.title_desc_warm_up
    // Kararlı
    Title.STEADY -> R.string.title_desc_steady
    // Karınca
    Title.ANT -> R.string.title_desc_ant
    // Kaplumbağa
    Title.TORTOISE -> R.string.title_desc_tortoise
    // Anka Kuşu
    Title.PHOENIX -> R.string.title_desc_phoenix
    // Baykuş
    Title.OWL -> R.string.title_desc_owl
    // Tan Kuşu
    Title.DAWN_BIRD -> R.string.title_desc_dawn_bird
    // Dalgıç
    Title.DIVER -> R.string.title_desc_diver
    // Ateşböceği
    Title.FIREFLY -> R.string.title_desc_firefly
    // Örümcek
    Title.SPIDER -> R.string.title_desc_spider
    // Çınar
    Title.PLANE_TREE -> R.string.title_desc_plane_tree
    // Ayı
    Title.BEAR -> R.string.title_desc_bear
    // Pi
    Title.PI -> R.string.title_desc_pi
    // Yılbaşı Kuşu
    Title.NEW_YEAR_BIRD -> R.string.title_desc_new_year_bird
    // Sabır Taşı
    Title.PATIENCE_STONE -> R.string.title_desc_patience_stone
}

// Nadirliğin adı
@StringRes
fun TitleRarity.labelRes(): Int = when (this) {
    // Sıradan
    TitleRarity.COMMON -> R.string.title_rarity_common
    // Nadir
    TitleRarity.RARE -> R.string.title_rarity_rare
    // Efsanevi
    TitleRarity.LEGENDARY -> R.string.title_rarity_legendary
}

// Sayaçla ilerleyen unvanlarda ilerleme (şu an, hedef). Sayacı olmayanlarda null.
// Saat cinsinden olanlar (Baykuş, Tan Kuşu) saate çevrilir. Değerler zaten canlı dinlenen profilden okunur.
fun Title.progress(profile: UserProfile): Pair<Int, Int>? {
    // Sayaçlar
    val counters = profile.titleCounters
    // Seri: en uzun seri veya şu anki seri
    val streak = maxOf(counters.bestStreak, profile.streak.days)
    // Unvana göre
    return when (this) {
        // Toplam puan
        Title.WARM_UP -> profile.totalPoints.coerceAtMost(TitleLimits.WARM_UP_POINTS).toInt() to TitleLimits.WARM_UP_POINTS.toInt()
        // Kısa seri
        Title.STEADY -> streak to TitleLimits.STEADY_STREAK
        // Seri
        Title.ANT -> streak to TitleLimits.ANT_STREAK
        // Uzun seri
        Title.TORTOISE -> streak to TitleLimits.TORTOISE_STREAK
        // Gece dakikaları saate
        Title.OWL -> (counters.nightMinutes / MINUTES_PER_HOUR).toInt() to (TitleLimits.TIME_OF_DAY_MINUTES / MINUTES_PER_HOUR).toInt()
        // Sabah dakikaları saate
        Title.DAWN_BIRD -> (counters.dawnMinutes / MINUTES_PER_HOUR).toInt() to (TitleLimits.TIME_OF_DAY_MINUTES / MINUTES_PER_HOUR).toInt()
        // Zincir
        Title.DIVER -> counters.focusChain to TitleLimits.DIVER_CHAIN
        // Arkadaş sayısı
        Title.SPIDER -> counters.friendCount to TitleLimits.SPIDER_FRIENDS
        // Aynı anda yapılan odaklar
        Title.FIREFLY -> counters.fireflySessions to TitleLimits.FIREFLY_SESSIONS
        // Aktif gün sayısı
        Title.PLANE_TREE -> counters.activeDays to TitleLimits.PLANE_TREE_ACTIVE_DAYS
        // Diğerlerinde ilerleme gösterilmez (tek seferlik olanlar, gizliler ve olay unvanları)
        else -> null
    }?.let { (now, target) -> now.coerceAtMost(target) to target }
}

// Bir saatteki dakika
private const val MINUTES_PER_HOUR = 60L

// Çalışma etiketinin ekrandaki adı
@StringRes
fun StudyTag.labelRes(): Int = when (this) {
    // YKS
    StudyTag.YKS -> R.string.study_tag_yks
    // LGS
    StudyTag.LGS -> R.string.study_tag_lgs
    // KPSS
    StudyTag.KPSS -> R.string.study_tag_kpss
    // ALES
    StudyTag.ALES -> R.string.study_tag_ales
    // YDS
    StudyTag.YDS -> R.string.study_tag_yds
    // Üniversite
    StudyTag.UNIVERSITY -> R.string.study_tag_university
    // Lise
    StudyTag.HIGH_SCHOOL -> R.string.study_tag_high_school
    // Dil öğrenimi
    StudyTag.LANGUAGE -> R.string.study_tag_language
    // Kişisel gelişim
    StudyTag.SELF_DEVELOPMENT -> R.string.study_tag_self_development
}

// Çalışma zamanının ekrandaki adı
@StringRes
fun StudyTime.labelRes(): Int = when (this) {
    // Sabahçı
    StudyTime.MORNING -> R.string.study_time_morning
    // Öğlenci
    StudyTime.AFTERNOON -> R.string.study_time_afternoon
    // Akşamcı
    StudyTime.EVENING -> R.string.study_time_evening
    // Gece kuşu
    StudyTime.NIGHT -> R.string.study_time_night
}
