package com.rabis.yakamoz.domain.usecase

import com.rabis.yakamoz.domain.model.Avatar
import com.rabis.yakamoz.domain.model.AvatarAccessory
import com.rabis.yakamoz.domain.model.AvatarExpression
import com.rabis.yakamoz.domain.model.AvatarEyes
import com.rabis.yakamoz.domain.model.AvatarTone
import javax.inject.Inject
import kotlin.random.Random

// Yeni profiller için rastgele ama sevimli bir başlangıç avatarı seçer.
// Tüm seçenekler birbiriyle uyumlu çizilir, bu yüzden her kombinasyon sevimli görünür.
// İleride seviyeyle açılacak aksesuarlar eklendiğinde bu listeye girmez.
class GenerateStarterAvatarUseCase @Inject constructor() {

    // Sınıf bir fonksiyon gibi çağrılabilsin diye "invoke" kullanılır. Rastgelelik dışarıdan verilebilir (test için).
    operator fun invoke(random: Random = Random.Default): Avatar = Avatar(
        // Rastgele ton
        tone = AvatarTone.entries.random(random),
        // Rastgele göz
        eyes = AvatarEyes.entries.random(random),
        // Rastgele ifade
        expression = AvatarExpression.entries.random(random),
        // Başlangıç aksesuarlarından biri
        accessory = STARTER_ACCESSORIES.random(random)
    )

    // Sınıfa ait sabit değerler
    private companion object {
        // Yeni profilde çıkabilecek aksesuarlar (aksesuarsız gelme şansı daha yüksek olsun diye NONE iki kez var)
        val STARTER_ACCESSORIES = listOf(
            // Aksesuarsız
            AvatarAccessory.NONE,
            // Aksesuarsız
            AvatarAccessory.NONE,
            // Yaprak
            AvatarAccessory.LEAF,
            // Fiyonk
            AvatarAccessory.BOW,
            // Yıldız
            AvatarAccessory.STAR,
            // Gözlük
            AvatarAccessory.GLASSES,
            // Kulaklık
            AvatarAccessory.HEADPHONES
        )
    }
}
