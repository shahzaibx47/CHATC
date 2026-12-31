package com.chatc.app.data.remote.api

import com.chatc.app.core.database.UpdateDao
import com.chatc.app.core.network.ChatcApi
import com.chatc.app.core.network.CreateMediaUpdateRequest
import com.chatc.app.core.network.CreateTextUpdateRequest
import com.chatc.app.core.network.ToggleReactionRequest
import com.chatc.app.data.mapper.toDomain
import com.chatc.app.data.mapper.toEntity
import com.chatc.app.domain.model.Update
import com.chatc.app.domain.model.UpdateType
import com.chatc.app.domain.repository.StorageRepository
import com.chatc.app.domain.repository.UpdateRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ApiUpdateRepository @Inject constructor(
    private val api: ChatcApi,
    private val updateDao: UpdateDao,
    private val storageRepository: StorageRepository,
) : UpdateRepository {

    private val currentUid: String
        get() = FirebaseAuth.getInstance().currentUser?.uid ?: ""

    override fun observeActiveUpdates(): Flow<List<Update>> =
        updateDao.observeActive(System.currentTimeMillis()).map { entities -> entities.map { it.toDomain() } }

    override fun observeMyUpdates(): Flow<List<Update>> =
        updateDao.observeByAuthor(currentUid, System.currentTimeMillis()).map { entities -> entities.map { it.toDomain() } }

    override fun observeUpdate(id: String): Flow<Update?> =
        updateDao.observe(id).map { it?.toDomain() }

    override suspend fun getUpdate(id: String): Update? {
        val local = updateDao.get(id)?.toDomain()
        return runCatching {
            val remote = api.getUpdate(id).toDomain()
            updateDao.upsert(remote.toEntity())
            remote
        }.getOrDefault(local)
    }

    override suspend fun createTextUpdate(text: String, backgroundColor: String): Result<String> = runCatching {
        val request = CreateTextUpdateRequest(text = text, backgroundColor = backgroundColor)
        val update = api.createTextUpdate(request).toDomain()
        updateDao.upsert(update.toEntity())
        update.id
    }

    override suspend fun createMediaUpdate(
        localUri: String,
        type: UpdateType,
        caption: String,
    ): Result<String> = runCatching {
        val mediaUrl = storageRepository.upload(
            path = "updates/${UUID.randomUUID()}",
            localUri = localUri,
        ).getOrThrow()

        val request = CreateMediaUpdateRequest(
            mediaUrl = mediaUrl,
            type = type.name,
            caption = caption,
        )
        val update = api.createMediaUpdate(request).toDomain()
        updateDao.upsert(update.toEntity())
        update.id
    }

    override suspend fun markViewed(updateId: String) {
        runCatching { api.markUpdateViewed(updateId) }
    }

    override suspend fun toggleReaction(updateId: String, emoji: String) {
        runCatching { api.toggleUpdateReaction(updateId, ToggleReactionRequest(emoji)) }
    }

    override suspend fun deleteUpdate(updateId: String): Result<Unit> = runCatching {
        api.deleteUpdate(updateId)
        updateDao.delete(updateId)
    }

    override suspend fun pruneExpired() {
        val now = System.currentTimeMillis()
        updateDao.pruneExpired(now)
        runCatching { api.pruneExpiredUpdates() }
    }
}
