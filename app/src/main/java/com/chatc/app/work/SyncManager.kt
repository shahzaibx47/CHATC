package com.chatc.app.work

import com.chatc.app.core.common.ConnectivityMonitor
import com.chatc.app.di.ApplicationScope
import com.chatc.app.domain.repository.MessageRepository
import com.chatc.app.domain.repository.UpdateRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** Prunes expired updates and schedules offline-queue sync on (re)connect. */
@Singleton
class SyncManager @Inject constructor(
    private val connectivity: ConnectivityMonitor,
    private val syncScheduler: SyncScheduler,
    private val updateRepository: UpdateRepository,
    private val messageRepository: MessageRepository,
    @ApplicationScope private val scope: CoroutineScope,
) {
    @Volatile
    private var started = false

    fun start() {
        if (started) return
        started = true
        scope.launch {
            runCatching { updateRepository.pruneExpired() }
            runCatching { messageRepository.syncPendingMessages() }
            syncScheduler.scheduleMessageSync()
            connectivity.isOnline.collect { online ->
                if (online) syncScheduler.scheduleMessageSync()
            }
        }
    }
}
