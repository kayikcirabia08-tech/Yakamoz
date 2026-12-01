package com.rabis.yakamoz.core.di

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

// Hilt'e Firebase nesnelerinin nasıl oluşturulacağını anlatan modül
@Module
// Bu modüldeki nesneler uygulama açık kaldığı sürece yaşar
@InstallIn(SingletonComponent::class)
object FirebaseModule {

    // FirebaseAuth istendiğinde bu fonksiyon çalışır
    @Provides
    // Uygulama boyunca tek bir nesne kullanılsın
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()

    // FirebaseFirestore istendiğinde bu fonksiyon çalışır
    @Provides
    // Uygulama boyunca tek bir nesne kullanılsın
    @Singleton
    fun provideFirestore(): FirebaseFirestore = FirebaseFirestore.getInstance()
}
