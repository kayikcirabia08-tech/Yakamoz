package com.rabis.yakamoz.domain.model

import kotlinx.serialization.Serializable

// Hazır süre seçenekleri. CUSTOM'da süreleri kullanıcı belirler.
// DataStore'a adlarıyla yazılır, o yüzden adlar değiştirilmemeli.
enum class FocusPreset(
    // Odak süresi (dakika, CUSTOM'da kullanılmaz)
    val focusMinutes: Int,
    // Mola süresi (dakika, CUSTOM'da kullanılmaz)
    val breakMinutes: Int
) {
    // 25 dakika odak, 5 dakika mola
    CLASSIC(25, 5),

    // 50 dakika odak, 10 dakika mola
    LONG(50, 10),

    // Kullanıcının belirlediği süreler
    CUSTOM(0, 0)
}

// Kullanıcının süre seçimi. Telefonda (DataStore) saklanır.
@Serializable
data class FocusSettings(
    // Seçili hazır seçenek
    val preset: FocusPreset = FocusPreset.CLASSIC,
    // Özel odak süresi (dakika)
    val customFocusMinutes: Int = FocusPreset.CLASSIC.focusMinutes,
    // Özel mola süresi (dakika)
    val customBreakMinutes: Int = FocusPreset.CLASSIC.breakMinutes
) {
    // Geçerli odak süresi (dakika), özel süre sınırların içine çekilir
    val focusMinutes: Int
        get() = if (preset == FocusPreset.CUSTOM) customFocusMinutes.coerceIn(FocusLimits.FOCUS_MINUTES) else preset.focusMinutes

    // Geçerli kısa mola süresi (dakika), özel süre sınırların içine çekilir
    val breakMinutes: Int
        get() = if (preset == FocusPreset.CUSTOM) customBreakMinutes.coerceIn(FocusLimits.BREAK_MINUTES) else preset.breakMinutes

    // Verilen dönemin süresi (dakika)
    fun minutesFor(phase: FocusPhase): Int = when (phase) {
        // Odak
        FocusPhase.FOCUS -> focusMinutes
        // Kısa mola
        FocusPhase.SHORT_BREAK -> breakMinutes
        // Uzun mola her zaman sabit
        FocusPhase.LONG_BREAK -> FocusLimits.LONG_BREAK_MINUTES
    }
}

// Süre sınırları ve döngü kuralları tek yerde
object FocusLimits {
    // Özel odak süresinin aralığı (dakika)
    val FOCUS_MINUTES = 5..60

    // Özel mola süresinin aralığı (dakika)
    val BREAK_MINUTES = 1..30

    // Uzun molanın süresi (dakika)
    const val LONG_BREAK_MINUTES = 15

    // Kaç odak seansından sonra uzun mola önerilir
    const val SESSIONS_PER_CYCLE = 4

    // Telefonda tutulan en fazla seans raporu
    const val MAX_STORED_REPORTS = 50
}

// Sayacın dönemi
enum class FocusPhase {
    // Odak
    FOCUS,

    // Kısa mola
    SHORT_BREAK,

    // Uzun mola
    LONG_BREAK;

    // Mola mı
    val isBreak: Boolean
        get() = this != FOCUS
}

// Sayacın durumu
enum class FocusStatus {
    // Başlamaya hazır (süre ayarlardan gelir)
    READY,

    // Çalışıyor
    RUNNING,

    // Duraklatıldı
    PAUSED
}

// Odakta üzerinde çalışılan görev. Adı da saklanır, görev silinse bile sayaçta yazmaya devam eder.
@Serializable
data class FocusTask(
    // Görevin kimliği
    val id: String,
    // Görevin adı
    val title: String,
    // Görev ortak bir odadaysa odanın adı (kişisel görevde null)
    val roomName: String? = null
)

// Bir andaki saat okuması. İki saat birlikte tutulur:
// elapsedMillis telefon açıldığından beri geçen süredir, kullanıcı saati değiştirse de kaymaz ama yeniden başlatınca sıfırlanır.
// epochMillis duvar saatidir, yeniden başlatmadan etkilenmez ama saat elle değiştirilirse kayar.
// bootCount telefonun kaçıncı kez açıldığıdır; aynıysa elapsedMillis, değiştiyse epochMillis güvenilirdir.
@Serializable
data class ClockReading(
    // Duvar saati (milisaniye)
    val epochMillis: Long,
    // Açılıştan beri geçen süre (milisaniye)
    val elapsedMillis: Long,
    // Açılış sayısı (bilinmiyorsa -1)
    val bootCount: Int
) {
    // Bu okumadan verilen süre sonrasını tahmin eder (ör. bitiş anı)
    fun plus(millis: Long): ClockReading = copy(epochMillis = epochMillis + millis, elapsedMillis = elapsedMillis + millis)

    // Bu andan "now" anına kadar kalan süre (eksi olabilir)
    fun millisUntil(now: ClockReading): Long =
        // Aynı açılıştaysa saat ayarından etkilenmeyen süreyi, değilse duvar saatini kullan
        if (bootCount >= 0 && bootCount == now.bootCount) elapsedMillis - now.elapsedMillis else epochMillis - now.epochMillis
}

// Sayacın kayıtlı durumu. Saniye saniye sayılmaz: çalışırken sadece bitiş anı, duraklatılmışken kalan süre tutulur.
// Telefonda (DataStore) saklanır, uygulama kapansa bile kaldığı yerden doğru hesaplanır.
@Serializable
data class FocusTimer(
    // Şu anki (veya sıradaki) dönem
    val phase: FocusPhase = FocusPhase.FOCUS,
    // Durum
    val status: FocusStatus = FocusStatus.READY,
    // Bu dönemin toplam süresi (READY'de kullanılmaz, süre ayarlardan gelir)
    val durationMillis: Long = 0L,
    // Çalışırken bitiş anı
    val endsAt: ClockReading? = null,
    // Duraklatılmışken kalan süre
    val pausedRemainingMillis: Long = 0L,
    // Bu döngüde tamamlanan odak sayısı (0-4)
    val completedInCycle: Int = 0,
    // Seçili görev (isteğe bağlı)
    val task: FocusTask? = null,
    // Bu odağın ilk başladığı an (duvar saati, rapor için)
    val startedAtEpochMillis: Long? = null,
    // Cevap bekleyen "Çalıştın mı?" raporu (doğal biten odaktan sonra)
    val pendingReport: FocusSessionReport? = null,
    // Cevaplanmış veya erken bitmiş raporlar (telefonda, en fazla 50)
    val storedReports: List<FocusSessionReport> = emptyList(),
    // Bu odağın Firestore'daki seansının kimliği (açılamadıysa veya henüz açılmadıysa null)
    val sessionId: String? = null,
    // Seansın açıldığının sunucudan onaylandığı an (puanın geçen süreyi aşmaması için)
    val sessionOpenedAt: ClockReading? = null,
    // Seans açılamadı (internet yok): bu odak puan almayacak
    val pointsBlocked: Boolean = false
)

// Bir odak seansının özeti. Telefonda tutulur; Firestore'daki seans (varsa) bu rapora göre kapatılır.
@Serializable
data class FocusSessionReport(
    // Odağın ilk başladığı an (duvar saati)
    val startedAtEpochMillis: Long,
    // Odağın bittiği an (duvar saati)
    val endedAtEpochMillis: Long,
    // Planlanan süre (dakika)
    val plannedMinutes: Int,
    // Gerçekte sayılan süre (duraklatmalar hariç, milisaniye). Erken bitirmede kısmi puan için.
    val focusedMillis: Long,
    // Üzerinde çalışılan görevin kimliği (yoksa null)
    val taskId: String?,
    // Süre doğal olarak bitti mi (Bitir ile erken bitirildiyse false)
    val completed: Boolean,
    // "Çalıştın mı?" cevabı (sorulmadıysa veya cevaplanmadıysa null)
    val worked: Boolean?,
    // Firestore'daki seansın kimliği (yoksa bu seans puan almaz)
    val sessionId: String? = null,
    // Seansın açıldığının onaylandığı an
    val sessionOpenedAt: ClockReading? = null
)

// Sayacın durumuna göre avatarın hali: odak çalışıyorsa çalışma, mola çalışıyorsa dinlenme, diğer durumlarda boşta
val FocusTimer.avatarMood: AvatarMood
    get() = when {
        // Çalışmıyorsa (hazır veya duraklatılmış) boşta
        status != FocusStatus.RUNNING -> AvatarMood.IDLE
        // Molada dinleniyor
        phase.isBreak -> AvatarMood.RESTING
        // Odakta çalışıyor
        else -> AvatarMood.FOCUSING
    }
