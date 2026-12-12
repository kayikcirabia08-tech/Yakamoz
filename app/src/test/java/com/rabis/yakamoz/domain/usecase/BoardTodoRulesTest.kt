package com.rabis.yakamoz.domain.usecase

import com.rabis.yakamoz.domain.model.BoardTodo
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// Pano görevi kurallarının testleri
class BoardTodoRulesTest {

    // Bir dakika
    private val minute = 60_000L

    // Örnek ekleme anı
    private val created = 1_000_000_000L

    // Ece'nin eklediği, yapılmamış görev
    private val todo = BoardTodo(id = "t1", title = "Slaytları hazırla", createdBy = "ece", createdAtMillis = created, done = false, doneBy = null, doneAtMillis = null, pointsAwarded = false)

    // Başkası, 31 dakika sonra puan alabilir
    @Test
    fun otherMemberEarnsAfterWait() {
        // Şartlar tutuyor
        assertTrue(BoardTodoRules.canEarnPoints(todo, "ali", created + 31 * minute))
    }

    // Erken tamamlayan puan almaz (kural 30 dakika ister, uygulama 1 dakika pay bırakır)
    @Test
    fun tooEarlyEarnsNothing() {
        // 30 dakika sonra henüz değil
        assertFalse(BoardTodoRules.canEarnPoints(todo, "ali", created + 30 * minute))
    }

    // Ekleyen kendi görevinden puan almaz
    @Test
    fun creatorEarnsNothing() {
        // Kendi görevi
        assertFalse(BoardTodoRules.canEarnPoints(todo, "ece", created + 60 * minute))
    }

    // Puan vermiş görev bir daha puan vermez
    @Test
    fun awardedTodoEarnsNothing() {
        // Puan verilmiş
        assertFalse(BoardTodoRules.canEarnPoints(todo.copy(pointsAwarded = true), "ali", created + 60 * minute))
    }

    // Ekleme anı bilinmiyorsa (sunucu saati henüz gelmedi) puan denenmez
    @Test
    fun unknownCreationEarnsNothing() {
        // Zaman yok
        assertFalse(BoardTodoRules.canEarnPoints(todo.copy(createdAtMillis = null), "ali", created + 60 * minute))
    }

    // Düzenleme ve silme: ekleyen veya kurucu
    @Test
    fun manageIsCreatorOrOwner() {
        // Ekleyen
        assertTrue(BoardTodoRules.canManage(todo, "ece", "kurucu"))
        // Kurucu
        assertTrue(BoardTodoRules.canManage(todo, "kurucu", "kurucu"))
        // Diğer üye
        assertFalse(BoardTodoRules.canManage(todo, "ali", "kurucu"))
    }

    // Geri alma: tamamlayan da yapabilir
    @Test
    fun undoIncludesCompleter() {
        // Ali tamamladı
        val done = todo.copy(done = true, doneBy = "ali", doneAtMillis = created + 40 * minute)
        // Ali geri alabilir
        assertTrue(BoardTodoRules.canUndo(done, "ali", "kurucu"))
        // Başka üye alamaz
        assertFalse(BoardTodoRules.canUndo(done, "zeynep", "kurucu"))
    }
}
