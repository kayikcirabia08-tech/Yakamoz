package com.rabis.yakamoz.domain.usecase

import com.rabis.yakamoz.domain.model.BoardLimits
import com.rabis.yakamoz.domain.model.BoardTodo

// Ortak pano görevlerinin kuralları. Puan şartları firestore.rules içindeki isBoardTodoReward ile birebir aynı tutulmalıdır.
object BoardTodoRules {

    // Bir dakika (milisaniye)
    private const val MINUTE_MILLIS = 60_000L

    // Bu görevi şimdi tamamlamak puan getirebilir mi: ilk tamamlama, başkasının eklediği görev ve en az 30 dakika önce eklenmiş.
    // Uygulama saat farkı için 1 dakika pay bırakır; günlük görev tavanına transaction içinde ayrıca bakılır.
    fun canEarnPoints(todo: BoardTodo, uid: String, nowMillis: Long): Boolean {
        // Eklenme anı bilinmiyorsa (henüz sunucuya ulaşmadıysa) puan denenmez
        val createdAt = todo.createdAtMillis ?: return false
        // En erken puan anı
        val earliest = createdAt + (BoardLimits.TODO_REWARD_MIN_AGE_MINUTES + BoardLimits.TODO_REWARD_SAFETY_MINUTES) * MINUTE_MILLIS
        // Şartlar
        return !todo.done && !todo.pointsAwarded && todo.createdBy != uid && nowMillis >= earliest
    }

    // Kullanıcı bu görevi düzenleyebilir veya silebilir mi: ekleyen veya odanın kurucusu
    fun canManage(todo: BoardTodo, uid: String, ownerId: String): Boolean = todo.createdBy == uid || ownerId == uid

    // Kullanıcı tamamlanmış bu görevi geri alabilir mi: tamamlayan, ekleyen veya kurucu
    fun canUndo(todo: BoardTodo, uid: String, ownerId: String): Boolean = todo.doneBy == uid || canManage(todo, uid, ownerId)
}
