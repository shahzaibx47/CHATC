package com.chatc.app.domain.repository

import com.chatc.app.domain.model.Update
import com.chatc.app.domain.model.UpdateType
import kotlinx.coroutines.flow.Flow

interface UpdateRepository {
    fun observeActiveUpdates(): Flow<List<Update>>
    fun observeMyUpdates(): Flow<List<Update>>
    fun observeUpdate(id: String): Flow<Update?>
    suspend fun getUpdate(id: String): Update?

    suspend fun createTextUpdate(text: String, backgroundColor: String): Result<String>
    suspend fun createMediaUpdate(localUri: String, type: UpdateType, caption: String): Result<String>
    suspend fun markViewed(updateId: String)
    suspend fun toggleReaction(updateId: String, emoji: String)
    suspend fun deleteUpdate(updateId: String): Result<Unit>
    suspend fun pruneExpired()
}
