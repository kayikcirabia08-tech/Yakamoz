package com.rabis.yakamoz.core.social

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import com.rabis.yakamoz.MainActivity
import com.rabis.yakamoz.R
import com.rabis.yakamoz.domain.model.Nudge
import com.rabis.yakamoz.domain.model.InboxKind
import com.rabis.yakamoz.feature.social.textRes
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

// Dürtme bildirimleri. Uygulama kapalıyken arka plan kontrolü yeni bir dürtme bulursa telefonda yerel bildirim gösterir.
// Sunucudan bildirim gönderilmez (ücretsiz planda yok); bildirimi telefonun kendisi oluşturur.
@Singleton
class NudgeNotifications @Inject constructor(
    // Metinlere ve sistem servislerine ulaşmak için uygulama bağlamı
    @ApplicationContext private val context: Context
) {

    // Bildirim göndermek için
    private val manager = NotificationManagerCompat.from(context)

    // Gelen kutusundaki notu (dürtme veya arkadaşlık isteği) bildirim olarak gösterir. İzin yoksa sessizce vazgeçer.
    @SuppressLint("MissingPermission")
    fun show(nudge: Nudge) {
        // Android 13 ve üstünde izin gerekir, ayrıca kullanıcı bildirimleri kapatmış olabilir
        if (!canPost()) return
        // Kanallar yoksa oluştur
        ensureChannels()
        // İstek mi
        val isRequest = nudge.kind == InboxKind.REQUEST
        // Davet mi
        val isInvite = nudge.kind == InboxKind.INVITE
        // Başlık: "Ece seni dürttü", "Ece teşekkür etti" veya "Ece sana arkadaşlık isteği gönderdi"
        val title = context.getString(
            // Türe göre
            when (nudge.kind) {
                // İstek
                InboxKind.REQUEST -> R.string.request_notification_title
                // Davet
                InboxKind.INVITE -> R.string.invite_notification_title
                // Teşekkür
                InboxKind.THANKS -> R.string.thanks_notification_title
                // Dürtme
                InboxKind.NUDGE -> R.string.nudge_notification_title
            },
            // Gönderenin adı
            nudge.fromNick
        )
        // Metin: dürtmenin mesajı, teşekkür notu veya isteğin nasıl kabul edileceği
        val text = when (nudge.kind) {
            // İstek
            InboxKind.REQUEST -> context.getString(R.string.request_notification_body)
            // Davet: odanın adı ve nereden katılınacağı
            InboxKind.INVITE -> context.getString(R.string.invite_notification_body, nudge.roomName.orEmpty())
            // Teşekkür
            InboxKind.THANKS -> context.getString(R.string.thanks_message)
            // Dürtme
            InboxKind.NUDGE -> nudge.message?.let { context.getString(it.textRes()) }.orEmpty()
        }
        // Bildirim
        val notification = NotificationCompat.Builder(context, when {
            // İstek kanalı
            isRequest -> CHANNEL_REQUESTS
            // Davet kanalı
            isInvite -> CHANNEL_INVITES
            // Dürtme kanalı
            else -> CHANNEL_NUDGES
        })
            // Küçük ikon: el sallama veya kişi ekle
            .setSmallIcon(when {
                // İstek
                isRequest -> R.drawable.ic_person_add
                // Davet
                isInvite -> R.drawable.ic_group
                // Dürtme ve teşekkür
                else -> R.drawable.ic_nudge
            })
            // Başlık
            .setContentTitle(title)
            // Metin
            .setContentText(text)
            // Varsayılan öncelik
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            // Sosyal bildirim türü
            .setCategory(NotificationCompat.CATEGORY_SOCIAL)
            // Dokununca uygulamayı aç (dürtme ve teşekkürde canlı gösterim açılır)
            .setContentIntent(openAppPendingIntent(nudge))
            // Dokununca kapansın
            .setAutoCancel(true)
            // Gönderilme anı
            .setWhen(nudge.sentAtMillis)
            // Zamanı göster
            .setShowWhen(true)
            // Hazırla
            .build()
        // Gönderen ve tür başına tek bildirim: aynı kişiden yenisi gelirse eskisinin yerine geçer
        manager.notify(nudge.kind.tag(), (nudge.fromUid + nudge.roomId.orEmpty()).hashCode(), notification)
    }

    // Bildirim gösterilebilir mi (Android 13+ izni ve kullanıcının uygulama bildirim ayarı)
    private fun canPost(): Boolean {
        // Android 13 ve üstünde çalışma anı izni gerekir
        val permitted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            // İzin verilmiş mi
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        // İzin ve ayar birlikte
        return permitted && manager.areNotificationsEnabled()
    }

    // "Dürtmeler" ve "Arkadaşlık istekleri" kanallarını oluşturur (zaten varsa bir şey değişmez)
    private fun ensureChannels() {
        // Sistem bildirim yöneticisi
        val system = context.getSystemService<NotificationManager>() ?: return
        // Varsayılan önemde kanal (ses çıkarır, ekranı kaplamaz)
        val nudges = NotificationChannel(CHANNEL_NUDGES, context.getString(R.string.nudge_channel_name), NotificationManager.IMPORTANCE_DEFAULT).apply {
            // Ayarlarda görünen açıklama
            description = context.getString(R.string.nudge_channel_description)
        }
        // İstek kanalı
        val requests = NotificationChannel(CHANNEL_REQUESTS, context.getString(R.string.request_channel_name), NotificationManager.IMPORTANCE_DEFAULT).apply {
            // Ayarlarda görünen açıklama
            description = context.getString(R.string.request_channel_description)
        }
        // Davet kanalı
        val invites = NotificationChannel(CHANNEL_INVITES, context.getString(R.string.invite_channel_name), NotificationManager.IMPORTANCE_DEFAULT).apply {
            // Ayarlarda görünen açıklama
            description = context.getString(R.string.invite_channel_description)
        }
        // Oluştur
        system.createNotificationChannels(listOf(nudges, requests, invites))
    }

    // Bildirimin etiketi (tür başına ayrı, numarası gönderenden)
    private fun InboxKind.tag(): String = when (this) {
        // İstek
        InboxKind.REQUEST -> TAG_REQUEST
        // Davet
        InboxKind.INVITE -> TAG_INVITE
        // Teşekkür
        InboxKind.THANKS -> TAG_THANKS
        // Dürtme
        InboxKind.NUDGE -> NOTIFICATION_TAG
    }

    // Uygulamayı açan niyet. Dürtme ve teşekkürde notun bilgileri niyete yazılır, uygulama açılınca gösterilir.
    private fun openAppPendingIntent(nudge: Nudge): PendingIntent {
        // Açık olan aktiviteyi öne getiren niyet
        val intent = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        // Dürtme ve teşekkürde notu ekle (istek ve davette sadece uygulama açılır)
        if (nudge.kind == InboxKind.NUDGE || nudge.kind == InboxKind.THANKS) NudgeIntent.write(intent, nudge)
        // Bildirim başına ayrı istek kodu (her bildirimin kendi bilgileri olsun)
        val requestCode = REQUEST_OPEN + (nudge.kind.tag() + nudge.fromUid).hashCode()
        // Bekleyen niyet
        return PendingIntent.getActivity(
            // Bağlam
            context,
            // İstek kodu
            requestCode,
            // Niyet
            intent,
            // Değiştirilemez, varsa güncelle
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    // Sınıfa ait sabit değerler
    private companion object {
        // Dürtme kanalının kimliği
        const val CHANNEL_NUDGES = "nudges"
        // İstek kanalının kimliği
        const val CHANNEL_REQUESTS = "friend_requests"
        // İstek bildirimlerinin etiketi
        const val TAG_REQUEST = "friend_request"
        // Davet kanalının kimliği
        const val CHANNEL_INVITES = "room_invites"
        // Davet bildirimlerinin etiketi
        const val TAG_INVITE = "room_invite"
        // Teşekkür bildirimlerinin etiketi
        const val TAG_THANKS = "nudge_thanks"
        // Bildirim etiketi (odak bildirimleriyle numaraları karışmasın)
        const val NOTIFICATION_TAG = "nudge"
        // Niyetin istek kodu
        const val REQUEST_OPEN = 300
    }
}
