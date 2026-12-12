package com.rabis.yakamoz.data.remote

import com.rabis.yakamoz.domain.model.ContainerIds
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Filter
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenSource
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.SnapshotListenOptions
import com.google.firebase.firestore.Source
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton

// Arşiv sayfasının nereden devam edeceği: önceki sayfanın son ögesinin tamamlanma zamanı ve kimliği
data class ArchiveCursorValues(
    // Tamamlanma zamanı (Firestore'un tam hassasiyetli zamanı)
    val doneAt: Timestamp,
    // Ögenin kimliği
    val itemId: String
)

// Firestore'daki containers koleksiyonu ve items alt koleksiyonuyla konuşan sınıf.
// Hataları yakalamaz, yakalama ve çevirme işi repository'nindir.
@Singleton
class FirestoreContainerDataSource @Inject constructor(
    // Hilt'in FirebaseModule üzerinden verdiği Firestore nesnesi
    private val firestore: FirebaseFirestore
) {

    // Kişisel konteyner yoksa oluşturur. Transaction içinde önce okunur, sadece yoksa yazılır.
    // Okuma maliyeti: 1. İnternet yoksa hata verir (transaction sunucuya ulaşmak zorundadır).
    suspend fun createPersonalContainerIfMissing(containerId: String, uid: String) {
        // Konteyner dokümanının adresi
        val reference = firestore.collection(CONTAINERS).document(containerId)
        // Transaction: okuma ve yazma bir bütündür
        firestore.runTransaction { transaction ->
            // Doküman var mı diye oku
            val snapshot = transaction.get(reference)
            // Yoksa oluştur. Alanlar firestore.rules'taki oluşturma kuralıyla birebir aynı olmalı.
            if (!snapshot.exists()) {
                // Konteyner dokümanını yaz
                transaction.set(
                    // Konteyner adresi
                    reference,
                    // Konteyner alanları
                    mapOf(
                        // Ad. Ekranda gösterilmez (ekran dile göre strings.xml'deki adı kullanır), kural için gerekli.
                        FIELD_NAME to PERSONAL_CONTAINER_NAME,
                        // Tür
                        FIELD_TYPE to TYPE_PERSONAL,
                        // Sahibi
                        FIELD_OWNER_ID to uid,
                        // Tek üye: kendisi
                        FIELD_MEMBER_IDS to listOf(uid),
                        // Tek koltuk
                        FIELD_CAPACITY to 1L,
                        // Oluşturma zamanı sunucu saatiyle
                        FIELD_CREATED_AT to FieldValue.serverTimestamp()
                    )
                )
            }
            // Transaction'ın dönüş değeri kullanılmıyor
            null
        }.await()
    }

    // "Benim ögelerim" sorguları: açık görevler ve notlar, bir de verilen zamandan sonra tamamlanan görevler
    fun ownItemQueries(containerId: String, uid: String, doneSince: Date): List<Query> {
        // Ögelerin koleksiyonu
        val items = itemsOf(containerId)
        // İki sorgu
        return listOf(
            // Yapılmamış görevler ve notlar (notlarda done hep false)
            items.whereEqualTo(FIELD_OWNER_ID, uid).whereEqualTo(FIELD_DONE, false),
            // Son günlerde tamamlanan görevler, en yeni önce.
            // Bileşik index ister: ownerId (artan), done (artan), doneAt (azalan). Arşiv de aynı indexi kullanır.
            items.whereEqualTo(FIELD_OWNER_ID, uid)
                // Tamamlanmış
                .whereEqualTo(FIELD_DONE, true)
                // Verilen zamandan sonra
                .whereGreaterThanOrEqualTo(FIELD_DONE_AT, Timestamp(doneSince))
                // En yeni önce (arşivle aynı indexi kullansın diye)
                .orderBy(FIELD_DONE_AT, Query.Direction.DESCENDING)
        )
    }

    // Arşivin bir sayfasını bir kez okur (dinleyici açmaz). Okuma maliyeti: dönen doküman sayısı kadar (en fazla pageSize).
    // Sıralama: en yeni tamamlanan önce. Aynı anda tamamlananlar doküman kimliğine göre sıralanır,
    // böylece sayfa sınırında görev atlanmaz veya iki kez gelmez.
    suspend fun loadArchivePage(
        // Konteynerin kimliği
        containerId: String,
        // Ögelerin sahibi
        uid: String,
        // Bu zamandan önce tamamlananlar okunur
        doneBefore: Date,
        // Bir önceki sayfanın son ögesi (ilk sayfada null)
        after: ArchiveCursorValues?,
        // Sayfa boyu
        pageSize: Long
    ): QuerySnapshot {
        // Temel sorgu
        var query = itemsOf(containerId)
            // Kendi ögeleri
            .whereEqualTo(FIELD_OWNER_ID, uid)
            // Tamamlanmış
            .whereEqualTo(FIELD_DONE, true)
            // Verilen zamandan önce
            .whereLessThan(FIELD_DONE_AT, Timestamp(doneBefore))
            // En yeni önce
            .orderBy(FIELD_DONE_AT, Query.Direction.DESCENDING)
            // Eşitlikte doküman kimliğine göre (indexin sonundaki gizli sıralamayla aynı yön)
            .orderBy(FieldPath.documentId(), Query.Direction.DESCENDING)
            // Sayfa boyu
            .limit(pageSize)
        // Sonraki sayfaysa önceki sayfanın son ögesinden sonra başla
        if (after != null) query = query.startAfter(after.doneAt, after.itemId)
        // Bir kez oku
        return query.get().await()
    }

    // Kişisel konteynerin "bugün" sayılarını sadece telefondaki önbellekten dinler.
    // Sunucuya hiç gitmediği için okuma maliyeti yoktur. Önbellekte olmayan ögeler (başka cihazdan eklenenler)
    // konteyner ekranı açılıp okunana kadar sayılmaz.
    fun listenOwnItemsFromCache(containerId: String, uid: String): Flow<Result<QuerySnapshot>> = callbackFlow {
        // Sadece önbelleği dinleme ayarı
        val options = SnapshotListenOptions.Builder().setSource(ListenSource.CACHE).build()
        // Kullanıcının bu konteynerdeki görevleri
        val query = itemsOf(containerId).whereEqualTo(FIELD_OWNER_ID, uid).whereEqualTo(FIELD_TYPE, TYPE_TASK)
        // Önbelleği dinle
        val registration = query.addSnapshotListener(options) { snapshot, error ->
            // Hata olduysa akışa gönder
            if (error != null) {
                // Hatayı gönder
                trySend(Result.failure(error))
                // Bu çağrıyı bitir
                return@addSnapshotListener
            }
            // Sonuç geldiyse akışa gönder
            if (snapshot != null) trySend(Result.success(snapshot))
        }
        // Akışı dinleyen kalmayınca dinleyiciyi kaldır
        awaitClose { registration.remove() }
    }

    // "Başkalarının gruba açık ögeleri" sorguları (ortak konteynerlar için, Faz 3'te kullanılacak).
    // ownerId != ben şartı sayesinde "benim ögelerim" sorgularıyla örtüşmez, aynı doküman iki kez okunmaz.
    fun othersSharedItemQueries(containerId: String, uid: String, doneSince: Date): List<Query> {
        // Ögelerin koleksiyonu
        val items = itemsOf(containerId)
        // Başkalarının gruba açık ögeleri şartı
        val othersShared = Filter.and(
            // Gruba açık
            Filter.equalTo(FIELD_VISIBILITY, VISIBILITY_GROUP),
            // Sahibi ben değilim
            Filter.notEqualTo(FIELD_OWNER_ID, uid)
        )
        // İki sorgu
        return listOf(
            // Yapılmamış görevler ve notlar
            items.where(othersShared).whereEqualTo(FIELD_DONE, false),
            // Son günlerde tamamlanan görevler (Faz 3'te bileşik index gerekecek)
            items.where(othersShared)
                // Tamamlanmış
                .whereEqualTo(FIELD_DONE, true)
                // Verilen zamandan sonra
                .whereGreaterThanOrEqualTo(FIELD_DONE_AT, Timestamp(doneSince))
        )
    }

    // Bir sorguyu dinler. Okuma maliyeti: başlarken sonuçtaki doküman sayısı kadar, sonra her değişen doküman için 1.
    fun listen(query: Query): Flow<Result<QuerySnapshot>> = callbackFlow {
        // Sorguyu dinle
        val registration = query.addSnapshotListener { snapshot, error ->
            // Hata olduysa akışa gönder (Firestore bu dinleyiciyi hatadan sonra kapatır)
            if (error != null) {
                // Hatayı gönder
                trySend(Result.failure(error))
                // Bu çağrıyı bitir
                return@addSnapshotListener
            }
            // Sonuç geldiyse akışa gönder
            if (snapshot != null) trySend(Result.success(snapshot))
        }
        // Akışı dinleyen kalmayınca Firestore dinleyicisini kaldır
        awaitClose { registration.remove() }
    }

    // Yeni öge yazar. Alanlar firestore.rules'taki oluşturma kuralıyla birebir aynı olmalı.
    suspend fun addItem(
        // Konteynerin kimliği
        containerId: String,
        // Ögenin sahibi
        uid: String,
        // Tür adı ("TASK" veya "NOTE")
        type: String,
        // Başlık
        title: String,
        // İçerik
        content: String,
        // Son tarih ("2026-12-07" biçiminde, yoksa null)
        dueDate: String?,
        // Görünürlük adı ("PRIVATE" veya "GROUP"; kişisel konteynerde hep PRIVATE)
        visibility: String
    ) {
        // Yeni bir doküman adresi (kimliği Firestore üretir)
        val reference = itemsOf(containerId).document()
        // Dokümanı yaz
        reference.set(
            // Öge alanları
            mapOf(
                // Tür
                FIELD_TYPE to type,
                // Başlık
                FIELD_TITLE to title,
                // İçerik
                FIELD_CONTENT to content,
                // Henüz yapılmadı
                FIELD_DONE to false,
                // Tamamlanma zamanı yok
                FIELD_DONE_AT to null,
                // Son tarih
                FIELD_DUE_DATE to dueDate,
                // Sahibi
                FIELD_OWNER_ID to uid,
                // Görünürlük: bana özel veya gruba açık
                FIELD_VISIBILITY to visibility,
                // Oluşturma zamanı sunucu saatiyle
                FIELD_CREATED_AT to FieldValue.serverTimestamp(),
                // Güncelleme zamanı sunucu saatiyle
                FIELD_UPDATED_AT to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // Ögenin başlığını, içeriğini ve son tarihini değiştirir
    suspend fun updateItem(containerId: String, itemId: String, title: String, content: String, dueDate: String?) {
        // Sadece değişen alanları yaz
        itemsOf(containerId).document(itemId).update(
            // Değişen alanlar
            mapOf(
                // Başlık
                FIELD_TITLE to title,
                // İçerik
                FIELD_CONTENT to content,
                // Son tarih
                FIELD_DUE_DATE to dueDate,
                // Güncelleme zamanı sunucu saatiyle
                FIELD_UPDATED_AT to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // Görevi tamamlandı veya yapılacak olarak işaretler
    suspend fun setTaskDone(containerId: String, itemId: String, done: Boolean) {
        // Sadece değişen alanları yaz
        itemsOf(containerId).document(itemId).update(
            // Değişen alanlar
            mapOf(
                // Yeni durum
                FIELD_DONE to done,
                // Tamamlandıysa sunucu saati, geri alındıysa boş (kural bunu request.time ile doğrular)
                FIELD_DONE_AT to if (done) FieldValue.serverTimestamp() else null,
                // Güncelleme zamanı sunucu saatiyle
                FIELD_UPDATED_AT to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // Ögeyi siler
    suspend fun deleteItem(containerId: String, itemId: String) {
        // Dokümanı sil
        itemsOf(containerId).document(itemId).delete().await()
    }

    // Ögenin görünürlüğünü değiştirir (bana özel veya gruba açık)
    suspend fun setVisibility(containerId: String, itemId: String, visibility: String) {
        // Sadece değişen alanları yaz
        itemsOf(containerId).document(itemId).update(
            // Değişen alanlar
            mapOf(
                // Yeni görünürlük
                FIELD_VISIBILITY to visibility,
                // Güncelleme zamanı sunucu saatiyle
                FIELD_UPDATED_AT to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // Kullanıcının bu konteynerdeki bütün ögelerini siler (odadan ayrılırken, çıkarılınca veya oda silinince).
    // Okuma maliyeti: öge sayısı kadar, yazma: öge sayısı kadar. Kural kişinin kendi ögelerini üye olmasa da okumasına
    // ve silmesine izin verir, böylece çıkarılan üye de temizlik yapabilir.
    suspend fun deleteOwnItems(containerId: String, uid: String) {
        // Kişisel konteynerin ögeleri toplu olarak asla silinmez
        require(!ContainerIds.isPersonal(containerId)) { "Personal container items are never bulk deleted" }
        // Kendi ögeleri (sadece sunucudan; önbellekteki eksik liste yüzünden öge kalmasın)
        val documents = itemsOf(containerId).whereEqualTo(FIELD_OWNER_ID, uid).get(Source.SERVER).await().documents
        // Toplu yazma sınırının altında parçalar halinde sil
        documents.chunked(DELETE_BATCH_SIZE).forEach { chunk ->
            // Toplu yazma
            val batch = firestore.batch()
            // Her ögeyi silme listesine ekle
            chunk.forEach { document -> batch.delete(document.reference) }
            // Gönder
            batch.commit().await()
        }
    }

    // Bir konteynerin ögeler koleksiyonu
    private fun itemsOf(containerId: String) =
        // containers/{id}/items
        firestore.collection(CONTAINERS).document(containerId).collection(ITEMS)

    // Diğer sınıfların da görebileceği sabit değerler (koleksiyon, alan ve değer adları)
    companion object {
        // Konteyner koleksiyonu
        const val CONTAINERS = "containers"
        // Öge alt koleksiyonu
        const val ITEMS = "items"
        // Ad alanı
        const val FIELD_NAME = "name"
        // Tür alanı (konteynerde ve ögede)
        const val FIELD_TYPE = "type"
        // Sahip alanı
        const val FIELD_OWNER_ID = "ownerId"
        // Üyeler alanı
        const val FIELD_MEMBER_IDS = "memberIds"
        // Koltuk sayısı alanı
        const val FIELD_CAPACITY = "capacity"
        // Oluşturma zamanı alanı
        const val FIELD_CREATED_AT = "createdAt"
        // Güncelleme zamanı alanı
        const val FIELD_UPDATED_AT = "updatedAt"
        // Başlık alanı
        const val FIELD_TITLE = "title"
        // İçerik alanı
        const val FIELD_CONTENT = "content"
        // Tamamlandı alanı
        const val FIELD_DONE = "done"
        // Tamamlanma zamanı alanı
        const val FIELD_DONE_AT = "doneAt"
        // Son tarih alanı
        const val FIELD_DUE_DATE = "dueDate"
        // Görünürlük alanı
        const val FIELD_VISIBILITY = "visibility"
        // Kişisel konteyner türü
        const val TYPE_PERSONAL = "PERSONAL"
        // Ortak oda türü (davetle girilen)
        const val TYPE_PRIVATE = "PRIVATE"
        // Davet edilenler alanı
        const val FIELD_INVITED_IDS = "invitedIds"
        // Odanın duvar rengi alanı
        const val FIELD_WALL = "wall"
        // Silindi işareti alanı
        const val FIELD_DELETED = "deleted"
        // Silinme zamanı alanı
        const val FIELD_DELETED_AT = "deletedAt"
        // Toplu silmede tek seferde gönderilen en fazla doküman (Firestore sınırı 500)
        private const val DELETE_BATCH_SIZE = 400
        // Görev öge türü
        const val TYPE_TASK = "TASK"
        // Sadece sahibine özel görünürlük
        const val VISIBILITY_PRIVATE = "PRIVATE"
        // Gruba açık görünürlük
        const val VISIBILITY_GROUP = "GROUP"
        // Kişisel konteynerin Firestore'daki adı (ekranda gösterilmez)
        private const val PERSONAL_CONTAINER_NAME = "personal"
    }
}
