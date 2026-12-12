package com.rabis.yakamoz.core.social

import android.content.Intent
import com.rabis.yakamoz.domain.model.Avatar
import com.rabis.yakamoz.domain.model.AvatarAccessory
import com.rabis.yakamoz.domain.model.AvatarExpression
import com.rabis.yakamoz.domain.model.AvatarEyes
import com.rabis.yakamoz.domain.model.AvatarTone
import com.rabis.yakamoz.domain.model.Element
import com.rabis.yakamoz.domain.model.InboxKind
import com.rabis.yakamoz.domain.model.Nudge
import com.rabis.yakamoz.domain.model.NudgeMessage

// Bildirime dokununca açılacak dürtme gösteriminin bilgileri niyetin (Intent) içinde taşınır.
// Arka plan kontrolü notu zaten okuduğu ve "görüldü" saydığı için uygulama açılınca ayrıca okuma yapılmaz.
object NudgeIntent {

    // Niyette dürtme olduğunu gösteren işaret
    private const val EXTRA_FROM_UID = "com.rabis.yakamoz.extra.NUDGE_FROM_UID"
    // Gönderenin takma adı
    private const val EXTRA_FROM_NICK = "com.rabis.yakamoz.extra.NUDGE_FROM_NICK"
    // Tür
    private const val EXTRA_KIND = "com.rabis.yakamoz.extra.NUDGE_KIND"
    // Mesaj
    private const val EXTRA_MESSAGE = "com.rabis.yakamoz.extra.NUDGE_MESSAGE"
    // Gönderilme anı
    private const val EXTRA_SENT_AT = "com.rabis.yakamoz.extra.NUDGE_SENT_AT"
    // Element
    private const val EXTRA_ELEMENT = "com.rabis.yakamoz.extra.NUDGE_ELEMENT"
    // Avatarın parçaları
    private const val EXTRA_TONE = "com.rabis.yakamoz.extra.NUDGE_TONE"
    private const val EXTRA_EYES = "com.rabis.yakamoz.extra.NUDGE_EYES"
    private const val EXTRA_EXPRESSION = "com.rabis.yakamoz.extra.NUDGE_EXPRESSION"
    private const val EXTRA_ACCESSORY = "com.rabis.yakamoz.extra.NUDGE_ACCESSORY"

    // Notu niyete yazar
    fun write(intent: Intent, nudge: Nudge): Intent = intent.apply {
        // Gönderen
        putExtra(EXTRA_FROM_UID, nudge.fromUid)
        // Takma ad
        putExtra(EXTRA_FROM_NICK, nudge.fromNick)
        // Tür
        putExtra(EXTRA_KIND, nudge.kind.name)
        // Mesaj (varsa)
        nudge.message?.let { putExtra(EXTRA_MESSAGE, it.name) }
        // An
        putExtra(EXTRA_SENT_AT, nudge.sentAtMillis)
        // Element (varsa)
        nudge.fromElement?.let { putExtra(EXTRA_ELEMENT, it.name) }
        // Avatar (varsa)
        nudge.fromAvatar?.let { avatar ->
            // Ton
            putExtra(EXTRA_TONE, avatar.tone.name)
            // Göz
            putExtra(EXTRA_EYES, avatar.eyes.name)
            // İfade
            putExtra(EXTRA_EXPRESSION, avatar.expression.name)
            // Aksesuar
            putExtra(EXTRA_ACCESSORY, avatar.accessory.name)
        }
    }

    // Niyetteki notu okur ve niyetten siler (aynı not ikinci kez gösterilmesin). Not yoksa null.
    fun take(intent: Intent?): Nudge? {
        // Gönderen yoksa niyette not yok
        val fromUid = intent?.getStringExtra(EXTRA_FROM_UID) ?: return null
        // Tür, tanınmazsa yok say
        val kind = InboxKind.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_KIND) }
        // Avatar parçaları
        val tone = AvatarTone.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_TONE) }
        val eyes = AvatarEyes.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_EYES) }
        val expression = AvatarExpression.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_EXPRESSION) }
        val accessory = AvatarAccessory.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_ACCESSORY) }
        // Not
        val nudge = kind?.let {
            Nudge(
                // Gönderen
                fromUid = fromUid,
                // Takma ad
                fromNick = intent.getStringExtra(EXTRA_FROM_NICK).orEmpty(),
                // Tür
                kind = it,
                // Mesaj
                message = NudgeMessage.entries.firstOrNull { message -> message.name == intent.getStringExtra(EXTRA_MESSAGE) },
                // An
                sentAtMillis = intent.getLongExtra(EXTRA_SENT_AT, 0L),
                // Element
                fromElement = Element.entries.firstOrNull { element -> element.name == intent.getStringExtra(EXTRA_ELEMENT) },
                // Avatar: dört parça da varsa
                fromAvatar = if (tone != null && eyes != null && expression != null && accessory != null) Avatar(tone, eyes, expression, accessory) else null
            )
        }
        // Niyetten sil
        intent.removeExtra(EXTRA_FROM_UID)
        // Not
        return nudge
    }
}
