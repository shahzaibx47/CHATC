package com.chatc.app.domain.repository

import androidx.paging.PagingData
import com.chatc.app.domain.model.Message
import com.chatc.app.domain.model.MessageType
import kotlinx.coroutines.flow.Flow

interface MessageRepository {
    fun messagesPaged(chatId: String): Flow<PagingData<Message>>
    fun observeMessage(messageId: String): Flow<Message?>
    suspend fun getMessage(messageId: String): Message?

    suspend fun sendText(chatId: String, text: String, replyTo: Message? = null): Result<String>

    suspend fun sendMedia(
        chatId: String,
        localUri: String,
        type: MessageType,
        caption: String = "",
        replyTo: Message? = null,
        fileName: String? = null,
        mimeType: String? = null,
        fileSize: Long? = null,
        durationMs: Long? = null,
    ): Result<String>

    suspend fun sendLocation(
        chatId: String,
        latitude: Double,
        longitude: Double,
        replyTo: Message? = null,
    ): Result<String>

    suspend fun sendContact(
        chatId: String,
        name: String,
        phone: String,
        replyTo: Message? = null,
    ): Result<String>

    suspend fun editMessage(messageId: String, newText: String): Result<Unit>
    suspend fun deleteForMe(messageId: String): Result<Unit>
    suspend fun deleteForEveryone(messageId: String): Result<Unit>
    suspend fun toggleReaction(messageId: String, emoji: String): Result<Unit>
    suspend fun togglePin(messageId: String): Result<Unit>
    suspend fun toggleStar(messageId: String): Result<Unit>
    suspend fun forwardMessage(messageId: String, toChatId: String): Result<Unit>
    suspend fun retry(messageId: String): Result<Unit>
    suspend fun markChatRead(chatId: String)
    suspend fun clearChatMessages(chatId: String)

    /** Pushes locally queued messages (PENDING / UPLOADING) to the backend. Called by WorkManager and on app start. */
    suspend fun syncPendingMessages()

    fun searchMessagesInChat(chatId: String, query: String): Flow<List<Message>>
    fun searchMessages(query: String): Flow<List<Message>>
    suspend fun getMediaMessages(chatId: String): List<Message>
}
