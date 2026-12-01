package com.rabis.yakamoz.data.remote

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

// Firebase Authentication ile doğrudan konuşan tek sınıf.
// Hataları yakalamaz, yakalama ve çevirme işi repository'nindir.
@Singleton
class FirebaseAuthDataSource @Inject constructor(
    // Hilt'in FirebaseModule üzerinden verdiği FirebaseAuth nesnesi
    private val auth: FirebaseAuth
) {

    // Sınıf oluşturulduğunda bir kez çalışır
    init {
        // Doğrulama ve şifre sıfırlama e-postaları telefonun dilinde (Türkçe/İngilizce) gönderilsin
        auth.useAppLanguage()
    }

    // Oturum durumunu Flow olarak yayar. Firebase'in dinleyicisini callbackFlow ile Flow'a çevirir.
    // Bu dinleyici telefonun içinde çalışır, Firestore okuması harcamaz.
    val currentUser: Flow<FirebaseUser?> = callbackFlow {
        // Oturum her değiştiğinde (giriş, kayıt, çıkış) Firebase'in çağıracağı dinleyici
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            // Güncel kullanıcıyı akışa gönder (oturum yoksa null)
            trySend(firebaseAuth.currentUser)
        }
        // Dinleyiciyi Firebase'e kaydet. Firebase ilk durumu da hemen bildirir.
        auth.addAuthStateListener(listener)
        // Akışı dinleyen kalmayınca dinleyiciyi kaldır, bellek sızıntısı olmasın
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    // E-posta ve şifreyle giriş yapar, işlem bitene kadar bekler
    suspend fun signIn(email: String, password: String) {
        // Firebase'in giriş görevini başlat ve sonucunu bekle
        auth.signInWithEmailAndPassword(email, password).await()
    }

    // Google kimlik jetonuyla giriş yapar. Hesap yoksa Firebase otomatik oluşturur.
    suspend fun signInWithGoogle(idToken: String) {
        // Google jetonunu Firebase'in anlayacağı kimlik bilgisine çevir
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        // Bu kimlik bilgisiyle giriş yap ve sonucunu bekle
        auth.signInWithCredential(credential).await()
    }

    // Yeni hesap oluşturur ve oluşturulan kullanıcıyı döndürür
    suspend fun register(email: String, password: String): FirebaseUser? {
        // Hesap oluşturma görevini başlat, sonucunu bekle ve içindeki kullanıcıyı döndür
        return auth.createUserWithEmailAndPassword(email, password).await().user
    }

    // Verilen kullanıcıya doğrulama e-postası gönderir
    suspend fun sendEmailVerification(user: FirebaseUser) {
        // Doğrulama e-postası görevini başlat ve bitmesini bekle
        user.sendEmailVerification().await()
    }

    // Şifre sıfırlama e-postası gönderir
    suspend fun sendPasswordReset(email: String) {
        // Sıfırlama e-postası görevini başlat ve bitmesini bekle
        auth.sendPasswordResetEmail(email).await()
    }

    // Oturumdaki kullanıcının bilgisini sunucudan yeniler (ör. e-posta doğrulama durumu).
    // Firebase bu yenilemeden sonra oturum dinleyicisini çağırmaz, haber verme işi repository'nindir.
    suspend fun reloadCurrentUser() {
        // Oturum varsa kullanıcı bilgisini yenile ve bitmesini bekle
        auth.currentUser?.reload()?.await()
    }

    // Oturumu kapatır. Dinleyici null yayar ve ekran giriş ekranına döner.
    fun signOut() {
        // Firebase oturumunu kapat
        auth.signOut()
    }
}
