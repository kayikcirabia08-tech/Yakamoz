package com.rabis.yakamoz.feature.social

import androidx.annotation.StringRes
import com.rabis.yakamoz.R
import com.rabis.yakamoz.domain.model.AddFriendResult
import com.rabis.yakamoz.domain.model.NudgeMessage
import com.rabis.yakamoz.domain.model.NudgeResult

// Dürtme mesajının ekranda görünen metni (alıcının dilinde)
@StringRes
fun NudgeMessage.textRes(): Int = when (this) {
    // "Hadi, birlikte çalışalım!"
    NudgeMessage.STUDY_TOGETHER -> R.string.nudge_message_study_together
    // "Başarabilirsin, devam et!"
    NudgeMessage.YOU_GOT_THIS -> R.string.nudge_message_you_got_this
    // "Mola bitti, masana dön!"
    NudgeMessage.BACK_TO_DESK -> R.string.nudge_message_back_to_desk
    // "Seninle gurur duyuyorum!"
    NudgeMessage.PROUD_OF_YOU -> R.string.nudge_message_proud_of_you
}

// Kodla ekleme sonucunun mesajı (sınır mesajı sayı aldığı için ayrıca biçimlenir)
@StringRes
fun AddFriendResult.messageRes(): Int = when (this) {
    // İstek gönderildi
    AddFriendResult.SENT -> R.string.friends_add_sent
    // Gelen istek kabul edildi
    AddFriendResult.ACCEPTED_INCOMING -> R.string.friends_add_accepted
    // Kod bulunamadı
    AddFriendResult.NOT_FOUND -> R.string.friends_add_not_found
    // Kendi kodu
    AddFriendResult.SELF -> R.string.friends_add_self
    // Zaten arkadaşlar
    AddFriendResult.ALREADY_FRIENDS -> R.string.friends_add_already_friends
    // Zaten istek gönderilmiş
    AddFriendResult.ALREADY_REQUESTED -> R.string.friends_add_already_requested
    // Sınır doldu
    AddFriendResult.LIMIT_REACHED -> R.string.friends_limit_reached
    // Bir saat dolmadı
    AddFriendResult.TOO_SOON -> R.string.friends_add_too_soon
    // Hata
    AddFriendResult.FAILED -> R.string.friends_action_failed
}

// Dürtme sonucunun mesajı
@StringRes
fun NudgeResult.messageRes(): Int = when (this) {
    // Gönderildi
    NudgeResult.SENT -> R.string.nudge_sent
    // Bir saat dolmadı
    NudgeResult.TOO_SOON -> R.string.nudge_too_soon
    // Günlük hak doldu
    NudgeResult.DAILY_LIMIT -> R.string.nudge_daily_limit
    // Hata
    NudgeResult.FAILED -> R.string.nudge_failed
}
