package com.rabis.yakamoz.domain.usecase

import com.rabis.yakamoz.domain.model.SessionOutcome
import com.rabis.yakamoz.domain.model.Streak
import com.rabis.yakamoz.domain.model.Title
import com.rabis.yakamoz.domain.model.TitleCounters
import com.rabis.yakamoz.domain.model.TitleLimits
import com.rabis.yakamoz.domain.model.TitleState
import java.time.Instant
import java.time.ZoneOffset

// Kapanan bir odak seansının unvan sayaçlarını ilgilendiren bilgileri
data class FocusCloseFacts(
    // Seansın aldığı puan (0 ise sayaçlar değişmez)
    val gain: Int,
    // Seansın sonucu
    val outcome: SessionOutcome,
    // Planlanan süre (dakika)
    val plannedMinutes: Int,
    // Seansın başlangıcı (sunucu saati, milisaniye)
    val startedAtMillis: Long,
    // Seans kapanmadan önceki seri
    val previousStreak: Streak,
    // Seans kapandıktan sonraki seri uzunluğu
    val newStreakDays: Int,
    // Bugün (Türkiye günü)
    val today: Long
)

// Seans kapanınca sayaçların yeni hali
data class FocusCloseCounters(
    // Yeni sayaçlar
    val counters: TitleCounters,
    // Odak zinciri bu seansla uzadı mı (öyleyse zincirin bitişi sunucu saatiyle yazılır)
    val chainAdvanced: Boolean
)

// Unvan kuralları. firestore.rules içindeki validTitleCounters, validActiveDays ve validTitles ile birebir aynıdır.
// Kurallar sunucu saatini (request.time) kullanır; uygulama telefonun saatiyle tahmin eder.
object TitleRules {

    // Türkiye'nin UTC'den farkı (2016'dan beri sabit +3)
    private val TURKEY = ZoneOffset.ofHours(3)

    // Bir dakika (milisaniye)
    private const val MINUTE_MILLIS = 60_000L

    // Bir gün (milisaniye)
    private const val DAY_MILLIS = 24L * 60L * MINUTE_MILLIS

    // Saate bağlı unvanlarda sınıra bu kadar yakın durumlarda unvan eklenmez (telefon saati biraz kaymış olabilir)
    private const val CLOCK_SAFETY_MILLIS = 10L * MINUTE_MILLIS

    // Verilen anın Türkiye saatine göre saati (0-23)
    fun turkeyHour(epochMillis: Long): Int = Instant.ofEpochMilli(epochMillis).atOffset(TURKEY).hour

    // Seans kapanınca sayaçların yeni hali (puansız seans sayaçlara dokunmaz)
    fun afterFocusClose(before: TitleCounters, facts: FocusCloseFacts): FocusCloseCounters {
        // Puan yoksa değişiklik yok
        if (facts.gain <= 0) return FocusCloseCounters(before, chainAdvanced = false)
        // Seansın başladığı saat
        val hour = turkeyHour(facts.startedAtMillis)
        // Önceki serinin son günü (yoksa -1)
        val lastDay = facts.previousStreak.lastDay ?: -1L
        // Seri sıfırdan başlıyor mu (son gün ne bugün ne dün)
        val reset = lastDay != facts.today && lastDay != facts.today - 1
        // Zincire sayılan bir odak mı: tamamlanmış ve en az 25 dakika
        val chainable = facts.outcome == SessionOutcome.COMPLETED && facts.plannedMinutes >= TitleLimits.CHAIN_MIN_PLANNED_MINUTES
        // Önceki zincirin bitişi
        val chainEnd = before.focusChainEndedAtMillis
        // Bu seans önceki odaktan en fazla 40 dakika sonra başladıysa zincir sürer
        val continues = chainEnd != null && facts.startedAtMillis <= chainEnd + TitleLimits.CHAIN_MAX_GAP_MINUTES * MINUTE_MILLIS
        // Yeni sayaçlar
        val counters = before.copy(
            // En uzun seri
            bestStreak = maxOf(before.bestStreak, facts.newStreakDays),
            // En az 7 günlük seri bozulup yeniden başladıysa işaretle (bir kez işaretlenince kalır)
            streakComeback = before.streakComeback || (reset && facts.previousStreak.days >= TitleLimits.PHOENIX_LOST_STREAK),
            // Gece başlayan seansın puanı
            nightMinutes = before.nightMinutes + if (hour >= TitleLimits.NIGHT_FROM_HOUR && hour < TitleLimits.NIGHT_TO_HOUR) facts.gain else 0,
            // Sabah erken başlayan seansın puanı
            dawnMinutes = before.dawnMinutes + if (hour >= TitleLimits.DAWN_FROM_HOUR && hour < TitleLimits.DAWN_TO_HOUR) facts.gain else 0,
            // Zincir: sürüyorsa bir uzar, değilse 1'den başlar; zincire sayılmayan seans dokunmaz
            focusChain = if (!chainable) before.focusChain else if (continues) before.focusChain + 1 else 1,
            // Tamamlanan 60 dakikalık odak
            longSessions = before.longSessions +
                if (facts.outcome == SessionOutcome.COMPLETED && facts.plannedMinutes == TitleLimits.PATIENCE_MINUTES) 1 else 0
        )
        // Aktif günleri de güncelle
        return FocusCloseCounters(afterGain(counters, facts.gain, facts.today), chainAdvanced = chainable)
    }

    // Puan kazanılınca aktif gün sayacı (bugün ilk kez puan alındıysa bir artar)
    fun afterGain(before: TitleCounters, gain: Int, today: Long): TitleCounters {
        // Puan yoksa değişiklik yok
        if (gain <= 0) return before
        // Bugün ilk puan mı
        val firstToday = before.activeLastDay != today
        // Yeni sayaçlar
        return before.copy(activeDays = before.activeDays + if (firstToday) 1 else 0, activeLastDay = today)
    }

    // Sayaçlara bağlı unvanlardan şartı tutanlar (her işlemde ve "unvan al" yazmasında eklenebilir)
    fun counterTitles(
        // Sayaçlar
        counters: TitleCounters,
        // Şu anki seri uzunluğu
        streakDays: Int,
        // Hesabın oluşturulma anı (sunucu saati)
        createdAtMillis: Long?,
        // Şu an (telefon saati)
        nowMillis: Long
    ): Set<Title> = buildSet {
        // Karınca
        if (counters.bestStreak >= TitleLimits.ANT_STREAK) add(Title.ANT)
        // Kaplumbağa
        if (counters.bestStreak >= TitleLimits.TORTOISE_STREAK) add(Title.TORTOISE)
        // Anka Kuşu
        if (counters.streakComeback && streakDays >= TitleLimits.PHOENIX_STREAK) add(Title.PHOENIX)
        // Baykuş
        if (counters.nightMinutes >= TitleLimits.TIME_OF_DAY_MINUTES) add(Title.OWL)
        // Tan Kuşu
        if (counters.dawnMinutes >= TitleLimits.TIME_OF_DAY_MINUTES) add(Title.DAWN_BIRD)
        // Dalgıç
        if (counters.focusChain >= TitleLimits.DIVER_CHAIN) add(Title.DIVER)
        // Örümcek
        if (counters.friendCount >= TitleLimits.SPIDER_FRIENDS) add(Title.SPIDER)
        // Ateşböceği
        if (counters.fireflySessions >= TitleLimits.FIREFLY_SESSIONS) add(Title.FIREFLY)
        // Sabır Taşı
        if (counters.longSessions >= TitleLimits.PATIENCE_SESSIONS) add(Title.PATIENCE_STONE)
        // Çınar: bir yıl dolmuş (saat kayması payıyla) ve en az 100 aktif gün
        if (createdAtMillis != null && counters.activeDays >= TitleLimits.PLANE_TREE_ACTIVE_DAYS &&
            nowMillis >= createdAtMillis + TitleLimits.PLANE_TREE_DAYS * DAY_MILLIS + CLOCK_SAFETY_MILLIS
        ) add(Title.PLANE_TREE)
    }

    // Başlangıç unvanlarından şartı tutanlar. Hepsi profilde zaten duran değerlere bakar, bu yüzden
    // her puan işleminde ve "unvan al" yazmasında eklenebilir (kurallardaki validTitles ile aynı).
    fun starterTitles(
        // Sayaçlar (en uzun seri, arkadaş sayısı, puanlı görev var mı)
        counters: TitleCounters,
        // Seri (son sayılan gün sadece puanlı odakta yazılır)
        streak: Streak,
        // Toplam puan
        totalPoints: Long
    ): Set<Title> = buildSet {
        // İlk Kıvılcım: seri alanı varsa en az bir puanlı odak olmuş demektir
        if (streak.lastDay != null) add(Title.FIRST_SPARK)
        // İlk Adım: puan veren bir görev kaydı var
        if (counters.hasTaskReward) add(Title.FIRST_STEP)
        // Yol Arkadaşı: ilk arkadaş
        if (counters.friendCount >= TitleLimits.COMPANION_FRIENDS) add(Title.COMPANION)
        // Isınma Turu: toplam 100 puan
        if (totalPoints >= TitleLimits.WARM_UP_POINTS) add(Title.WARM_UP)
        // Kararlı: 3 günlük seri (en uzun seri veya şu anki seri)
        if (maxOf(counters.bestStreak, streak.days) >= TitleLimits.STEADY_STREAK) add(Title.STEADY)
    }

    // Unvanlar ekranı açılınca profilin zaten sağladığı ama listede olmayan unvanlar (tek yazmayla alınır).
    // Olay unvanları (Ayı, Pi, Yılbaşı Kuşu) bu yolla alınamaz, kurallar da reddeder.
    fun claimableTitles(
        // Kazanılmışlar
        earned: List<Title>,
        // Sayaçlar
        counters: TitleCounters,
        // Seri
        streak: Streak,
        // Toplam puan
        totalPoints: Long,
        // Hesabın oluşturulma anı
        createdAtMillis: Long?,
        // Şu an (telefon saati)
        nowMillis: Long
    ): Set<Title> =
        // Sayaçlara bağlı ve başlangıç unvanları, zaten kazanılanlar hariç
        counterTitles(counters, streak.days, createdAtMillis, nowMillis) + starterTitles(counters, streak, totalPoints) - earned.toSet()

    // Puanlı bir odak seansı kapanırken kazanılabilen olay unvanları (sadece o işlemde eklenebilir)
    fun focusEventTitles(
        // Seansın puanı
        gain: Int,
        // Kapanmadan önceki serinin son günü
        previousStreakLastDay: Long?,
        // Bugün
        today: Long,
        // Şu an (telefon saati)
        nowMillis: Long
    ): Set<Title> = buildSet {
        // Puansız seans olay unvanı kazandırmaz
        if (gain <= 0) return@buildSet
        // Ayı: son odak puanından bu yana en az 30 gün geçmiş
        if (previousStreakLastDay != null && previousStreakLastDay <= today - TitleLimits.BEAR_GAP_DAYS - 1) add(Title.BEAR)
        // Türkiye saatine göre şu an
        val local = Instant.ofEpochMilli(nowMillis).atOffset(TURKEY)
        // Gece yarısından bu yana geçen dakika
        val minuteOfDay = local.hour * 60 + local.minute
        // Yılbaşı Kuşu: 1 Ocak 00:00-02:00 (sınırlardan 10 dakika içeride, saat kayması payı)
        if (local.monthValue == 1 && local.dayOfMonth == 1 && minuteOfDay in NEW_YEAR_SAFE_FROM until NEW_YEAR_SAFE_TO) add(Title.NEW_YEAR_BIRD)
    }

    // Toplam puan değişince kazanılabilen olay unvanları (Pi)
    fun pointsEventTitles(totalBefore: Long, totalAfter: Long): Set<Title> =
        // Pi: toplam puan tam 314'e ulaştı
        if (totalBefore < TitleLimits.PI_POINTS && totalAfter == TitleLimits.PI_POINTS) setOf(Title.PI) else emptySet()

    // Telefon saatine bağlı unvanlar: kural reddederse bunlar olmadan bir kez daha denenir
    val CLOCK_SENSITIVE: Set<Title> = setOf(Title.PLANE_TREE, Title.NEW_YEAR_BIRD)

    // Kazanılanlara yenilerini ekler (sıra korunur, yeni olanlar sona)
    fun merge(earned: List<Title>, new: Set<Title>): List<Title> = earned + (new - earned.toSet()).sortedBy { it.ordinal }

    // Aktif unvan ve vitrin geçerli mi: sadece kazanılmış unvanlar, vitrinde en fazla 3 ve tekrarsız
    fun isValidSelection(state: TitleState): Boolean =
        // Aktif unvan kazanılmış olmalı
        (state.active == null || state.active in state.earned) &&
            // Vitrin sınırı
            state.showcase.size <= TitleLimits.MAX_SHOWCASE &&
            // Tekrarsız
            state.showcase.toSet().size == state.showcase.size &&
            // Hepsi kazanılmış
            state.earned.containsAll(state.showcase)

    // Yılbaşı Kuşu için güvenli aralığın başı ve sonu (gece yarısından bu yana dakika)
    private const val NEW_YEAR_SAFE_FROM = 10
    private const val NEW_YEAR_SAFE_TO = 110
}
