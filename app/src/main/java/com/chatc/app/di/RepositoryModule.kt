package com.chatc.app.di

import com.chatc.app.core.datastore.SettingsRepositoryImpl
import com.chatc.app.data.remote.api.ApiCallRepository
import com.chatc.app.data.remote.api.ApiChatRepository
import com.chatc.app.data.remote.api.ApiCommunityRepository
import com.chatc.app.data.remote.api.ApiContactRepository
import com.chatc.app.data.remote.api.ApiMessageRepository
import com.chatc.app.data.remote.api.ApiModerationRepository
import com.chatc.app.data.remote.api.ApiStorageRepository
import com.chatc.app.data.remote.api.ApiUpdateRepository
import com.chatc.app.data.remote.api.ApiUserRepository
import com.chatc.app.data.remote.firebase.FirebaseAuthRepository
import com.chatc.app.data.repository.DefaultSearchRepository
import com.chatc.app.domain.repository.AuthRepository
import com.chatc.app.domain.repository.CallRepository
import com.chatc.app.domain.repository.ChatRepository
import com.chatc.app.domain.repository.CommunityRepository
import com.chatc.app.domain.repository.ContactRepository
import com.chatc.app.domain.repository.MessageRepository
import com.chatc.app.domain.repository.ModerationRepository
import com.chatc.app.domain.repository.SearchRepository
import com.chatc.app.domain.repository.SettingsRepository
import com.chatc.app.domain.repository.StorageRepository
import com.chatc.app.domain.repository.UpdateRepository
import com.chatc.app.domain.repository.UserRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Hilt Repository Module for Hybrid Architecture:
 * - AuthRepository binds to FirebaseAuthRepository for Firebase Auth.
 * - All other repositories bind to Api*Repository implementations backed by PostgreSQL REST API.
 */
@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideAuthRepository(impl: FirebaseAuthRepository): AuthRepository = impl

    @Provides
    @Singleton
    fun provideUserRepository(impl: ApiUserRepository): UserRepository = impl

    @Provides
    @Singleton
    fun provideChatRepository(impl: ApiChatRepository): ChatRepository = impl

    @Provides
    @Singleton
    fun provideMessageRepository(impl: ApiMessageRepository): MessageRepository = impl

    @Provides
    @Singleton
    fun provideCallRepository(impl: ApiCallRepository): CallRepository = impl

    @Provides
    @Singleton
    fun provideCommunityRepository(impl: ApiCommunityRepository): CommunityRepository = impl

    @Provides
    @Singleton
    fun provideUpdateRepository(impl: ApiUpdateRepository): UpdateRepository = impl

    @Provides
    @Singleton
    fun provideContactRepository(impl: ApiContactRepository): ContactRepository = impl

    @Provides
    @Singleton
    fun provideStorageRepository(impl: ApiStorageRepository): StorageRepository = impl

    @Provides
    @Singleton
    fun provideModerationRepository(impl: ApiModerationRepository): ModerationRepository = impl

    @Provides
    @Singleton
    fun provideSearchRepository(impl: DefaultSearchRepository): SearchRepository = impl

    @Provides
    @Singleton
    fun provideSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository = impl
}
