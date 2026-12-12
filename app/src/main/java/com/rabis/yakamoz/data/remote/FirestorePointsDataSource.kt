package com.rabis.yakamoz.data.remote

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.Source
import com.rabis.yakamoz.data.mapper.readCurrentFocus
import com.rabis.yakamoz.data.mapper.readLastFocus
import com.rabis.yakamoz.domain.model.FocusSpan
import com.rabis.yakamoz.domain.model.ContainerIds
import com.rabis.yakamoz.data.mapper.toBoardTodo
import com.rabis.yakamoz.domain.usecase.BoardTodoRules
import com.rabis.yakamoz.domain.usecase.FireflyRules
import kotlinx.coroutines.CancellationException
import com.rabis.yakamoz.domain.model.DayCounters
import com.rabis.yakamoz.domain.model.PointLimits
import com.rabis.yakamoz.data.mapper.readStreak
import com.rabis.yakamoz.domain.model.SessionOutcome
import com.rabis.yakamoz.domain.usecase.SessionPointsRules
import com.rabis.yakamoz.domain.usecase.StreakRules
import kotlinx.coroutines.tasks.await
import com.rabis.yakamoz.data.mapper.readTitleCounters
import com.rabis.yakamoz.data.mapper.readTitles
import com.rabis.yakamoz.domain.model.Title
import com.rabis.yakamoz.domain.model.TitleCounters
import com.rabis.yakamoz.domain.usecase.FocusCloseFacts
import com.rabis.yakamoz.domain.usecase.TitleRules
import javax.inject.Inject
import javax.inject.Singleton

// Puan kazandıran transaction'lar. Her biri önce profili (ve gerekirse görevi) sunucudan okur, sonra iki dokümanı birlikte yazar.
// Alan adları ve değerler firestore.rules içindeki isSessionStart, isSessionClose, isTaskReward ve sessions kurallarıyla
// birebir uyumlu olmalı. Hataları yakalamaz, yakalama işi repository'nindir.
// Okuma maliyeti: her transaction'da okunan doküman başına 1 (seans 1, görev 2) ve kuralların get/getAfter çağrıları.
@Singleton
class FirestorePointsDataSource @Inject constructor(
    // Hilt'in verdiği Firestore nesnesi
    private val firestore: FirebaseFirestore
) {

    // Yeni seans için kimlik üretir (okuma ve yazma yapmaz). Transaction tekrar denense de aynı kimlik kullanılır.
    fun newSessionId(uid: String): String = sessions(uid).document().id

    // Seansı açmayı dener: profilde açık seans yoksa seansı ve profildeki openSession alanını birlikte yazar.
    suspend fun tryOpenSession(uid: String, sessionId: String, plannedMinutes: Int, taskId: String?): OpenOutcome {
        // Profilin adresi
        val userReference = user(uid)
        // Seansın adresi
        val sessionReference = sessions(uid).document(sessionId)
        // Transaction: okuma ve yazmalar bir bütündür
        return firestore.runTransaction { transaction ->
            // Profili sunucudan oku
            val profile = transaction.get(userReference)
            // Kapatılamamış eski bir seans varsa yazma, önce o kapatılmalı
            val open = profile.getString(FIELD_OPEN_SESSION)
            // Açık seans var mı
            if (open != null) return@runTransaction OpenOutcome.Stale(open)
            // Seans dokümanı (kuraldaki 6 alan)
            transaction.set(
                // Seans adresi
                sessionReference,
                // Alanlar
                mapOf(
                    // Planlanan süre (dakika)
                    FIELD_PLANNED_MINUTES to plannedMinutes.toLong(),
                    // Başlangıç sunucu saatiyle
                    FIELD_STARTED_AT to FieldValue.serverTimestamp(),
                    // Henüz bitmedi
                    FIELD_ENDED_AT to null,
                    // Henüz puan yok
                    FIELD_POINTS to 0L,
                    // Henüz sonuç yok
                    FIELD_OUTCOME to null,
                    // Üzerinde çalışılan görev
                    FIELD_TASK_ID to taskId
                )
            )
            // Profil bu seansı göstersin; arkadaşlar "çalışıyor" bilgisini başlangıç ve süreden hesaplar
            transaction.update(
                // Profil adresi
                userReference,
                // Alanlar
                mapOf(
                    // Açık seans
                    FIELD_OPEN_SESSION to sessionId,
                    // Seansın başlangıcı sunucu saatiyle (kural request.time ile aynı olmasını ister)
                    FirestoreProfileDataSource.FIELD_FOCUS_STARTED_AT to FieldValue.serverTimestamp(),
                    // Planlanan süre (kural seansın süresiyle aynı olmasını ister)
                    FirestoreProfileDataSource.FIELD_FOCUS_PLANNED_MINUTES to plannedMinutes.toLong()
                )
            )
            // Açıldı
            OpenOutcome.Opened
        }.await()
    }

    // Açık seansı kapatır ve puanı ekler. day: işlemin Türkiye günü (kuraldaki today() ile aynı olmalı).
    suspend fun closeSession(
        // Kullanıcı
        uid: String,
        // Seans
        sessionId: String,
        // Sonuç
        outcome: SessionOutcome,
        // Hak edilen puan
        earnedPoints: Int,
        // Seans açıldığından beri geçen süre
        sinceOpenMillis: Long,
        // Gün numarası
        day: Long,
        // Telefon saatine bağlı unvanlar (Çınar, Yılbaşı Kuşu) eklensin mi; kural reddederse bunlar olmadan tekrar denenir
        clockTitles: Boolean = true,
        // Ateşböceği için denenecek ortak oda üyesi (yoksa null; kural reddederse bu da olmadan tekrar denenir)
        firefly: FireflyCandidate? = null
    ): CloseOutcome {
        // Profilin adresi
        val userReference = user(uid)
        // Seansın adresi
        val sessionReference = sessions(uid).document(sessionId)
        // Transaction
        return firestore.runTransaction { transaction ->
            // Profili sunucudan oku
            val profile = transaction.get(userReference)
            // Bu seans artık açık değilse (zaten kapatıldıysa) bir şey yazma
            if (profile.getString(FIELD_OPEN_SESSION) != sessionId) return@runTransaction CloseOutcome.NotOpen
            // Seansın başlangıcı ve süresi: profilde varsa oradan (okuma yok), yoksa (eski sürümde açılmış seans) seanstan
            val profileStart = profile.getTimestamp(FirestoreProfileDataSource.FIELD_FOCUS_STARTED_AT)
            // Profildeki planlanan süre
            val profilePlanned = (profile.get(FirestoreProfileDataSource.FIELD_FOCUS_PLANNED_MINUTES) as? Number)?.toInt()
            // Profilde yoksa seansı oku (transaction'da okumalar yazmalardan önce yapılmalı)
            val session = if (profileStart == null || profilePlanned == null) transaction.get(sessionReference) else null
            // Başlangıç (sunucu saatinin kendisi; Ateşböceği alanı kuralda seansın başlangıcıyla birebir karşılaştırılır)
            val startedAt = profileStart ?: session?.getTimestamp(FIELD_STARTED_AT)
            // Başlangıç (milisaniye)
            val startedAtMillis = startedAt?.toDate()?.time ?: 0L
            // Planlanan süre
            val plannedMinutes = profilePlanned ?: (session?.get(FIELD_PLANNED_MINUTES) as? Number)?.toInt() ?: 0
            // Bugünün sayaçları
            val counters = profile.dayCounters().on(day)
            // Tavandan önceki üst sınır (hak edilen ve geçen süre)
            val beforeCap = SessionPointsRules.awardedPoints(earnedPoints, sinceOpenMillis, counters.copy(focusPoints = 0))
            // Verilecek puan
            val points = SessionPointsRules.awardedPoints(earnedPoints, sinceOpenMillis, counters)
            // Şu an (telefon saati)
            val nowMillis = System.currentTimeMillis()
            // Ateşböceği: puanlı seansta aday üyenin profilini sunucudan oku (1 okuma; okumalar yazmalardan önce olmalı)
            val partner = if (points > 0 && startedAt != null && firefly != null) transaction.get(user(firefly.partnerUid)) else null
            // Üyenin odağıyla en az 16 dakika üst üste geldi mi (kural 15 dakika ister)
            val fireflyCounts = partner != null && FireflyRules.partnerSpan(partner.readCurrentFocus(), partner.readLastFocus(), nowMillis)
                // Üyenin aralığı varsa benimkiyle karşılaştır
                ?.let { span -> FireflyRules.isSafeOverlap(FocusSpan(startedAtMillis, nowMillis), span) } == true
            // Seansı kapat
            transaction.update(
                // Seans adresi
                sessionReference,
                // Alanlar
                mapOf(
                    // Bitiş sunucu saatiyle
                    FIELD_ENDED_AT to FieldValue.serverTimestamp(),
                    // Puan
                    FIELD_POINTS to points.toLong(),
                    // Sonuç
                    FIELD_OUTCOME to outcome.name
                )
            )
            // Profilde yazılacak alanlar (üç sayaç da her zaman yazılır, kural hepsini bekler)
            val profileUpdate = mutableMapOf<String, Any?>(
                // Açık seans kalmadı
                FIELD_OPEN_SESSION to null,
                // Toplam puan tam bu seansın puanı kadar artar
                FIELD_TOTAL_POINTS to profile.number(FIELD_TOTAL_POINTS, 0L) + points,
                // Gün
                FIELD_POINTS_DAY to day,
                // Günün odak puanı
                FIELD_DAY_FOCUS_POINTS to (counters.focusPoints + points).toLong(),
                // Günün görev puanı (değişmez, yeni günse 0)
                FIELD_DAY_TASK_POINTS to counters.taskPoints.toLong(),
                // Seans bitti: "çalışıyor" bilgisi silinir
                FirestoreProfileDataSource.FIELD_FOCUS_STARTED_AT to FieldValue.delete(),
                // Planlanan süre de silinir
                FirestoreProfileDataSource.FIELD_FOCUS_PLANNED_MINUTES to FieldValue.delete()
            )
            // Seans kapanmadan önceki seri
            val streakBefore = profile.readStreak()
            // Seans puan kazandırdıysa bugün seride sayılır (puansız seans seriye dokunmaz, kural da buna izin vermez)
            val streakAfter = if (points > 0) StreakRules.afterScoringFocus(current = streakBefore, today = day) else streakBefore
            // Puanlı seans
            if (points > 0) {
                // Serinin uzunluğu
                profileUpdate[FirestoreProfileDataSource.FIELD_STREAK_DAYS] = streakAfter.days.toLong()
                // Serinin son sayılan günü (bugün)
                profileUpdate[FirestoreProfileDataSource.FIELD_STREAK_LAST_DAY] = day
            }
            // Unvan sayaçlarının yeni hali (puansız seans dokunmaz)
            val titleCounters = TitleRules.afterFocusClose(
                // Önceki sayaçlar
                before = profile.readTitleCounters(),
                // Seansın bilgileri
                facts = FocusCloseFacts(
                    // Puan
                    gain = points,
                    // Sonuç
                    outcome = outcome,
                    // Süre
                    plannedMinutes = plannedMinutes,
                    // Başlangıç
                    startedAtMillis = startedAtMillis,
                    // Önceki seri
                    previousStreak = streakBefore,
                    // Yeni seri
                    newStreakDays = streakAfter.days,
                    // Bugün
                    today = day
                )
            )
            // Ateşböceği sayılıyorsa sayaç bir artar
            val titleCountersAfter = if (fireflyCounts) {
                // Bir artmış sayaçlar
                titleCounters.counters.copy(fireflySessions = titleCounters.counters.fireflySessions + 1)
            } else {
                // Aynı sayaçlar
                titleCounters.counters
            }
            // Puanlı seansta sayaçları yaz
            if (points > 0) profileUpdate.putAll(titleCountersAfter.toFields(chainEndedNow = titleCounters.chainAdvanced))
            // Puanlı seansta son odağın aralığı (ortak odadaki üyeler Ateşböceği için buna bakar)
            if (points > 0 && startedAt != null) {
                // Başlangıç: seansın sunucudaki başlangıcının aynısı
                profileUpdate[FirestoreProfileDataSource.FIELD_LAST_FOCUS_STARTED_AT] = startedAt
                // Bitiş: şimdi (sunucu saati)
                profileUpdate[FirestoreProfileDataSource.FIELD_LAST_FOCUS_ENDED_AT] = FieldValue.serverTimestamp()
            }
            // Ateşböceği sayıldıysa kural hangi üyeyle hangi odada sayıldığını kontrol eder
            if (fireflyCounts && firefly != null) {
                // Sayaç
                profileUpdate[FirestoreProfileDataSource.FIELD_FIREFLY_SESSIONS] = titleCountersAfter.fireflySessions.toLong()
                // Üye, oda ve an (an her seferinde değiştiği için alan her artışta değişir)
                profileUpdate[FirestoreProfileDataSource.FIELD_FIREFLY_WITH] = mapOf(
                    // Üye
                    FIREFLY_UID to firefly.partnerUid,
                    // Oda
                    FIREFLY_ROOM to firefly.roomId,
                    // An (sunucu saati)
                    FIREFLY_AT to FieldValue.serverTimestamp()
                )
            }
            // Toplam puan
            val totalBefore = profile.number(FIELD_TOTAL_POINTS, 0L)
            // Şu an (telefon saati)
            val now = nowMillis
            // Yeni kazanılan unvanlar: sayaçlara bağlı olanlar ve bu seansın olayları
            val newTitles = TitleRules.counterTitles(titleCountersAfter, streakAfter.days, profile.createdAtMillis(), now) +
                // Ayı ve Yılbaşı Kuşu
                TitleRules.focusEventTitles(points, streakBefore.lastDay, day, now) +
                // Pi
                TitleRules.pointsEventTitles(totalBefore, totalBefore + points) +
                // Başlangıç unvanları (seri, toplam puan ve sayaçlar seans sonrası haliyle)
                TitleRules.starterTitles(titleCountersAfter, streakAfter, totalBefore + points)
            // Unvanları yaz (yeni bir şey yoksa alan değişmez)
            profile.titleUpdate(newTitles, clockTitles)?.let { profileUpdate[FirestoreProfileDataSource.FIELD_TITLES] = it }
            // Profili güncelle
            transaction.update(userReference, profileUpdate)
            // Kapandı
            CloseOutcome.Closed(points = points, cappedByDay = points < beforeCap)
        }.await()
    }

    // Görevi tamamlar ve ilk kez tamamlanıyorsa 5 puan verir. Şartlar tutmazsa hiçbir şey yazmaz.
    // clockTitles: telefon saatine bağlı unvanlar eklensin mi (kural reddederse bunlar olmadan tekrar denenir)
    suspend fun completeTaskWithReward(uid: String, containerId: String, itemId: String, day: Long, clockTitles: Boolean = true): Boolean {
        // Profilin adresi
        val userReference = user(uid)
        // Görevin adresi
        val itemReference = firestore.collection(FirestoreContainerDataSource.CONTAINERS).document(containerId)
            // Ögeler alt koleksiyonu
            .collection(FirestoreContainerDataSource.ITEMS).document(itemId)
        // Transaction
        return firestore.runTransaction { transaction ->
            // Görevi sunucudan oku (transaction'da tüm okumalar yazmalardan önce)
            val item = transaction.get(itemReference)
            // Profili sunucudan oku
            val profile = transaction.get(userReference)
            // Bugünün sayaçları
            val counters = profile.dayCounters().on(day)
            // Puan alabilir mi
            val eligible = item.exists()
                // Görev olmalı
                && item.getString(FirestoreContainerDataSource.FIELD_TYPE) == FirestoreContainerDataSource.TYPE_TASK
                // Kendi görevi
                && item.getString(FirestoreContainerDataSource.FIELD_OWNER_ID) == uid
                // Henüz yapılmamış
                && item.getBoolean(FirestoreContainerDataSource.FIELD_DONE) == false
                // Daha önce puan almamış
                && item.getBoolean(FIELD_POINTS_AWARDED) != true
                // Günlük görev tavanı dolmamış
                && counters.taskPoints + PointLimits.TASK_REWARD <= PointLimits.DAILY_TASK_CAP
            // Alamıyorsa hiçbir şey yazma
            if (!eligible) return@runTransaction false
            // Görevi tamamla ve puan alındı diye işaretle
            transaction.update(
                // Görev adresi
                itemReference,
                // Alanlar
                mapOf(
                    // Tamamlandı
                    FirestoreContainerDataSource.FIELD_DONE to true,
                    // Tamamlanma sunucu saatiyle
                    FirestoreContainerDataSource.FIELD_DONE_AT to FieldValue.serverTimestamp(),
                    // Güncelleme sunucu saatiyle
                    FirestoreContainerDataSource.FIELD_UPDATED_AT to FieldValue.serverTimestamp(),
                    // Bir daha puan vermez
                    FIELD_POINTS_AWARDED to true
                )
            )
            // Profile 5 puan ekle; puan veren görev de yazılır (kural bu görevi bulup kontrol eder)
            transaction.update(
                // Profil adresi
                userReference,
                // Ortak puan alanları ve puan veren görev
                taskRewardProfileFields(profile, counters, day, clockTitles, starterHasTaskReward = true) +
                    // Görevin yeri
                    (FIELD_LAST_TASK_REWARD to mapOf(REWARD_CONTAINER_ID to containerId, REWARD_ITEM_ID to itemId))
            )
            // Verildi
            true
        }.await()
    }

    // Ortak pano görevini puanla tamamlamayı dener. Tek transaction'da görevi tamamlar ve profile 5 puan ekler.
    // Şartlar (kurallarla aynı): ilk tamamlama, başkasının eklediği görev, en az 30 dakika önce eklenmiş, günlük görev
    // tavanı dolmamış. Şart tutmazsa hiçbir şey yazmaz ve false döner (görev sonra puansız tamamlanır).
    suspend fun completeBoardTodoWithReward(uid: String, roomId: String, todoId: String, day: Long, clockTitles: Boolean = true): Boolean {
        // Kişisel konteyner bu işleme giremez
        require(!ContainerIds.isPersonal(roomId)) { "Personal container has no board" }
        // Profilin adresi
        val userReference = user(uid)
        // Görevin adresi
        val todoReference = firestore.collection(FirestoreContainerDataSource.CONTAINERS).document(roomId)
            // Pano görevleri
            .collection(FirestoreBoardDataSource.TODOS).document(todoId)
        // Transaction
        return firestore.runTransaction { transaction ->
            // Görevi sunucudan oku
            val todo = transaction.get(todoReference)
            // Profili sunucudan oku
            val profile = transaction.get(userReference)
            // Bugünün sayaçları
            val counters = profile.dayCounters().on(day)
            // Model (bozuksa puan yok)
            val model = todo.toBoardTodo() ?: return@runTransaction false
            // Puan alabilir mi (eklenme anı sunucudan; telefon saatine 1 dakika pay bırakılır)
            val eligible = todo.exists()
                // Görev şartları
                && BoardTodoRules.canEarnPoints(model, uid, System.currentTimeMillis())
                // Günlük görev tavanı dolmamış
                && counters.taskPoints + PointLimits.TASK_REWARD <= PointLimits.DAILY_TASK_CAP
            // Alamıyorsa hiçbir şey yazma
            if (!eligible) return@runTransaction false
            // Görevi tamamla ve puan verdi diye işaretle
            transaction.update(
                // Görev adresi
                todoReference,
                // Alanlar
                mapOf(
                    // Tamamlandı
                    FirestoreBoardDataSource.FIELD_DONE to true,
                    // Tamamlayan
                    FirestoreBoardDataSource.FIELD_DONE_BY to uid,
                    // Tamamlanma sunucu saatiyle
                    FirestoreBoardDataSource.FIELD_DONE_AT to FieldValue.serverTimestamp(),
                    // Güncelleme sunucu saatiyle
                    FirestoreBoardDataSource.FIELD_UPDATED_AT to FieldValue.serverTimestamp(),
                    // Bir daha puan vermez
                    FirestoreBoardDataSource.FIELD_POINTS_AWARDED to true
                )
            )
            // Profile 5 puan ekle; puan veren pano görevi de yazılır
            transaction.update(
                // Profil adresi
                userReference,
                // Ortak puan alanları (İlk Adım unvanı sadece kişisel görevle alınır)
                taskRewardProfileFields(profile, counters, day, clockTitles, starterHasTaskReward = false) +
                    // Görevin yeri
                    (FIELD_LAST_BOARD_REWARD to mapOf(REWARD_ROOM_ID to roomId, REWARD_TODO_ID to todoId))
            )
            // Verildi
            true
        }.await()
    }

    // Görev puanında profile yazılan ortak alanlar: toplam puan, günlük sayaçlar, aktif gün ve yeni unvanlar
    private fun taskRewardProfileFields(
        // İşlemden önceki profil
        profile: DocumentSnapshot,
        // Bugünün sayaçları
        counters: DayCounters,
        // Gün
        day: Long,
        // Saate bağlı unvanlar denensin mi
        clockTitles: Boolean,
        // Başlangıç unvanlarında "puanlı görev var" sayılsın mı (İlk Adım)
        starterHasTaskReward: Boolean
    ): Map<String, Any?> {
        // Aktif gün sayacı
        val titleCounters = TitleRules.afterGain(profile.readTitleCounters(), PointLimits.TASK_REWARD, day)
        // Toplam puan
        val totalBefore = profile.number(FIELD_TOTAL_POINTS, 0L)
        // Yeni kazanılan unvanlar (Pi ve sayaçlara bağlı olanlar)
        val newTitles = TitleRules.pointsEventTitles(totalBefore, totalBefore + PointLimits.TASK_REWARD) +
            // Sayaçlar
            TitleRules.counterTitles(titleCounters, profile.readStreak().days, profile.createdAtMillis(), System.currentTimeMillis()) +
            // Başlangıç unvanları
            TitleRules.starterTitles(
                // Sayaçlar (kişisel görevde bu işlemle puanlı görev kaydı da oluşuyor)
                if (starterHasTaskReward) titleCounters.copy(hasTaskReward = true) else titleCounters,
                // Seri
                profile.readStreak(),
                // Yeni toplam
                totalBefore + PointLimits.TASK_REWARD
            )
        // Alanlar
        return listOfNotNull(
            // Yeni unvanlar varsa
            profile.titleUpdate(newTitles, clockTitles)?.let { FirestoreProfileDataSource.FIELD_TITLES to it }
        ).toMap() + mapOf(
            // Aktif günler
            FirestoreProfileDataSource.FIELD_ACTIVE_DAYS to titleCounters.activeDays.toLong(),
            // Son aktif gün
            FirestoreProfileDataSource.FIELD_ACTIVE_LAST_DAY to titleCounters.activeLastDay,
            // Toplam puan
            FIELD_TOTAL_POINTS to totalBefore + PointLimits.TASK_REWARD,
            // Gün
            FIELD_POINTS_DAY to day,
            // Günün odak puanı (değişmez, yeni günse 0)
            FIELD_DAY_FOCUS_POINTS to counters.focusPoints.toLong(),
            // Günün görev puanı
            FIELD_DAY_TASK_POINTS to (counters.taskPoints + PointLimits.TASK_REWARD).toLong()
        )
    }

    // Unvan sayaçlarını Firestore alanlarına çevirir. chainEndedNow: zincir uzadıysa bitiş sunucu saatiyle yazılır.
    private fun TitleCounters.toFields(chainEndedNow: Boolean): Map<String, Any?> = buildMap {
        // En uzun seri
        put(FirestoreProfileDataSource.FIELD_BEST_STREAK, bestStreak.toLong())
        // Anka işareti
        put(FirestoreProfileDataSource.FIELD_STREAK_COMEBACK, streakComeback)
        // Gece dakikaları
        put(FirestoreProfileDataSource.FIELD_NIGHT_MINUTES, nightMinutes)
        // Sabah dakikaları
        put(FirestoreProfileDataSource.FIELD_DAWN_MINUTES, dawnMinutes)
        // Odak zinciri
        put(FirestoreProfileDataSource.FIELD_FOCUS_CHAIN, focusChain.toLong())
        // Zincir uzadıysa bitişi sunucu saatiyle
        if (chainEndedNow) put(FirestoreProfileDataSource.FIELD_FOCUS_CHAIN_ENDED_AT, FieldValue.serverTimestamp())
        // Uzun odaklar
        put(FirestoreProfileDataSource.FIELD_LONG_SESSIONS, longSessions.toLong())
        // Aktif günler
        put(FirestoreProfileDataSource.FIELD_ACTIVE_DAYS, activeDays.toLong())
        // Son aktif gün
        put(FirestoreProfileDataSource.FIELD_ACTIVE_LAST_DAY, activeLastDay)
    }

    // Yeni unvanlar eklenmiş unvan listesi; yeni bir şey yoksa null (alan yazılmaz)
    private fun DocumentSnapshot.titleUpdate(newTitles: Set<Title>, clockTitles: Boolean): List<String>? {
        // Kazanılmış unvanlar
        val earned = readTitles().earned
        // Saate bağlı unvanlar istenmiyorsa çıkar, zaten kazanılanları çıkar
        val added = (if (clockTitles) newTitles else newTitles - TitleRules.CLOCK_SENSITIVE) - earned.toSet()
        // Yeni yoksa yazma
        if (added.isEmpty()) return null
        // Birleştirilmiş liste, adlarıyla
        return TitleRules.merge(earned, added).map { it.name }
    }

    // Profilin oluşturulma anı (milisaniye, yoksa null)
    private fun DocumentSnapshot.createdAtMillis(): Long? = getTimestamp(FirestoreProfileDataSource.FIELD_CREATED_AT)?.toDate()?.time

    // Profildeki günlük sayaçlar (alan yoksa veya bozuksa sıfır)
    private fun DocumentSnapshot.dayCounters(): DayCounters = DayCounters(
        // Gün
        day = number(FIELD_POINTS_DAY, -1L),
        // Odak puanı
        focusPoints = number(FIELD_DAY_FOCUS_POINTS, 0L).toInt(),
        // Görev puanı
        taskPoints = number(FIELD_DAY_TASK_POINTS, 0L).toInt()
    )

    // Sayı alanını okur; yoksa veya sayı değilse varsayılanı döner
    private fun DocumentSnapshot.number(field: String, default: Long): Long = (get(field) as? Number)?.toLong() ?: default

    // Profilin adresi
    private fun user(uid: String) = firestore.collection(FirestoreProfileDataSource.USERS).document(uid)

    // Kullanıcının seans koleksiyonu
    private fun sessions(uid: String) = user(uid).collection(SESSIONS)

    // Ateşböceği adayını sadece telefondaki önbellekten bulur (okuma maliyeti yok): kullanıcının ortak odalarındaki
    // üyelerden odağı benimkiyle en çok üst üste gelen. Önbellek boşsa veya kimse yoksa null.
    suspend fun findFireflyCandidate(uid: String, mine: FocusSpan, nowMillis: Long): FireflyCandidate? = try {
        // Kullanıcının ortak odaları (önbellekten)
        val rooms = firestore.collection(FirestoreContainerDataSource.CONTAINERS)
            // Üyesi olduğu
            .whereArrayContains(FirestoreContainerDataSource.FIELD_MEMBER_IDS, uid)
            // Önbellekten
            .get(Source.CACHE).await().documents
            // Silinmemiş ortak odalar
            .filter { room -> room.getString(FirestoreContainerDataSource.FIELD_TYPE) == FirestoreContainerDataSource.TYPE_PRIVATE &&
                room.getBoolean(FirestoreContainerDataSource.FIELD_DELETED) != true }
        // Her üyenin hangi odada olduğu (birden fazla ortak oda varsa ilk bulunan)
        val roomOf = linkedMapOf<String, String>()
        // Odaları gez
        rooms.forEach { room ->
            // Üyeler
            (room.get(FirestoreContainerDataSource.FIELD_MEMBER_IDS) as? List<*>)?.filterIsInstance<String>()
                // Kendisi hariç
                ?.filter { it != uid }
                // Henüz eklenmemişse ekle
                ?.forEach { member -> roomOf.putIfAbsent(member, room.id) }
        }
        // Üyelerin profilleri (önbellekten, 30'arlı)
        val profiles = roomOf.keys.chunked(WHERE_IN_LIMIT).flatMap { chunk ->
            // Profil sorgusu
            firestore.collection(FirestoreProfileDataSource.USERS).whereIn(FieldPath.documentId(), chunk).get(Source.CACHE).await().documents
        }
        // En çok üst üste gelen ve yeterli olan üye
        profiles.mapNotNull { profile ->
            // Üyenin aralığı
            val span = FireflyRules.partnerSpan(profile.readCurrentFocus(), profile.readLastFocus(), nowMillis) ?: return@mapNotNull null
            // Yeterliyse aday
            if (FireflyRules.isSafeOverlap(mine, span)) profile.id to FireflyRules.overlapMillis(mine, span) else null
        }
            // En uzun örtüşen
            .maxByOrNull { it.second }
            // Adaya çevir
            ?.let { (partnerUid, _) -> FireflyCandidate(partnerUid = partnerUid, roomId = roomOf.getValue(partnerUid)) }
    } catch (e: CancellationException) {
        // İptal yukarı iletilir
        throw e
    } catch (e: Exception) {
        // Önbellek okunamazsa aday yok
        null
    }

    // Alan adları
    private companion object {
        // whereIn sorgusunun alabileceği en fazla değer
        const val WHERE_IN_LIMIT = 30
        // Ateşböceği alanındaki üye
        const val FIREFLY_UID = "uid"
        // Ateşböceği alanındaki oda
        const val FIREFLY_ROOM = "roomId"
        // Ateşböceği alanındaki an
        const val FIREFLY_AT = "at"
        // Seans koleksiyonu
        const val SESSIONS = "sessions"
        // Profildeki açık seans
        const val FIELD_OPEN_SESSION = "openSession"
        // Profildeki toplam puan
        const val FIELD_TOTAL_POINTS = FirestoreProfileDataSource.FIELD_TOTAL_POINTS
        // Profildeki gün numarası
        const val FIELD_POINTS_DAY = "pointsDay"
        // Profildeki günün odak puanı
        const val FIELD_DAY_FOCUS_POINTS = "dayFocusPoints"
        // Profildeki günün görev puanı
        const val FIELD_DAY_TASK_POINTS = "dayTaskPoints"
        // Profildeki son puan veren görev
        const val FIELD_LAST_TASK_REWARD = "lastTaskReward"
        // Puan veren son pano görevi (kural bu görevi bulup kontrol eder)
        const val FIELD_LAST_BOARD_REWARD = "lastBoardReward"
        // Pano ödülündeki oda alanı
        const val REWARD_ROOM_ID = "roomId"
        // Pano ödülündeki görev alanı
        const val REWARD_TODO_ID = "todoId"
        // Son puan veren görevin konteyneri
        const val REWARD_CONTAINER_ID = "containerId"
        // Son puan veren görevin kimliği
        const val REWARD_ITEM_ID = "itemId"
        // Görevdeki puan alındı alanı
        const val FIELD_POINTS_AWARDED = "pointsAwarded"
        // Seanstaki planlanan süre
        const val FIELD_PLANNED_MINUTES = "plannedMinutes"
        // Seanstaki başlangıç
        const val FIELD_STARTED_AT = "startedAt"
        // Seanstaki bitiş
        const val FIELD_ENDED_AT = "endedAt"
        // Seanstaki puan
        const val FIELD_POINTS = "points"
        // Seanstaki sonuç
        const val FIELD_OUTCOME = "outcome"
        // Seanstaki görev
        const val FIELD_TASK_ID = "taskId"
    }
}

// Ateşböceği için denenecek ortak oda üyesi
data class FireflyCandidate(
    // Üyenin kimliği
    val partnerUid: String,
    // İkisinin birlikte üye olduğu ortak oda
    val roomId: String
)

// Seans açma denemesinin sonucu
sealed interface OpenOutcome {
    // Açıldı
    data object Opened : OpenOutcome

    // Kapatılamamış eski bir seans var, önce o kapatılmalı
    data class Stale(val sessionId: String) : OpenOutcome
}

// Seans kapatma denemesinin sonucu
sealed interface CloseOutcome {
    // Kapandı
    data class Closed(val points: Int, val cappedByDay: Boolean) : CloseOutcome

    // Seans açık değildi
    data object NotOpen : CloseOutcome
}
