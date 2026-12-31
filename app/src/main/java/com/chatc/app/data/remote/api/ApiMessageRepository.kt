package com.chatc.app.data.remote.api

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import com.chatc.app.core.database.ChatDao
import com.chatc.app.core.database.MessageDao
import com.chatc.app.core.network.ChatcApi
import com.chatc.app.core.network.EditMessageRequest
import com.chatc.app.core.network.ForwardMessageRequest
import com.chatc.app.core.network.SendContactMessageRequest
import com.chatc.app.core.network.SendLocationMessageRequest
import com.chatc.app.core.network.SendMediaMessageRequest
import com.chatc.app.core.network.SendTextMessageRequest
import com.chatc.app.core.network.SyncPendingMessagesRequest
import com.chatc.app.core.network.ToggleReactionRequest
import com.chatc.app.data.mapper.toDomain
import com.chatc.app.data.mapper.toEntity
import com.chatc.app.core.database.MessageEntity
import com.chatc.app.core.mock.MockAutoResponder
import com.chatc.app.domain.model.Message
import com.chatc.app.domain.model.MessageStatus
import com.chatc.app.domain.model.MessageType
import com.chatc.app.domain.repository.MessageRepository
import com.chatc.app.domain.repository.StorageRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ApiMessageRepository @Inject constructor(
    private val api: ChatcApi,
    private val messageDao: MessageDao,
    private val chatDao: ChatDao,
    private val storageRepository: StorageRepository,
    private val mockAutoResponder: MockAutoResponder,
) : MessageRepository {

    private val currentUid: String
        get() = FirebaseAuth.getInstance().currentUser?.uid ?: "user_default_me"

    override fun messagesPaged(chatId: String): Flow<PagingData<Message>> {
        return Pager(
            config = PagingConfig(pageSize = 30, enablePlaceholders = false),
            pagingSourceFactory = { messageDao.paged(chatId) },
        ).flow.map { pagingData ->
            pagingData.map { entity -> entity.toDomain() }
        }
    }

    override fun observeMessage(messageId: String): Flow<Message?> =
        messageDao.observe(messageId).map { it?.toDomain() }

    override suspend fun getMessage(messageId: String): Message? {
        val local = messageDao.get(messageId)?.toDomain()
        return runCatching {
            val remote = api.getMessage(messageId).toDomain()
            messageDao.upsert(remote.toEntity())
            remote
        }.getOrDefault(local)
    }

    override suspend fun sendText(chatId: String, text: String, replyTo: Message?): Result<String> = runCatching {
        val myId = currentUid
        val now = System.currentTimeMillis()
        val localMsgId = UUID.randomUUID().toString()

        val localEntity = MessageEntity(
            id = localMsgId,
            chatId = chatId,
            senderId = myId,
            type = MessageType.TEXT.name,
            text = text,
            mediaUrl = null,
            localUri = null,
            fileName = null,
            fileSize = null,
            durationMs = null,
            mimeType = null,
            replyToId = replyTo?.id,
            replyPreview = replyTo?.preview(),
            forwardedFrom = null,
            isEdited = false,
            isDeletedForEveryone = false,
            reactionsJson = "{}",
            isPinned = false,
            isStarred = false,
            timestamp = now,
            editedAt = null,
            status = MessageStatus.SENT.name,
            readByJson = "[\"$myId\"]",
            uploadProgress = 100,
            latitude = null,
            longitude = null,
            contactName = null,
            contactPhone = null,
            isDeletedForMe = false,
        )

        // Save locally first so UI updates immediately
        messageDao.upsert(localEntity)
        chatDao.updateLastMessage(
            chatId = chatId,
            messageId = localMsgId,
            preview = text,
            timestamp = now,
            senderId = myId,
            type = MessageType.TEXT.name,
        )

        // Sync with API if available
        runCatching {
            val request = SendTextMessageRequest(
                chatId = chatId,
                text = text,
                replyToId = replyTo?.id,
            )
            val msg = api.sendTextMessage(request).toDomain()
            messageDao.upsert(msg.toEntity())
        }

        // Trigger realistic professional mock auto-reply
        mockAutoResponder.triggerReplyIfNeeded(chatId, text, myId)

        localMsgId
    }

    override suspend fun sendMedia(
        chatId: String,
        localUri: String,
        type: MessageType,
        caption: String,
        replyTo: Message?,
        fileName: String?,
        mimeType: String?,
        fileSize: Long?,
        durationMs: Long?,
    ): Result<String> = runCatching {
        val myId = currentUid
        val now = System.currentTimeMillis()
        val localMsgId = UUID.randomUUID().toString()

        val localEntity = MessageEntity(
            id = localMsgId,
            chatId = chatId,
            senderId = myId,
            type = type.name,
            text = caption,
            mediaUrl = null,
            localUri = localUri,
            fileName = fileName,
            fileSize = fileSize,
            durationMs = durationMs,
            mimeType = mimeType,
            replyToId = replyTo?.id,
            replyPreview = replyTo?.preview(),
            forwardedFrom = null,
            isEdited = false,
            isDeletedForEveryone = false,
            reactionsJson = "{}",
            isPinned = false,
            isStarred = false,
            timestamp = now,
            editedAt = null,
            status = MessageStatus.SENT.name,
            readByJson = "[\"$myId\"]",
            uploadProgress = 100,
            latitude = null,
            longitude = null,
            contactName = null,
            contactPhone = null,
            isDeletedForMe = false,
        )

        messageDao.upsert(localEntity)
        chatDao.updateLastMessage(
            chatId = chatId,
            messageId = localMsgId,
            preview = localEntity.toDomain().preview(),
            timestamp = now,
            senderId = myId,
            type = type.name,
        )

        runCatching {
            val mediaUrl = storageRepository.upload(
                path = "media/$chatId/${UUID.randomUUID()}",
                localUri = localUri,
            ).getOrNull()

            if (mediaUrl != null) {
                val request = SendMediaMessageRequest(
                    chatId = chatId,
                    mediaUrl = mediaUrl,
                    type = type.name,
                    caption = caption,
                    replyToId = replyTo?.id,
                    fileName = fileName,
                    mimeType = mimeType,
                    fileSize = fileSize,
                    durationMs = durationMs,
                )
                val msg = api.sendMediaMessage(request).toDomain().copy(localUri = localUri)
                messageDao.upsert(msg.toEntity())
            }
        }

        mockAutoResponder.triggerReplyIfNeeded(chatId, caption.ifBlank { "Sent a ${type.name.lowercase()}" }, myId)

        localMsgId
    }

    override suspend fun sendLocation(
        chatId: String,
        latitude: Double,
        longitude: Double,
        replyTo: Message?,
    ): Result<String> = runCatching {
        val myId = currentUid
        val now = System.currentTimeMillis()
        val localMsgId = UUID.randomUUID().toString()

        val localEntity = MessageEntity(
            id = localMsgId,
            chatId = chatId,
            senderId = myId,
            type = MessageType.LOCATION.name,
            text = "Shared live location",
            mediaUrl = null, localUri = null, fileName = null, fileSize = null, durationMs = null, mimeType = null,
            replyToId = replyTo?.id, replyPreview = replyTo?.preview(), forwardedFrom = null, isEdited = false,
            isDeletedForEveryone = false, reactionsJson = "{}", isPinned = false, isStarred = false, timestamp = now,
            editedAt = null, status = MessageStatus.SENT.name, readByJson = "[\"$myId\"]", uploadProgress = 100,
            latitude = latitude, longitude = longitude, contactName = null, contactPhone = null, isDeletedForMe = false,
        )

        messageDao.upsert(localEntity)
        chatDao.updateLastMessage(
            chatId = chatId,
            messageId = localMsgId,
            preview = "Shared live location",
            timestamp = now,
            senderId = myId,
            type = MessageType.LOCATION.name,
        )

        runCatching {
            val request = SendLocationMessageRequest(
                chatId = chatId,
                latitude = latitude,
                longitude = longitude,
                replyToId = replyTo?.id,
            )
            val msg = api.sendLocationMessage(request).toDomain()
            messageDao.upsert(msg.toEntity())
        }

        mockAutoResponder.triggerReplyIfNeeded(chatId, "Shared live location", myId)

        localMsgId
    }

    override suspend fun sendContact(
        chatId: String,
        name: String,
        phone: String,
        replyTo: Message?,
    ): Result<String> = runCatching {
        val myId = currentUid
        val now = System.currentTimeMillis()
        val localMsgId = UUID.randomUUID().toString()

        val localEntity = MessageEntity(
            id = localMsgId,
            chatId = chatId,
            senderId = myId,
            type = MessageType.CONTACT.name,
            text = "Contact: $name",
            mediaUrl = null, localUri = null, fileName = null, fileSize = null, durationMs = null, mimeType = null,
            replyToId = replyTo?.id, replyPreview = replyTo?.preview(), forwardedFrom = null, isEdited = false,
            isDeletedForEveryone = false, reactionsJson = "{}", isPinned = false, isStarred = false, timestamp = now,
            editedAt = null, status = MessageStatus.SENT.name, readByJson = "[\"$myId\"]", uploadProgress = 100,
            latitude = null, longitude = null, contactName = name, contactPhone = phone, isDeletedForMe = false,
        )

        messageDao.upsert(localEntity)
        chatDao.updateLastMessage(
            chatId = chatId,
            messageId = localMsgId,
            preview = "Contact: $name",
            timestamp = now,
            senderId = myId,
            type = MessageType.CONTACT.name,
        )

        runCatching {
            val request = SendContactMessageRequest(
                chatId = chatId,
                name = name,
                phone = phone,
                replyToId = replyTo?.id,
            )
            val msg = api.sendContactMessage(request).toDomain()
            messageDao.upsert(msg.toEntity())
        }

        mockAutoResponder.triggerReplyIfNeeded(chatId, "Shared contact: $name", myId)

        localMsgId
    }

    override suspend fun editMessage(messageId: String, newText: String): Result<Unit> = runCatching {
        val updated = api.editMessage(messageId, EditMessageRequest(newText)).toDomain()
        messageDao.upsert(updated.toEntity())
    }

    override suspend fun deleteForMe(messageId: String): Result<Unit> = runCatching {
        api.deleteMessageForMe(messageId)
        messageDao.deleteForMe(messageId)
    }

    override suspend fun deleteForEveryone(messageId: String): Result<Unit> = runCatching {
        api.deleteMessageForEveryone(messageId)
        messageDao.deleteForEveryone(messageId)
    }

    override suspend fun toggleReaction(messageId: String, emoji: String): Result<Unit> = runCatching {
        val updated = api.toggleReaction(messageId, ToggleReactionRequest(emoji)).toDomain()
        messageDao.upsert(updated.toEntity())
    }

    override suspend fun togglePin(messageId: String): Result<Unit> = runCatching {
        val updated = api.togglePinMessage(messageId).toDomain()
        messageDao.upsert(updated.toEntity())
    }

    override suspend fun toggleStar(messageId: String): Result<Unit> = runCatching {
        val updated = api.toggleStarMessage(messageId).toDomain()
        messageDao.upsert(updated.toEntity())
    }

    override suspend fun forwardMessage(messageId: String, toChatId: String): Result<Unit> = runCatching {
        val forwarded = api.forwardMessage(messageId, ForwardMessageRequest(toChatId)).toDomain()
        messageDao.upsert(forwarded.toEntity())
        chatDao.updateLastMessage(
            chatId = toChatId,
            messageId = forwarded.id,
            preview = forwarded.preview(),
            timestamp = forwarded.timestamp,
            senderId = forwarded.senderId,
            type = forwarded.type.name,
        )
    }

    override suspend fun retry(messageId: String): Result<Unit> = runCatching {
        val msg = messageDao.get(messageId)?.toDomain() ?: error("Message not found")
        if (msg.type == MessageType.TEXT) {
            sendText(msg.chatId, msg.text, null)
        } else if (msg.localUri != null) {
            sendMedia(
                chatId = msg.chatId,
                localUri = msg.localUri,
                type = msg.type,
                caption = msg.text,
            )
        }
        Unit
    }

    override suspend fun markChatRead(chatId: String) {
        chatDao.clearUnread(chatId)
        messageDao.markAllAsReadInChat(chatId)
        runCatching { api.markChatRead(chatId) }
    }

    override suspend fun clearChatMessages(chatId: String) {
        messageDao.clearChat(chatId)
        runCatching { api.clearChat(chatId) }
    }

    override suspend fun syncPendingMessages() {
        runCatching {
            val pending = messageDao.getPendingAll().map { it.toDomain() }
            if (pending.isEmpty()) return
            val dts = pending.map { msg ->
                com.chatc.app.core.network.MessageDto(
                    id = msg.id,
                    chatId = msg.chatId,
                    senderId = msg.senderId,
                    type = msg.type.name,
                    text = msg.text,
                    mediaUrl = msg.mediaUrl,
                    localUri = msg.localUri,
                    fileName = msg.fileName,
                    fileSize = msg.fileSize,
                    durationMs = msg.durationMs,
                    mimeType = msg.mimeType,
                    replyToId = msg.replyToId,
                    timestamp = msg.timestamp,
                    status = MessageStatus.SENT.name,
                )
            }
            val synced = api.syncPendingMessages(SyncPendingMessagesRequest(dts)).map { it.toDomain() }
            messageDao.upsertAll(synced.map { it.toEntity() })
        }
    }

    override fun searchMessagesInChat(chatId: String, query: String): Flow<List<Message>> {
        val clean = query.trim()
        return messageDao.observe("").map {
            if (clean.isBlank()) emptyList()
            else {
                runCatching {
                    api.searchMessages(query = clean, chatId = chatId).map { it.toDomain() }
                }.getOrElse {
                    messageDao.searchInChat(chatId, clean).map { entity -> entity.toDomain() }
                }
            }
        }
    }

    override fun searchMessages(query: String): Flow<List<Message>> {
        val clean = query.trim()
        return messageDao.observe("").map {
            if (clean.isBlank()) emptyList()
            else {
                runCatching {
                    api.searchMessages(query = clean).map { it.toDomain() }
                }.getOrElse {
                    messageDao.searchAll(clean).map { entity -> entity.toDomain() }
                }
            }
        }
    }

    override suspend fun getMediaMessages(chatId: String): List<Message> {
        val local = messageDao.getMedia(chatId).map { it.toDomain() }
        return runCatching {
            val remote = api.getMediaMessages(chatId).map { it.toDomain() }
            messageDao.upsertAll(remote.map { it.toEntity() })
            remote
        }.getOrDefault(local)
    }
}
