package com.rabis.yakamoz.domain.usecase

import com.rabis.yakamoz.domain.model.ItemDraft
import com.rabis.yakamoz.domain.model.ItemType
import java.time.LocalDate
import javax.inject.Inject

// Görev veya not panelinde girilen bilgilerin kontrol sonucu
sealed interface ItemDraftValidation {

    // Bilgiler geçerli, düzenlenmiş hali draft alanında
    data class Valid(
        // Baştaki ve sondaki boşlukları silinmiş taslak
        val draft: ItemDraft
    ) : ItemDraftValidation

    // Başlık boş
    data object TitleEmpty : ItemDraftValidation

    // Başlık çok uzun
    data object TitleTooLong : ItemDraftValidation

    // Not metni çok uzun
    data object ContentTooLong : ItemDraftValidation
}

// Görev ve not bilgilerini kontrol eder. Sınırlar firestore.rules'taki kurallarla aynıdır.
class ValidateItemDraftUseCase @Inject constructor() {

    // Sınıf bir fonksiyon gibi çağrılabilsin diye "invoke" kullanılır
    operator fun invoke(
        // Görev mi not mu
        type: ItemType,
        // Yazılan başlık
        title: String,
        // Yazılan içerik
        content: String,
        // Seçilen son tarih (notlarda kullanılmaz)
        dueDate: LocalDate?
    ): ItemDraftValidation {
        // Baştaki ve sondaki boşlukları sil
        val cleanTitle = title.trim()
        // İçeriğin de baştaki ve sondaki boşluklarını sil
        val cleanContent = content.trim()
        // Kontrol sırası: önce başlık, sonra içerik
        return when {
            // Başlık boş
            cleanTitle.isEmpty() -> ItemDraftValidation.TitleEmpty
            // Başlık sınırı aşıyor (Türkçe harfler ve emojiler tek karakter sayılır)
            cleanTitle.characterCount() > MAX_TITLE_LENGTH -> ItemDraftValidation.TitleTooLong
            // İçerik sınırı aşıyor
            cleanContent.characterCount() > MAX_CONTENT_LENGTH -> ItemDraftValidation.ContentTooLong
            // Her şey yolunda
            else -> ItemDraftValidation.Valid(
                // Düzenlenmiş taslak
                ItemDraft(
                    // Tür
                    type = type,
                    // Temiz başlık
                    title = cleanTitle,
                    // Temiz içerik
                    content = cleanContent,
                    // Notların son tarihi olmaz
                    dueDate = if (type == ItemType.TASK) dueDate else null
                )
            )
        }
    }

    // Metindeki gerçek karakter sayısı (bazı emojiler iki "char" tutar, burada tek sayılır)
    private fun String.characterCount(): Int = codePointCount(0, length)

    // Sınıfa ait sabit değerler, ekranlar da kullanır
    companion object {
        // Başlığın en fazla karakter sayısı
        const val MAX_TITLE_LENGTH = 200

        // Not metninin en fazla karakter sayısı
        const val MAX_CONTENT_LENGTH = 5000
    }
}
