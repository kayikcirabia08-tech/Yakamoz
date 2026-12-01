package com.rabis.yakamoz.domain.repository

import com.rabis.yakamoz.domain.model.AuthResult
import com.rabis.yakamoz.domain.model.AuthUser
import kotlinx.coroutines.flow.Flow

// Kimlik doğrulama (giriş, kayıt, çıkış) işlemlerinin arayüzü.
// Firebase'i bilmez, gerçek uygulaması data katmanındadır.
interface AuthRepository {

    // Oturum açmış kullanıcıyı yayan akış. Oturum yoksa null yayar.
    // Giriş, kayıt veya çıkış olduğunda yeni değeri kendiliğinden gönderir.
    val currentUser: Flow<AuthUser?>

    // E-posta ve şifreyle giriş yapar
    suspend fun signIn(email: String, password: String): AuthResult

    // Yeni hesap oluşturur ve doğrulama e-postası gönderir.
    // Doğrulama e-postası gönderilemese bile kayıt başarılı sayılır.
    suspend fun register(email: String, password: String): AuthResult

    // Google hesabından alınan kimlik jetonuyla giriş yapar.
    // Bu Google hesabıyla ilk kez giriliyorsa Firebase hesabı otomatik oluşturur.
    suspend fun signInWithGoogle(idToken: String): AuthResult

    // Şifre sıfırlama e-postası gönderir.
    // Bu adrese kayıtlı hesap olmasa bile başarılı döner, böylece hesap var mı yok mu belli olmaz.
    suspend fun sendPasswordReset(email: String): AuthResult

    // Oturumdaki kullanıcının bilgisini sunucudan yeniler (ör. e-posta doğrulandı mı).
    // Yenilenen bilgi currentUser akışından yayılır. Hesap silinmiş veya kapatılmışsa oturum kapatılır.
    suspend fun refreshUser()

    // Oturumu kapatır
    fun signOut()
}
