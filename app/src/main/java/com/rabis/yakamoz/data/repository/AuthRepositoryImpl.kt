package com.rabis.yakamoz.data.repository

import com.rabis.yakamoz.data.mapper.toAuthError
import com.rabis.yakamoz.data.mapper.toDomain
import com.rabis.yakamoz.data.remote.FirebaseAuthDataSource
import com.rabis.yakamoz.domain.model.AuthError
import com.rabis.yakamoz.domain.model.AuthResult
import com.rabis.yakamoz.domain.model.AuthUser
import com.rabis.yakamoz.domain.repository.AuthRepository
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import javax.inject.Inject

// AuthRepository arayüzünün Firebase ile çalışan gerçek uygulaması.
// Firebase hatalarını yakalar ve AuthResult'a çevirir, böylece üst katmanlar Firebase görmez.
class AuthRepositoryImpl @Inject constructor(
    // Firebase Auth ile konuşan veri kaynağı
    private val dataSource: FirebaseAuthDataSource
) : AuthRepository {

    // Kullanıcı bilgisi yenilendiğinde artan sayaç. Firebase yenilemeden sonra haber vermediği için
    // bu sayaç değişince güncel kullanıcı bilgisi akışa tekrar gönderilir.
    private val refreshCount = MutableStateFlow(0)

    // Firebase kullanıcısını AuthUser modeline çevirerek yay
    override val currentUser: Flow<AuthUser?> = combine(
        // Oturum değişiklikleri
        dataSource.currentUser,
        // Yenileme sayacı
        refreshCount
    ) { firebaseUser, _ ->
        // Oturum varsa güncel bilgileriyle modele çevir, yoksa null bırak
        firebaseUser?.toDomain()
    }
        // Bilgi değişmediyse (ör. yenileme bir şey değiştirmedi) tekrar yayma
        .distinctUntilChanged()

    // Kullanıcı bilgisini sunucudan yenile
    override suspend fun refreshUser() {
        // Hata durumlarını ayrı ayrı ele al
        try {
            // Firebase'den güncel bilgiyi çek
            dataSource.reloadCurrentUser()
            // Sayacı artır, böylece currentUser güncel bilgiyi yayar
            refreshCount.update { it + 1 }
        } catch (e: CancellationException) {
            // İşlem iptal edildiyse iptali yukarı ilet
            throw e
        } catch (_: FirebaseAuthInvalidUserException) {
            // Hesap silinmiş veya devre dışı bırakılmış: oturumu kapat
            dataSource.signOut()
        } catch (_: Exception) {
            // İnternet yok gibi geçici hatalar: sessizce geç, bir sonraki açılışta tekrar denenir
        }
    }

    // Giriş yap ve sonucu AuthResult olarak döndür
    override suspend fun signIn(email: String, password: String): AuthResult = runCatchingAuth {
        // Firebase ile giriş yap
        dataSource.signIn(email, password)
    }

    // Google jetonuyla giriş yap
    override suspend fun signInWithGoogle(idToken: String): AuthResult {
        // Firebase'e jetonla giriş isteği gönder
        val result = runCatchingAuth {
            // Google kimlik bilgisiyle giriş yap
            dataSource.signInWithGoogle(idToken)
        }
        // Geçersiz kimlik hatası burada "e-posta veya şifre hatalı" anlamına gelmez (jeton geçersiz veya süresi dolmuş).
        // Kullanıcıyı yanıltmamak için genel hataya çevir.
        return if (result is AuthResult.Failure && result.error == AuthError.INVALID_CREDENTIALS) {
            // Genel hata
            AuthResult.Failure(AuthError.UNKNOWN)
        } else {
            // Diğer sonuçları olduğu gibi döndür
            result
        }
    }

    // Kayıt ol, ardından doğrulama e-postası göndermeyi dene
    override suspend fun register(email: String, password: String): AuthResult = runCatchingAuth {
        // Hesabı oluştur. Firebase bu kullanıcıyla otomatik olarak oturum da açar.
        val user = dataSource.register(email, password)
        // Kullanıcı oluştuysa doğrulama e-postası göndermeyi dene
        if (user != null) {
            // E-posta gönderilemezse kayıt bozulmasın diye bu adımın hatası ayrıca yakalanır
            try {
                // Doğrulama e-postasını gönder
                dataSource.sendEmailVerification(user)
            } catch (e: CancellationException) {
                // İşlem iptal edildiyse iptali yukarı ilet (coroutine kuralı)
                throw e
            } catch (_: Exception) {
                // Doğrulama e-postası gönderilemedi. Giriş engellenmediği için kayıt yine başarılı sayılır.
            }
        }
    }

    // Şifre sıfırlama e-postası gönder
    override suspend fun sendPasswordReset(email: String): AuthResult {
        // Firebase'e isteği gönder ve sonucu al
        val result = runCatchingAuth {
            // Sıfırlama e-postasını gönder
            dataSource.sendPasswordReset(email)
        }
        // Hesap bulunamadıysa bunu başarı gibi göster, böylece bir e-postanın kayıtlı olup olmadığı öğrenilemez
        return if (result is AuthResult.Failure && result.error == AuthError.INVALID_CREDENTIALS) {
            // Hesap yok ama kullanıcıya "gönderildi" denecek
            AuthResult.Success
        } else {
            // Diğer durumlarda sonucu olduğu gibi döndür (ağ hatası gibi)
            result
        }
    }

    // Oturumu kapat
    override fun signOut() {
        // Firebase oturumunu kapat
        dataSource.signOut()
    }

    // Verilen işlemi çalıştırır, hata olursa AuthResult.Failure'a çevirir
    private suspend fun runCatchingAuth(block: suspend () -> Unit): AuthResult = try {
        // İşlemi çalıştır
        block()
        // Hata çıkmadıysa başarılı
        AuthResult.Success
    } catch (e: CancellationException) {
        // İşlem iptal edildiyse (ör. ekran kapandı) iptali yutma, yukarı ilet
        throw e
    } catch (e: Exception) {
        // Firebase hatasını uygulamanın hata türüne çevir
        AuthResult.Failure(e.toAuthError())
    }
}
