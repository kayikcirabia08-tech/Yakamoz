package com.rabis.yakamoz.domain.repository

import com.rabis.yakamoz.domain.model.Nudge
import com.rabis.yakamoz.domain.model.NudgeMessage
import com.rabis.yakamoz.domain.model.NudgeResult
import kotlinx.coroutines.flow.Flow

// Dürtme işlemlerinin arayüzü. Firestore'u bilmez.
// "Görüldü" anı telefonda tutulur: uygulama içinde gösterilen veya bildirimle haber verilen dürtme bir daha gösterilmez.
interface NudgeRepository {

    // Arkadaşa dürtme gönderir (aynı kişiye saatte en fazla bir tane, kurallar zorlar)
    suspend fun send(fromUid: String, fromNick: String, toUid: String, message: NudgeMessage): NudgeResult

    // Dürtme gönderen arkadaşa hazır teşekkür notu gönderir. Kurallar: arkadaş olmalı, son 24 saatte ondan dürtme
    // gelmiş olmalı, her dürtmeye en fazla bir teşekkür ve günlük 10 hakkından biri kullanılır.
    // Zaten teşekkür edildiyse veya süresi geçtiyse TOO_SOON.
    suspend fun sendThanks(fromUid: String, fromNick: String, toUid: String): NudgeResult

    // Henüz görülmemiş dürtmeleri canlı yayar (uygulama açıkken). Hata olursa akış sessizce boş kalır.
    fun observeUnseen(uid: String): Flow<List<Nudge>>

    // Henüz görülmemiş dürtmeleri sunucudan bir kez okur (arka plan kontrolü). Okunamazsa null.
    suspend fun fetchUnseen(uid: String): List<Nudge>?

    // Verilen ana kadar gelen dürtmeleri görüldü say
    suspend fun markSeen(uid: String, upToMillis: Long)
}
