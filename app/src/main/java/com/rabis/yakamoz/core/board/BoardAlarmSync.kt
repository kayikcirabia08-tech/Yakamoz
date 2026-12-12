package com.rabis.yakamoz.core.board

import com.rabis.yakamoz.data.local.BoardAlarmState
import com.rabis.yakamoz.data.local.BoardAlarmStore
import com.rabis.yakamoz.domain.model.BoardEvent
import com.rabis.yakamoz.domain.model.BoardReminder
import com.rabis.yakamoz.domain.model.ContainerIds
import com.rabis.yakamoz.domain.model.SharedRoom
import com.rabis.yakamoz.domain.repository.AuthRepository
import com.rabis.yakamoz.domain.repository.BoardRepository
import com.rabis.yakamoz.domain.usecase.BoardAlarmRules
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

// Pano alarmlarını telefonda güncel tutar. Sunucu kullanılmaz: her telefon kendi alarmlarını hesaplar ve kurar.
// Okuma maliyetini düşük tutmak için etkinlikler sadece odanın alarmsChangedAt değeri son senkrondan beri değiştiyse okunur.
// Pano ekranı açıkken zaten dinlenen veriyle (okuma harcamadan) da güncellenir.
@Singleton
class BoardAlarmSync @Inject constructor(
    // Oturumdaki kullanıcı (telefon yeniden başlayınca)
    private val authRepository: AuthRepository,
    // Etkinlik ve hatırlatmaları okumak için
    private val boardRepository: BoardRepository,
    // Telefondaki kayıt
    private val store: BoardAlarmStore,
    // Alarm servisi
    private val scheduler: BoardAlarmScheduler
) {

    // Aynı anda tek güncelleme (kayıt karışmasın)
    private val mutex = Mutex()

    // Pano ekranının dinlediği veriyle bir odanın alarmlarını günceller (okuma yok)
    suspend fun applyRoom(uid: String, room: SharedRoom, events: List<BoardEvent>, reminders: List<BoardReminder>) = mutex.withLock {
        // Kayıt
        val state = store.read(uid)
        // Güncel hal
        store.write(uid, replaceRoom(uid, state, room, events, reminders))
    }

    // Oda listesine göre alarmları senkronlar: listede olmayan odaların alarmları kaldırılır, alarmı değişen odaların
    // etkinlikleri okunur. Değişiklik yoksa hiç okuma yapılmaz.
    suspend fun syncRooms(uid: String, rooms: List<SharedRoom>) = mutex.withLock {
        // Silinmemiş ortak odalar (kişisel konteyner hiçbir koşulda girmez)
        val active = rooms.filter { !it.deleted && !ContainerIds.isPersonal(it.id) }
        // Etkin odaların kimlikleri
        val activeIds = active.map { it.id }.toSet()
        // Kayıt
        var state = store.read(uid)
        // Artık üyesi olunmayan odaların alarmlarını kaldır
        state.alarms.filter { it.roomId !in activeIds }.forEach(scheduler::cancel)
        // Kaydı temizle
        state = state.copy(alarms = state.alarms.filter { it.roomId in activeIds }, syncedChanges = state.syncedChanges.filterKeys { it in activeIds })
        // Alarmı değişen odalar
        active.forEach { room ->
            // Son değişiklik (hiç değişmediyse 0)
            val changed = room.alarmsChangedAtMillis ?: 0L
            // Senkronlu mu
            if (state.syncedChanges[room.id] == changed) return@forEach
            // Panoda hiç tarihli şey olmadıysa okumadan senkronlu say
            if (changed == 0L) {
                // Kaydet
                state = state.copy(syncedChanges = state.syncedChanges + (room.id to 0L))
                // Sonraki oda
                return@forEach
            }
            // Etkinlik ve hatırlatmaları oku (okunamazsa bir dahaki senkronda tekrar denenir)
            val (events, reminders) = boardRepository.fetchAlarmSources(room.id, System.currentTimeMillis()) ?: return@forEach
            // Odanın alarmlarını yenile
            state = replaceRoom(uid, state, room, events, reminders)
        }
        // Kaydet
        store.write(uid, state)
    }

    // Telefon yeniden başlayınca saklanan gelecek alarmları tekrar kurar (okuma yok)
    suspend fun rescheduleStored() = mutex.withLock {
        // Oturumdaki kullanıcı yoksa dur
        val uid = authRepository.currentUser.first()?.uid ?: return@withLock
        // Şu an
        val now = System.currentTimeMillis()
        // Kayıt
        val state = store.read(uid)
        // Gelecektekiler
        val future = state.alarms.filter { it.triggerAtMillis > now }
        // Kur
        future.forEach(scheduler::schedule)
        // Geçmişte kalanları kayıttan at
        store.write(uid, state.copy(alarms = future))
    }

    // Bir odanın alarmlarını yeniden hesaplar: eskilerin yenide olmayanları kaldırılır, yeniler kurulur
    private fun replaceRoom(uid: String, state: BoardAlarmState, room: SharedRoom, events: List<BoardEvent>, reminders: List<BoardReminder>): BoardAlarmState {
        // Şu an
        val now = System.currentTimeMillis()
        // Yeni alarmlar
        val planned = BoardAlarmRules.plan(room.id, room.name, uid, events, reminders, now, ZoneId.systemDefault())
        // Yeni anahtarlar
        val plannedKeys = planned.map { it.key }.toSet()
        // Bu odanın eski alarmlarından artık olmayanları kaldır
        state.alarms.filter { it.roomId == room.id && it.key !in plannedKeys }.forEach(scheduler::cancel)
        // Yenileri kur (aynı anahtar eskisinin yerine geçer)
        planned.forEach(scheduler::schedule)
        // Yeni kayıt: diğer odaların gelecekteki alarmları ve bu odanın yenileri
        return state.copy(
            // Alarmlar
            alarms = state.alarms.filter { it.roomId != room.id && it.triggerAtMillis > now } + planned,
            // Senkron bilgisi
            syncedChanges = state.syncedChanges + (room.id to (room.alarmsChangedAtMillis ?: 0L))
        )
    }
}
