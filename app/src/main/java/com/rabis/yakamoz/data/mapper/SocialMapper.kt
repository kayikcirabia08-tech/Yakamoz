package com.rabis.yakamoz.data.mapper

import com.google.firebase.firestore.DocumentSnapshot
import com.rabis.yakamoz.data.remote.FirestoreSocialDataSource
import com.rabis.yakamoz.domain.model.Friendship
import com.rabis.yakamoz.domain.model.FriendshipStatus
import com.rabis.yakamoz.domain.model.Element
import com.rabis.yakamoz.domain.model.Nudge
import com.rabis.yakamoz.domain.model.InboxKind
import com.rabis.yakamoz.domain.model.NudgeMessage

// Arkadaşlık kaydını kullanıcının gözünden modele çevirir. Kayıt bozuksa (karşı taraf veya durum yoksa) null.
fun DocumentSnapshot.toFriendship(myUid: String): Friendship? {
    // İki kişinin kimlikleri
    val members = (get(FirestoreSocialDataSource.FIELD_MEMBER_IDS) as? List<*>)?.filterIsInstance<String>() ?: return null
    // Karşı taraf: listede kullanıcı olmayan kimlik
    val otherUid = members.firstOrNull { it != myUid } ?: return null
    // Durum, tanınmazsa kayıt atlanır
    val status = FriendshipStatus.entries.firstOrNull { it.name == getString(FirestoreSocialDataSource.FIELD_STATUS) } ?: return null
    // İsteği gönderen
    val requester = getString(FirestoreSocialDataSource.FIELD_REQUESTER_ID)
    // Modeli oluştur: isteği karşı taraf gönderdiyse gelen istek
    return Friendship(otherUid = otherUid, status = status, incoming = requester == otherUid)
}

// Gelen kutusu dokümanını modele çevirir. Doküman adı gönderenin kimliğidir; teşekkür notunda kimliğin sonunda
// "_thanks" vardır. Bozuksa veya tanınmazsa null.
fun DocumentSnapshot.toNudge(): Nudge? {
    // Tür (alanı olmayan eski dokümanlar dürtmedir), tanınmazsa atla
    val kind = InboxKind.entries.firstOrNull { it.name == (getString(FirestoreSocialDataSource.FIELD_KIND) ?: InboxKind.NUDGE.name) } ?: return null
    // Teşekkür dokümanı mı (adın sonu)
    val thanksDocument = id.endsWith(FirestoreSocialDataSource.THANKS_SUFFIX)
    // Tür ile doküman adı uyuşmuyorsa atla (teşekkür sadece kendi dokümanında olur)
    if ((kind == InboxKind.THANKS) != thanksDocument) return null
    // Davet notu mu (doküman adı {gönderen}_invite_{oda})
    val inviteDocument = id.contains(FirestoreSocialDataSource.INVITE_INFIX)
    // Tür ve doküman adı uyuşmuyorsa bozuk say
    if ((kind == InboxKind.INVITE) != inviteDocument) return null
    // Davetteki oda (sadece davette)
    val roomId = if (inviteDocument) getString(FirestoreSocialDataSource.FIELD_ROOM_ID) ?: return null else null
    // Gönderenin kimliği: ekler çıkarılmış doküman adı
    val fromUid = when {
        // Teşekkür
        thanksDocument -> id.removeSuffix(FirestoreSocialDataSource.THANKS_SUFFIX)
        // Davet
        inviteDocument -> id.substringBefore(FirestoreSocialDataSource.INVITE_INFIX)
        // Dürtme ve istek
        else -> id
    }
    // Mesaj (sadece dürtmede)
    val message = NudgeMessage.entries.firstOrNull { it.name == getString(FirestoreSocialDataSource.FIELD_MESSAGE) }
    // Dürtmenin mesajı tanınmazsa atla (eski sürümde olmayan bir mesaj olabilir)
    if (kind == InboxKind.NUDGE && message == null) return null
    // Gönderilme anı, yoksa atla
    val sentAt = getTimestamp(FirestoreSocialDataSource.FIELD_SENT_AT) ?: return null
    // Modeli oluştur
    return Nudge(
        // Doküman adı gönderenin kimliği (teşekkürde sonundaki ek silinir)
        fromUid = fromUid,
        // Gönderenin takma adı
        fromNick = getString(FirestoreSocialDataSource.FIELD_FROM_NICK).orEmpty(),
        // Tür
        kind = kind,
        // Mesaj
        message = message,
        // Gönderilme anı
        sentAtMillis = sentAt.toDate().time,
        // Gönderenin elementi (tanınmazsa null)
        fromElement = Element.entries.firstOrNull { it.name == getString(FirestoreSocialDataSource.FIELD_FROM_ELEMENT) },
        // Gönderenin avatarı (yoksa null)
        fromAvatar = readAvatarField(FirestoreSocialDataSource.FIELD_FROM_AVATAR),
        // Oda (sadece davette)
        roomId = roomId,
        // Oda adı (sadece davette)
        roomName = if (inviteDocument) getString(FirestoreSocialDataSource.FIELD_ROOM_NAME).orEmpty() else null
    )
}
