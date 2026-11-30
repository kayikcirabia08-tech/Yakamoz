package com.rabis.yakamoz.data.mapper

import com.google.firebase.auth.FirebaseUser
import com.rabis.yakamoz.domain.model.AuthUser

// Firebase'in kullanıcı nesnesini uygulamanın AuthUser modeline çevirir
fun FirebaseUser.toDomain(): AuthUser = AuthUser(
    // Firebase'deki benzersiz kullanıcı kimliği
    uid = uid,
    // Kullanıcının e-posta adresi
    email = email,
    // E-posta doğrulandı mı
    isEmailVerified = isEmailVerified
)
