package com.rabis.yakamoz.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rabis.yakamoz.domain.model.ProfileResult
import com.rabis.yakamoz.domain.model.Title
import com.rabis.yakamoz.domain.model.TitleLimits
import com.rabis.yakamoz.domain.model.TitleState
import com.rabis.yakamoz.domain.model.UserProfile
import com.rabis.yakamoz.domain.repository.ProfileRepository
import com.rabis.yakamoz.domain.usecase.TitleRules
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

// Unvanlar ekranının ViewModel'i: aktif unvanı ve vitrini değiştirir (tek yazma), şartı sağlanmış unvanları alır.
// Unvanların kendisi ekrana parametre olarak gelen, zaten canlı dinlenen profilden okunur; ek okuma yoktur.
@HiltViewModel
class TitlesViewModel @Inject constructor(
    // Profil yazmaları
    private val profileRepository: ProfileRepository
) : ViewModel() {

    // Kaydetme sürüyor mu
    private val _saving = MutableStateFlow(false)

    // Ekranın okuduğu kaydetme durumu
    val saving: StateFlow<Boolean> = _saving.asStateFlow()

    // Kaydedilemedi olayları (ekran mesaj gösterir)
    private val failures = Channel<Unit>(Channel.CONFLATED)

    // Ekranın dinlediği olay akışı
    val failureEvents: Flow<Unit> = failures.receiveAsFlow()

    // Bu ekranda alınmaya çalışılan unvanlar (aynı unvan ikinci kez denenmez, reddedilirse döngüye girmez)
    private val claimAttempted = mutableSetOf<Title>()

    // Ekran açılınca ve profil değişince çağrılır: profilin zaten sağladığı ama listede olmayan unvanları
    // tek yazmayla ekler (ör. toplam puanı 100'ü geçmiş eski kullanıcıya Isınma Turu). Okuma yok, profil zaten canlı.
    // Saate bağlı Çınar burada denenmez, bir sonraki puan işleminde eklenir.
    fun onProfile(profile: UserProfile) {
        // Şartı tutan, henüz alınmamış ve bu ekranda denenmemiş unvanlar
        val claimable = TitleRules.claimableTitles(
            // Kazanılmışlar
            earned = profile.titles.earned,
            // Sayaçlar
            counters = profile.titleCounters,
            // Seri
            streak = profile.streak,
            // Toplam puan
            totalPoints = profile.totalPoints,
            // Hesabın yaşı
            createdAtMillis = profile.createdAtMillis,
            // Şu an
            nowMillis = System.currentTimeMillis()
        ) - TitleRules.CLOCK_SENSITIVE - claimAttempted
        // Alınacak yoksa bir şey yapma
        if (claimable.isEmpty()) return
        // Denendi olarak işaretle
        claimAttempted += claimable
        // Arka planda yaz (kutlamayı ana iskelet, liste büyüyünce kendisi gösterir)
        viewModelScope.launch { profileRepository.claimTitles(profile.uid, claimable) }
    }

    // Aktif unvanı değiştirir: aynı unvana basılırsa kaldırır
    fun onToggleActive(uid: String, titles: TitleState, title: Title) =
        // Yeni seçimle kaydet
        save(uid, active = if (titles.active == title) null else title, showcase = titles.showcase)

    // Vitrine ekler veya çıkarır (en fazla üç)
    fun onToggleShowcase(uid: String, titles: TitleState, title: Title) {
        // Yeni vitrin
        val showcase = if (title in titles.showcase) titles.showcase - title
        // Doluysa ekleme
        else if (titles.showcase.size >= TitleLimits.MAX_SHOWCASE) return
        // Sona ekle
        else titles.showcase + title
        // Kaydet
        save(uid, active = titles.active, showcase = showcase)
    }

    // Seçimi kaydeder
    private fun save(uid: String, active: Title?, showcase: List<Title>) {
        // Zaten sürüyorsa bir şey yapma
        if (_saving.value) return
        // Başladı
        _saving.value = true
        // Arka planda yaz
        viewModelScope.launch {
            // Tek yazma
            val result = profileRepository.saveTitleSelection(uid, active, showcase)
            // Bitti
            _saving.value = false
            // Hata varsa söyle
            if (result is ProfileResult.Failure) failures.send(Unit)
        }
    }
}
