package com.rabis.yakamoz.domain.model

// Kullanıcının profil bilgisi (Firestore'daki users/{uid} dokümanı).
// E-posta ve seviye burada tutulmaz: e-posta Auth'tadır, seviye puandan hesaplanır.
data class UserProfile(
    // Kullanıcının benzersiz kimliği (doküman adı)
    val uid: String,
    // Takma ad (benzersiz değildir)
    val nick: String,
    // Benzersiz 6 karakterlik arkadaşlık kodu (tiresiz, büyük harf)
    val friendCode: String,
    // Kullanıcının elementi
    val element: Element,
    // 4. seviyedeki tek seferlik element değiştirme hakkı kullanıldı mı
    val elementChanged: Boolean,
    // Toplam puan
    val totalPoints: Long,
    // Son 30 günün aktif puanı
    val activePoints: Long,
    // Avatar (element ruhu). Alanı olmayan eski profillerde varsayılan avatar, kilitli aksesuar aksesuarsız gösterilir.
    val avatar: Avatar,
    // Masa eşyaları (puana göre çözülmüş: kayıt yoksa açık eşyalar kendiliğinden gelir)
    val desk: DeskSetup,
    // Oda eşyaları ve duvar rengi (puana göre çözülmüş)
    val room: RoomSetup,
    // Profil fotoğrafı her değiştiğinde artan sayı (önbelleği yenilemek için)
    val avatarVersion: Long,
    // Profilin oluşturulma anı (milisaniye). Sunucu saati henüz gelmediyse null olabilir.
    val createdAtMillis: Long?,
    // Çalışma serisi (alanları olmayan eski profillerde seri yok)
    val streak: Streak = Streak.None
) {
    // Avatar, masa ve oda seçimleri bir arada (odayı çizmek ve düzenlemek için)
    val customization: Customization
        // Üç alanı birleştir
        get() = Customization(avatar = avatar, desk = desk, room = room)
}
