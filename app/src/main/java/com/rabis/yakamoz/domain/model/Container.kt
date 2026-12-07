package com.rabis.yakamoz.domain.model

// Konteynerin türü
enum class ContainerType {
    // Kullanıcının dışarıya kapalı, tek kişilik konteyneri
    PERSONAL,

    // Davetle girilen özel konteyner (Faz 3)
    PRIVATE,

    // Herkese açık konteyner (Faz 4)
    PUBLIC
}

// Konteyner kimlikleriyle ilgili kurallar
object ContainerIds {
    // Kişisel konteyner kimliğinin öneki
    private const val PERSONAL_PREFIX = "personal_"

    // Kullanıcının kişisel konteynerinin kimliğini üretir (ör. "personal_abc123")
    fun personal(uid: String): String = PERSONAL_PREFIX + uid

    // Kimlik bir kişisel konteynere mi ait
    fun isPersonal(containerId: String): Boolean = containerId.startsWith(PERSONAL_PREFIX)
}
