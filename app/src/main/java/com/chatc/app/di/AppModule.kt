package com.chatc.app.di

import android.content.Context
import androidx.room.Room
import com.chatc.app.BuildConfig
import com.chatc.app.core.common.ConnectivityMonitor
import com.chatc.app.core.common.NetworkMonitor
import com.chatc.app.core.database.BlockedUserDao
import com.chatc.app.core.database.CallDao
import com.chatc.app.core.database.ChatDao
import com.chatc.app.core.database.ChatcDatabase
import com.chatc.app.core.database.CommunityDao
import com.chatc.app.core.database.ContactDao
import com.chatc.app.core.database.MessageDao
import com.chatc.app.core.database.UpdateDao
import com.chatc.app.core.database.UserDao
import com.chatc.app.core.network.BackendApi
import com.chatc.app.core.network.ChatcApi
import com.chatc.app.core.network.RetrofitBackendApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideConnectivityMonitor(impl: NetworkMonitor): ConnectivityMonitor = impl

    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(): CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ChatcDatabase =
        Room.databaseBuilder(context, ChatcDatabase::class.java, ChatcDatabase.NAME)
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun provideUserDao(db: ChatcDatabase): UserDao = db.userDao()
    @Provides fun provideChatDao(db: ChatcDatabase): ChatDao = db.chatDao()
    @Provides fun provideMessageDao(db: ChatcDatabase): MessageDao = db.messageDao()
    @Provides fun provideCallDao(db: ChatcDatabase): CallDao = db.callDao()
    @Provides fun provideCommunityDao(db: ChatcDatabase): CommunityDao = db.communityDao()
    @Provides fun provideUpdateDao(db: ChatcDatabase): UpdateDao = db.updateDao()
    @Provides fun provideContactDao(db: ChatcDatabase): ContactDao = db.contactDao()
    @Provides fun provideBlockedUserDao(db: ChatcDatabase): BlockedUserDao = db.blockedUserDao()

    @Provides
    @Singleton
    fun provideOkHttpClient(
        authInterceptor: com.chatc.app.core.network.FirebaseAuthInterceptor,
    ): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        }
        return OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(authInterceptor)
            .addInterceptor(logging)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient): Retrofit {
        val json = Json { ignoreUnknownKeys = true }
        return Retrofit.Builder()
            .baseUrl(BuildConfig.CHATC_API_BASE_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }

    @Provides
    @Singleton
    fun provideChatcApi(retrofit: Retrofit): ChatcApi = retrofit.create(ChatcApi::class.java)

    @Provides
    @Singleton
    fun provideBackendApi(api: ChatcApi): BackendApi = RetrofitBackendApi(api)
}
