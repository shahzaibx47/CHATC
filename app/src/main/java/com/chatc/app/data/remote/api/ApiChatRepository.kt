package com.chatc.app.data.remote.api

import com.chatc.app.core.database.ChatDao
import com.chatc.app.core.database.MessageDao
import com.chatc.app.core.network.AddParticipantsRequest
import com.chatc.app.core.network.ChatcApi
import com.chatc.app.core.network.CreateDirectChatRequest
import com.chatc.app.core.network.CreateGroupRequest
import com.chatc.app.core.network.SetAdminRequest
import com.chatc.app.core.network.SetArchivedRequest
import com.chatc.app.core.network.SetMutedRequest
import com.chatc.app.core.network.SetPinnedRequest
import com.chatc.app.core.network.SetTypingRequest
import com.chatc.app.core.network.UpdateAnnouncementRequest
import com.chatc.app.core.network.UpdateGroupInfoRequest
import com.chatc.app.data.mapper.toDomain
import com.chatc.app.data.mapper.toEntity
import com.chatc.app.domain.model.Chat
import com.chatc.app.domain.repository.ChatRepository
import com.chatc.app.domain.repository.StorageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ApiChatRepository @Inject constructor(
    private val api: ChatcApi,
    private val chatDao: ChatDao,
    private val messageDao: MessageDao,
    private val storageRepository: StorageRepository,
) : ChatRepository {

    override fun observeChats(archived: Boolean): Flow<List<Chat>> =
        if (archived) {
            chatDao.observeArchived().map { entities -> entities.map { it.toDomain() } }
        } else {
            chatDao.observeActive().map { entities -> entities.map { it.toDomain() } }
        }

    override fun observeChat(chatId: String): Flow<Chat?> =
        chatDao.observeChat(chatId).map { it?.toDomain() }

    override suspend fun getChat(chatId: String): Chat? {
        val local = chatDao.getChat(chatId)?.toDomain()

        return runCatching {
            val response = api.getChat(chatId)

            check(response.success) {
                response.message ?: "Unable to fetch chat."
            }

            val remote = response.chat.toDomain()

            chatDao.upsert(remote.toEntity())

            remote
        }.getOrDefault(local)
    }

    override suspend fun createOrGetDirectChat(
        otherUserId: String
    ): Result<String> = runCatching {

        val response = api.createOrGetDirectChat(
            CreateDirectChatRequest(otherUserId)
        )

        check(response.success) {
            response.message ?: "Unable to create direct chat."
        }

        val chat = response.chat.toDomain()

        chatDao.upsert(chat.toEntity())

        chat.id
    }

    override suspend fun createGroup(
        name: String,
        description: String,
        participantIds: List<String>,
        photoUri: String?,
    ): Result<String> = runCatching {
        var photoUrl: String? = null
        if (photoUri != null) {
            photoUrl = storageRepository.upload(
                path = "groups/${System.currentTimeMillis()}.jpg",
                localUri = photoUri,
            ).getOrNull()
        }
        val request = CreateGroupRequest(
            name = name,
            description = description,
            participantIds = participantIds,
            photoUrl = photoUrl,
        )
        val chat = api.createGroup(request).toDomain()
        chatDao.upsert(chat.toEntity())
        chat.id
    }

    override suspend fun updateGroupInfo(
        chatId: String,
        name: String?,
        description: String?,
        photoUri: String?,
    ): Result<Unit> = runCatching {
        var photoUrl: String? = null
        if (photoUri != null) {
            photoUrl = storageRepository.upload(
                path = "groups/$chatId.jpg",
                localUri = photoUri,
            ).getOrNull()
        }
        val request = UpdateGroupInfoRequest(name = name, description = description, photoUrl = photoUrl)
        val chat = api.updateGroupInfo(chatId, request).toDomain()
        chatDao.upsert(chat.toEntity())
    }

    override suspend fun updateAnnouncement(chatId: String, text: String): Result<Unit> = runCatching {
        val chat = api.updateAnnouncement(chatId, UpdateAnnouncementRequest(text)).toDomain()
        chatDao.upsert(chat.toEntity())
    }

    override suspend fun addParticipants(chatId: String, userIds: List<String>): Result<Unit> = runCatching {
        val chat = api.addParticipants(chatId, AddParticipantsRequest(userIds)).toDomain()
        chatDao.upsert(chat.toEntity())
    }

    override suspend fun removeParticipant(chatId: String, userId: String): Result<Unit> = runCatching {
        val chat = api.removeParticipant(chatId, userId).toDomain()
        chatDao.upsert(chat.toEntity())
    }

    override suspend fun setAdmin(chatId: String, userId: String, isAdmin: Boolean): Result<Unit> = runCatching {
        val chat = api.setAdmin(chatId, SetAdminRequest(userId, isAdmin)).toDomain()
        chatDao.upsert(chat.toEntity())
    }

    override suspend fun leaveGroup(chatId: String): Result<Unit> = runCatching {
        api.leaveGroup(chatId)
        chatDao.delete(chatId)
    }

    override suspend fun deleteGroup(chatId: String): Result<Unit> = runCatching {
        api.deleteGroup(chatId)
        chatDao.delete(chatId)
        messageDao.clearChat(chatId)
    }

    override suspend fun setPinned(chatId: String, pinned: Boolean) {
        chatDao.setPinned(chatId, pinned)
        runCatching { api.setPinned(chatId, SetPinnedRequest(pinned)) }
    }

    override suspend fun setArchived(chatId: String, archived: Boolean) {
        chatDao.setArchived(chatId, archived)
        runCatching { api.setArchived(chatId, SetArchivedRequest(archived)) }
    }

    override suspend fun setMuted(chatId: String, muted: Boolean) {
        chatDao.setMuted(chatId, muted)
        runCatching { api.setMuted(chatId, SetMutedRequest(muted)) }
    }

    override suspend fun clearChat(chatId: String) {
        messageDao.clearChat(chatId)
        runCatching { api.clearChat(chatId) }
    }

    override suspend fun deleteChat(chatId: String) {
        chatDao.delete(chatId)
        messageDao.clearChat(chatId)
        runCatching { api.deleteChat(chatId) }
    }

    override suspend fun markRead(chatId: String) {
        chatDao.clearUnread(chatId)
        runCatching { api.markChatRead(chatId) }
    }

    override suspend fun setTyping(chatId: String, isTyping: Boolean) {
        runCatching { api.setTyping(chatId, SetTypingRequest(isTyping)) }
    }

    override suspend fun createInviteCode(chatId: String): Result<String> = runCatching {
        api.createChatInviteCode(chatId).inviteCode
    }

    override suspend fun joinByInviteCode(code: String): Result<String> = runCatching {
        val chat = api.joinChatByInviteCode(code).toDomain()
        chatDao.upsert(chat.toEntity())
        chat.id
    }
}
