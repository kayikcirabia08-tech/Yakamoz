package com.rabis.yakamoz.domain.usecase

import com.rabis.yakamoz.domain.model.DayCounters
import com.rabis.yakamoz.domain.model.FocusSessionReport
import com.rabis.yakamoz.domain.model.PointLimits
import com.rabis.yakamoz.domain.model.SessionOutcome

// Bir odak seansının kaç puan alacağını hesaplayan saf kurallar. 1 dakika odak = 1 puan.
// Asıl güvence Firestore kurallarıdır; bunlar uygulamanın kuralların kabul edeceği puanı önermesini sağlar.
object SessionPointsRules {

    // Bir dakikanın milisaniye karşılığı
    private const val MINUTE_MILLIS = 60_000L

    // Seansın sonucu: süre doldu ve cevap verildi mi, yoksa erken mi bitti
    fun outcomeOf(report: FocusSessionReport): SessionOutcome = when {
        // Erken bitirildi
        !report.completed -> SessionOutcome.EARLY
        // Süre doldu, "Evet, çalıştım"
        report.worked == true -> SessionOutcome.COMPLETED
        // Süre doldu, "Pek sayılmaz" (veya cevapsız)
        else -> SessionOutcome.NOT_WORKED
    }

    // Seansın hak ettiği puan (günlük tavandan önce)
    fun earnedPoints(report: FocusSessionReport, outcome: SessionOutcome): Int = when (outcome) {
        // Tamamlanan seans tam puan alır
        SessionOutcome.COMPLETED -> report.plannedMinutes
        // Erken bitirilen seans: en az 10 dakikaysa çalışılan dakika kadar
        SessionOutcome.EARLY -> {
            // Çalışılan tam dakika (planlanandan fazla olamaz)
            val minutes = (report.focusedMillis / MINUTE_MILLIS).toInt().coerceIn(0, report.plannedMinutes)
            // 10 dakikadan kısaysa puan yok
            if (minutes >= PointLimits.EARLY_MIN_MINUTES) minutes else 0
        }
        // Çalışılmadı veya yarım kaldı: puan yok
        SessionOutcome.NOT_WORKED, SessionOutcome.ABANDONED -> 0
    }

    // Verilecek puan: hak edilen, seansın sunucuda açıldığından beri geçen tam dakika ve günün kalan tavanı aşılmaz.
    // sinceOpenMillis, seansın açıldığının sunucudan onaylandığı andan bu yana geçen süredir; sunucudaki başlangıç
    // bu andan önce olduğu için bu sınıra uyan puan kuraldaki "gerçek süre" kontrolünü her zaman geçer.
    fun awardedPoints(earned: Int, sinceOpenMillis: Long, counters: DayCounters): Int {
        // Geçen süreye göre en fazla
        val byTime = (sinceOpenMillis.coerceAtLeast(0L) / MINUTE_MILLIS).toInt()
        // Günün kalan odak tavanı
        val remaining = (PointLimits.DAILY_FOCUS_CAP - counters.focusPoints).coerceAtLeast(0)
        // Üçünün en küçüğü
        return minOf(earned, byTime, remaining)
    }
}
