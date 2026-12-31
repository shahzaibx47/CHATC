package com.chatc.app

import android.app.Application
import android.util.Log
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.util.DebugLogger
import com.chatc.app.core.common.FirebaseBootstrap
import com.chatc.app.core.notifications.NotificationHelper
import com.chatc.app.work.SyncManager
import com.chatc.app.core.mock.MockDataSeeder
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class ChatcApp : Application(), Configuration.Provider, ImageLoaderFactory {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var syncManager: SyncManager
    @Inject lateinit var mockDataSeeder: MockDataSeeder

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .crossfade(enable = true)
            .logger(DebugLogger(Log.WARN))
            .build()
    }

    override fun onCreate() {
        super.onCreate()
        // Initialise Firebase (Auth only).
        FirebaseBootstrap.initialize(this)
        notificationHelper.createChannels()
        syncManager.start()
        mockDataSeeder.seedIfEmpty()
    }
}
