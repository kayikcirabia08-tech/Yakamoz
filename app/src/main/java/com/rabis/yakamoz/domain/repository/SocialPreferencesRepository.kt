package com.rabis.yakamoz.domain.repository

import kotlinx.coroutines.flow.Flow

// Sosyal özelliklerin telefonda tutulan ayarları: bildirim düğmeleri ve sessize alınan arkadaşlar.
// Sunucuya yazılmaz; başka bir telefonda ayrıca ayarlanır.
interface SocialPreferencesRepository {

    // Uygulama kapalıyken dürtme bildirimi gösterilsin mi
    val nudgeNotificationsEnabled: Flow<Boolean>

    // Uygulama kapalıyken arkadaşlık isteği bildirimi gösterilsin mi
    val requestNotificationsEnabled: Flow<Boolean>

    // Dürtme bildirimlerini aç veya kapat
    suspend fun setNudgeNotificationsEnabled(enabled: Boolean)

    // İstek bildirimlerini aç veya kapat
    suspend fun setRequestNotificationsEnabled(enabled: Boolean)

    // Kullanıcının dürtmelerini sessize aldığı arkadaşlar
    fun mutedUids(uid: String): Flow<Set<String>>

    // Bir arkadaşın dürtmelerini sessize al veya sesini aç
    suspend fun setMuted(uid: String, otherUid: String, muted: Boolean)
}
