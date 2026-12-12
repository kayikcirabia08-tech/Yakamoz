package com.rabis.yakamoz.data.remote

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.WriteBatch
import com.rabis.yakamoz.domain.model.ContainerIds
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton
import com.rabis.yakamoz.data.remote.FirestoreContainerDataSource as Containers

// Ortak odanın panosu: containers/{oda}/todos, events ve reminders alt koleksiyonları.
// Etkinlik ve hatırlatma yazmaları aynı toplu yazmada odanın alarmsChangedAt alanını sunucu saatine çeker; böylece diğer
// üyelerin telefonları "panoda alarm değişti" diye anlar ve sadece o zaman etkinlikleri okur. Kurallar bunu getAfter ile zorunlu tutar.
// Kişisel konteyner hiçbir koşulda bu işlemlere girmez. Hataları yakalamaz, yakalama işi repository'nindir.
@Singleton
class FirestoreBoardDataSource @Inject constructor(
    // Hilt'in verdiği Firestore nesnesi
    private val firestore: FirebaseFirestore
) {

    // Yapılmamış görevleri dinler (okuma: açılışta görev sayısı kadar, sonra değişen başına 1)
    fun listenOpenTodos(roomId: String): Flow<Result<List<DocumentSnapshot>>> =
        // Yapılmamışlar (tek alanlı sorgu, bileşik index gerekmez)
        listen(todos(roomId).whereEqualTo(FIELD_DONE, false))

    // Verilen andan sonra tamamlanan görevleri dinler (yapılmamışların doneAt alanı boş olduğu için bu sorguya düşmez)
    fun listenDoneTodos(roomId: String, sinceMillis: Long): Flow<Result<List<DocumentSnapshot>>> =
        // Tek alanda aralık sorgusu, bileşik index gerekmez
        listen(todos(roomId).whereGreaterThanOrEqualTo(FIELD_DONE_AT, Timestamp(Date(sinceMillis))))

    // Verilen andan sonra başlayan etkinlikleri dinler
    fun listenEvents(roomId: String, sinceMillis: Long): Flow<Result<List<DocumentSnapshot>>> =
        // Tek alanda aralık sorgusu
        listen(events(roomId).whereGreaterThanOrEqualTo(FIELD_STARTS_AT, Timestamp(Date(sinceMillis))))

    // Hatırlatmaları dinler (uygulama en fazla 30 tane izin verir)
    fun listenReminders(roomId: String): Flow<Result<List<DocumentSnapshot>>> = listen(reminders(roomId))

    // Alarm senkronu için şu andan sonraki etkinlikleri sunucudan bir kez okur
    suspend fun fetchUpcomingEvents(roomId: String, nowMillis: Long): List<DocumentSnapshot> =
        // Sunucudan oku
        events(roomId).whereGreaterThanOrEqualTo(FIELD_STARTS_AT, Timestamp(Date(nowMillis))).get(Source.SERVER).await().documents

    // Alarm senkronu için hatırlatmaları sunucudan bir kez okur
    suspend fun fetchReminders(roomId: String): List<DocumentSnapshot> = reminders(roomId).get(Source.SERVER).await().documents

    // Görev ekler (yazma 1)
    suspend fun addTodo(roomId: String, uid: String, title: String) {
        // Kişisel konteyner değil
        requireSharedRoom(roomId)
        // Yeni doküman
        todos(roomId).document().set(
            // Alanlar (kuraldaki listeyle birebir aynı)
            mapOf(
                // Başlık
                FIELD_TITLE to title,
                // Ekleyen
                FIELD_CREATED_BY to uid,
                // Eklenme sunucu saatiyle
                FIELD_CREATED_AT to FieldValue.serverTimestamp(),
                // Güncelleme sunucu saatiyle
                FIELD_UPDATED_AT to FieldValue.serverTimestamp(),
                // Yapılmadı
                FIELD_DONE to false,
                // Tamamlayan yok
                FIELD_DONE_BY to null,
                // Tamamlanma yok
                FIELD_DONE_AT to null,
                // Puan vermedi
                FIELD_POINTS_AWARDED to false
            )
        ).await()
    }

    // Görevin başlığını değiştirir (yazma 1)
    suspend fun editTodo(roomId: String, todoId: String, title: String) {
        // Kişisel konteyner değil
        requireSharedRoom(roomId)
        // Başlık ve güncelleme anı
        todos(roomId).document(todoId).update(mapOf(FIELD_TITLE to title, FIELD_UPDATED_AT to FieldValue.serverTimestamp())).await()
    }

    // Görevi puansız tamamlar veya geri alır (yazma 1)
    suspend fun setTodoDone(roomId: String, todoId: String, uid: String, done: Boolean) {
        // Kişisel konteyner değil
        requireSharedRoom(roomId)
        // Alanlar
        todos(roomId).document(todoId).update(
            // Değişen alanlar
            mapOf(
                // Yapıldı mı
                FIELD_DONE to done,
                // Tamamlayan (geri alınınca boş)
                FIELD_DONE_BY to if (done) uid else null,
                // Tamamlanma sunucu saatiyle (geri alınınca boş)
                FIELD_DONE_AT to if (done) FieldValue.serverTimestamp() else null,
                // Güncelleme sunucu saatiyle
                FIELD_UPDATED_AT to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // Görevi siler (yazma 1)
    suspend fun deleteTodo(roomId: String, todoId: String) {
        // Kişisel konteyner değil
        requireSharedRoom(roomId)
        // Sil
        todos(roomId).document(todoId).delete().await()
    }

    // Etkinlik ekler; aynı toplu yazmada odanın alarm anı güncellenir (yazma 2)
    suspend fun addEvent(roomId: String, uid: String, title: String, place: String, note: String, startsAtMillis: Long) =
        // Toplu yazma
        bumping(roomId) { batch ->
            // Yeni doküman
            batch.set(
                // Adres
                events(roomId).document(),
                // Alanlar (kuraldaki listeyle birebir aynı)
                mapOf(
                    // Konu
                    FIELD_TITLE to title,
                    // Yer
                    FIELD_PLACE to place,
                    // Açıklama
                    FIELD_NOTE to note,
                    // Başlangıç
                    FIELD_STARTS_AT to Timestamp(Date(startsAtMillis)),
                    // Ekleyen
                    FIELD_CREATED_BY to uid,
                    // Eklenme sunucu saatiyle
                    FIELD_CREATED_AT to FieldValue.serverTimestamp(),
                    // Güncelleme sunucu saatiyle
                    FIELD_UPDATED_AT to FieldValue.serverTimestamp(),
                    // Henüz cevap yok
                    FIELD_RSVP to emptyMap<String, String>()
                )
            )
        }

    // Etkinliği düzenler (yazma 2)
    suspend fun editEvent(roomId: String, eventId: String, title: String, place: String, note: String, startsAtMillis: Long) =
        // Toplu yazma
        bumping(roomId) { batch ->
            // Değişen alanlar
            batch.update(
                // Adres
                events(roomId).document(eventId),
                // Alanlar
                mapOf(
                    // Konu
                    FIELD_TITLE to title,
                    // Yer
                    FIELD_PLACE to place,
                    // Açıklama
                    FIELD_NOTE to note,
                    // Başlangıç
                    FIELD_STARTS_AT to Timestamp(Date(startsAtMillis)),
                    // Güncelleme sunucu saatiyle
                    FIELD_UPDATED_AT to FieldValue.serverTimestamp()
                )
            )
        }

    // Etkinliği siler (yazma 2)
    suspend fun deleteEvent(roomId: String, eventId: String) =
        // Toplu yazma
        bumping(roomId) { batch -> batch.delete(events(roomId).document(eventId)) }

    // Kullanıcının etkinliğe katılım cevabını yazar; sadece kendi satırı değişir (yazma 1)
    suspend fun setRsvp(roomId: String, eventId: String, uid: String, rsvp: String) {
        // Kişisel konteyner değil
        requireSharedRoom(roomId)
        // rsvp.{uid} alanı
        events(roomId).document(eventId).update(FieldPath.of(FIELD_RSVP, uid), rsvp).await()
    }

    // Hatırlatma ekler (yazma 2)
    suspend fun addReminder(roomId: String, uid: String, text: String, date: String?) =
        // Toplu yazma
        bumping(roomId) { batch ->
            // Yeni doküman
            batch.set(
                // Adres
                reminders(roomId).document(),
                // Alanlar (kuraldaki listeyle birebir aynı)
                mapOf(
                    // Metin
                    FIELD_TEXT to text,
                    // Tarih "2026-12-20" biçiminde (yoksa boş)
                    FIELD_DATE to date,
                    // Ekleyen
                    FIELD_CREATED_BY to uid,
                    // Eklenme sunucu saatiyle
                    FIELD_CREATED_AT to FieldValue.serverTimestamp(),
                    // Güncelleme sunucu saatiyle
                    FIELD_UPDATED_AT to FieldValue.serverTimestamp()
                )
            )
        }

    // Hatırlatmayı düzenler (yazma 2)
    suspend fun editReminder(roomId: String, reminderId: String, text: String, date: String?) =
        // Toplu yazma
        bumping(roomId) { batch ->
            // Değişen alanlar
            batch.update(
                // Adres
                reminders(roomId).document(reminderId),
                // Metin, tarih ve güncelleme anı
                mapOf(FIELD_TEXT to text, FIELD_DATE to date, FIELD_UPDATED_AT to FieldValue.serverTimestamp())
            )
        }

    // Hatırlatmayı siler (yazma 2)
    suspend fun deleteReminder(roomId: String, reminderId: String) =
        // Toplu yazma
        bumping(roomId) { batch -> batch.delete(reminders(roomId).document(reminderId)) }

    // Panonun bütün dokümanlarını siler (oda tamamen silinirken). Okuma ve yazma: doküman sayısı kadar.
    suspend fun deleteBoard(roomId: String) {
        // Kişisel konteyner değil
        requireSharedRoom(roomId)
        // Üç koleksiyonun bütün dokümanları (sunucudan; önbellekteki eksik liste yüzünden doküman kalmasın)
        val documents = listOf(todos(roomId), events(roomId), reminders(roomId)).flatMap { it.get(Source.SERVER).await().documents }
        // Toplu yazma sınırının altında parçalar halinde sil
        documents.chunked(DELETE_BATCH_SIZE).forEach { chunk ->
            // Toplu yazma
            val batch = firestore.batch()
            // Her dokümanı silme listesine ekle
            chunk.forEach { document -> batch.delete(document.reference) }
            // Gönder
            batch.commit().await()
        }
    }

    // Toplu yazmaya odanın alarm anını ekleyip gönderir
    private suspend fun bumping(roomId: String, block: (WriteBatch) -> Unit) {
        // Kişisel konteyner değil
        requireSharedRoom(roomId)
        // Toplu yazma
        val batch = firestore.batch()
        // Asıl yazma
        block(batch)
        // Odanın alarm anı sunucu saatiyle
        batch.update(room(roomId), Containers.FIELD_ALARMS_CHANGED_AT, FieldValue.serverTimestamp())
        // Gönder
        batch.commit().await()
    }

    // Bir sorguyu canlı dinler
    private fun listen(query: Query): Flow<Result<List<DocumentSnapshot>>> = callbackFlow {
        // Sorguyu dinle
        val registration = query.addSnapshotListener { snapshot, error ->
            // Hata varsa gönder
            if (error != null) {
                // Hatayı gönder
                trySend(Result.failure(error))
                // Bu çağrıyı bitir
                return@addSnapshotListener
            }
            // Sonuç geldiyse gönder
            if (snapshot != null) trySend(Result.success(snapshot.documents))
        }
        // Akış kapanınca dinleyiciyi kaldır
        awaitClose { registration.remove() }
    }

    // Odanın adresi
    private fun room(roomId: String) = firestore.collection(Containers.CONTAINERS).document(roomId)

    // Görevler koleksiyonu
    private fun todos(roomId: String) = room(roomId).collection(TODOS)

    // Etkinlikler koleksiyonu
    private fun events(roomId: String) = room(roomId).collection(EVENTS)

    // Hatırlatmalar koleksiyonu
    private fun reminders(roomId: String) = room(roomId).collection(REMINDERS)

    // Kimlik kişisel konteynere aitse işlemi durdurur
    private fun requireSharedRoom(roomId: String) {
        // personal_ ile başlayan kimlik reddedilir
        require(!ContainerIds.isPersonal(roomId)) { "Personal container has no board" }
    }

    // Koleksiyon ve alan adları (firestore.rules ile aynı)
    companion object {
        // Görevler
        const val TODOS = "todos"
        // Etkinlikler
        const val EVENTS = "events"
        // Hatırlatmalar
        const val REMINDERS = "reminders"
        // Başlık veya konu
        const val FIELD_TITLE = "title"
        // Ekleyen
        const val FIELD_CREATED_BY = "createdBy"
        // Eklenme anı
        const val FIELD_CREATED_AT = "createdAt"
        // Güncelleme anı
        const val FIELD_UPDATED_AT = "updatedAt"
        // Yapıldı mı
        const val FIELD_DONE = "done"
        // Tamamlayan
        const val FIELD_DONE_BY = "doneBy"
        // Tamamlanma anı
        const val FIELD_DONE_AT = "doneAt"
        // Puan verdi mi
        const val FIELD_POINTS_AWARDED = "pointsAwarded"
        // Etkinliğin yeri
        const val FIELD_PLACE = "place"
        // Etkinliğin açıklaması
        const val FIELD_NOTE = "note"
        // Etkinliğin başlangıcı
        const val FIELD_STARTS_AT = "startsAt"
        // Katılım cevapları
        const val FIELD_RSVP = "rsvp"
        // Hatırlatma metni
        const val FIELD_TEXT = "text"
        // Hatırlatma tarihi
        const val FIELD_DATE = "date"
        // Toplu silmede tek seferde en fazla doküman (Firestore sınırı 500)
        private const val DELETE_BATCH_SIZE = 400
    }
}
