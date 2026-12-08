package com.rabis.yakamoz.feature.focus

import com.rabis.yakamoz.domain.model.FocusSettings
import com.rabis.yakamoz.domain.model.FocusTask
import com.rabis.yakamoz.domain.model.FocusTimer
import com.rabis.yakamoz.domain.model.PointsFeedback

// Odak ekranının durumu
data class FocusUiState(
    // Sayacın kayıtlı durumu
    val timer: FocusTimer = FocusTimer(),
    // Süre seçimi
    val settings: FocusSettings = FocusSettings(),
    // Seçilebilecek görevler (kişisel konteynerdeki yapılmamış görevler, önbellekten)
    val tasks: List<FocusTask> = emptyList(),
    // Bildirim izni bir kez soruldu mu
    val notificationPermissionAsked: Boolean = false,
    // Tam vaktinde alarm açıklaması kapatıldı mı
    val exactAlarmNoticeDismissed: Boolean = false,
    // Kayıt okundu mu (okunmadan önce butonlar gösterilmez, yanlış durum bir an görünmesin)
    val loaded: Boolean = false,
    // Son kapanan seansın puan bilgisi ("+25 puan")
    val pointsFeedback: PointsFeedback? = null
)
