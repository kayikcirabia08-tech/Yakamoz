package com.rabis.yakamoz.core.di

import com.rabis.yakamoz.data.repository.AuthRepositoryImpl
import com.rabis.yakamoz.data.repository.ContainerRepositoryImpl
import com.rabis.yakamoz.data.repository.FocusRepositoryImpl
import com.rabis.yakamoz.data.repository.FriendRepositoryImpl
import com.rabis.yakamoz.data.local.SocialPreferencesStore
import com.rabis.yakamoz.domain.repository.SocialPreferencesRepository
import com.rabis.yakamoz.data.repository.NudgeRepositoryImpl
import com.rabis.yakamoz.data.repository.PointsRepositoryImpl
import com.rabis.yakamoz.data.repository.ProfileRepositoryImpl
import com.rabis.yakamoz.data.repository.SettingsRepositoryImpl
import com.rabis.yakamoz.domain.repository.AuthRepository
import com.rabis.yakamoz.domain.repository.ContainerRepository
import com.rabis.yakamoz.domain.repository.FocusRepository
import com.rabis.yakamoz.domain.repository.FriendRepository
import com.rabis.yakamoz.domain.repository.NudgeRepository
import com.rabis.yakamoz.domain.repository.PointsRepository
import com.rabis.yakamoz.domain.repository.ProfileRepository
import com.rabis.yakamoz.domain.repository.SettingsRepository
import dagger.Binds
import dagger.Module
import com.rabis.yakamoz.data.repository.SharedRoomRepositoryImpl
import com.rabis.yakamoz.data.repository.BoardRepositoryImpl
import com.rabis.yakamoz.domain.repository.BoardRepository
import com.rabis.yakamoz.domain.repository.SharedRoomRepository
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

// Hilt'e hangi repository arayüzü için hangi gerçek sınıfı vereceğini söyleyen modül
@Module
// Bu bağlantılar uygulama boyunca geçerli
@InstallIn(SingletonComponent::class)
// @Binds kullanan modüller soyut (abstract) olmak zorunda
abstract class RepositoryModule {

    // SettingsRepository istendiğinde SettingsRepositoryImpl verilsin
    @Binds
    // Uygulama boyunca tek bir nesne kullanılsın
    @Singleton
    abstract fun bindSettingsRepository(
        // Hilt'in oluşturacağı gerçek sınıf
        impl: SettingsRepositoryImpl
    ): SettingsRepository

    // AuthRepository istendiğinde AuthRepositoryImpl verilsin
    @Binds
    // Uygulama boyunca tek bir nesne kullanılsın
    @Singleton
    abstract fun bindAuthRepository(
        // Hilt'in oluşturacağı gerçek sınıf
        impl: AuthRepositoryImpl
    ): AuthRepository

    // ProfileRepository istendiğinde ProfileRepositoryImpl verilsin
    @Binds
    // Uygulama boyunca tek bir nesne kullanılsın
    @Singleton
    abstract fun bindProfileRepository(
        // Hilt'in oluşturacağı gerçek sınıf
        impl: ProfileRepositoryImpl
    ): ProfileRepository

    // ContainerRepository istendiğinde ContainerRepositoryImpl verilsin
    @Binds
    // Uygulama boyunca tek bir nesne kullanılsın
    @Singleton
    abstract fun bindContainerRepository(
        // Hilt'in oluşturacağı gerçek sınıf
        impl: ContainerRepositoryImpl
    ): ContainerRepository

    // FocusRepository istendiğinde FocusRepositoryImpl verilsin
    @Binds
    // Uygulama boyunca tek bir nesne kullanılsın (sayacın tek sahibi)
    @Singleton
    abstract fun bindFocusRepository(
        // Hilt'in oluşturacağı gerçek sınıf
        impl: FocusRepositoryImpl
    ): FocusRepository

    // PointsRepository istendiğinde PointsRepositoryImpl verilsin
    @Binds
    // Uygulama boyunca tek bir nesne kullanılsın
    @Singleton
    abstract fun bindPointsRepository(
        // Hilt'in oluşturacağı gerçek sınıf
        impl: PointsRepositoryImpl
    ): PointsRepository

    // FriendRepository istendiğinde FriendRepositoryImpl verilsin
    @Binds
    // Uygulama boyunca tek bir nesne kullanılsın
    @Singleton
    abstract fun bindFriendRepository(
        // Hilt'in oluşturacağı gerçek sınıf
        impl: FriendRepositoryImpl
    ): FriendRepository

    // NudgeRepository istendiğinde NudgeRepositoryImpl verilsin
    @Binds
    // Uygulama boyunca tek bir nesne kullanılsın
    @Singleton
    abstract fun bindNudgeRepository(
        // Hilt'in oluşturacağı gerçek sınıf
        impl: NudgeRepositoryImpl
    ): NudgeRepository

    // SocialPreferencesRepository istendiğinde telefondaki ayarlar deposu verilsin
    @Binds
    // Uygulama boyunca tek bir nesne kullanılsın
    @Singleton
    abstract fun bindSocialPreferencesRepository(
        // Hilt'in oluşturacağı gerçek sınıf
        impl: SocialPreferencesStore
    ): SocialPreferencesRepository

    // SharedRoomRepository istendiğinde SharedRoomRepositoryImpl verilsin
    @Binds
    // Uygulama boyunca tek bir nesne kullanılsın (temizlik kilidi tek olsun)
    @Singleton
    abstract fun bindSharedRoomRepository(
        // Hilt'in oluşturacağı gerçek sınıf
        impl: SharedRoomRepositoryImpl
    ): SharedRoomRepository

    // BoardRepository istendiğinde BoardRepositoryImpl verilsin
    @Binds
    // Uygulama boyunca tek bir nesne
    @Singleton
    abstract fun bindBoardRepository(
        // Hilt'in oluşturacağı gerçek sınıf
        impl: BoardRepositoryImpl
    ): BoardRepository
}
