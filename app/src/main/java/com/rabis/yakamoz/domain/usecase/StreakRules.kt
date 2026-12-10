package com.rabis.yakamoz.domain.usecase

import com.rabis.yakamoz.domain.model.Streak
import com.rabis.yakamoz.domain.model.StreakStatus

// Seri kuralları (saf Kotlin, Android ve Firebase bilmez, birim testleriyle denenir).
// Bir gün sayılması için o gün en az bir odak seansından puan kazanılmış olmalıdır. Görev puanı seriyi etkilemez.
// Gün, puan sistemiyle aynı şekilde Türkiye saatine göre hesaplanan gün numarasıdır (PointLimits.dayIndex).
// firestore.rules içindeki validStreak fonksiyonu aynı hesabı sunucu saatiyle yapar; ikisi birebir aynı tutulmalıdır.
object StreakRules {

    // Bugün puan kazandıran bir odak seansı kapandığında serinin yeni hali
    fun afterScoringFocus(current: Streak, today: Long): Streak = when (current.lastDay) {
        // Bugün zaten sayıldı: aynı gün ikinci seans seriyi büyütmez
        today -> current
        // Dün sayılmıştı: seri bir gün uzar
        today - 1 -> Streak(days = current.days + 1, lastDay = today)
        // Hiç seri yoktu veya ara verilmişti: seri bugünden yeniden başlar
        else -> Streak(days = 1, lastDay = today)
    }

    // Serinin bugün ekranda nasıl görüneceği
    fun status(streak: Streak, today: Long): StreakStatus {
        // Son sayılan gün (yoksa hiç seri olmamış)
        val lastDay = streak.lastDay
        // Hangi durumda olduğuna bak
        return when {
            // Hiç seri başlamamış
            lastDay == null || streak.days <= 0 -> StreakStatus.None
            // Bugün sayılmış (telefon saati geride kalmışsa son gün bugünden ileri görünebilir, o da bugün sayılır)
            lastDay >= today -> StreakStatus.Active(days = streak.days, doneToday = true)
            // Dün sayılmış: seri sürüyor, bugün bir odakla devam eder
            lastDay == today - 1 -> StreakStatus.Active(days = streak.days, doneToday = false)
            // Daha eski: seri ara vermiş
            else -> StreakStatus.Paused
        }
    }
}
