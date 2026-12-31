package com.chatc.app.domain.repository

import com.chatc.app.domain.model.Chat
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    fun observeChats(archived: Boolean = false): Flow<List<Chat>>
    fun observeChat(chatId: String): Flow<Chat?>
    suspend fun getChat(chatId: String): Chat?

    suspend fun createOrGetDirectChat(otherUserId: String): Result<String>

    suspend fun createGroup(
        name: String,
        description: String,
        participantIds: List<String>,
        photoUri: String?,
    ): Result<String>

    suspend fun updateGroupInfo(chatId: String, name: String?, description: String?, photoUri: String?): Result<Unit>
    suspend fun updateAnnouncement(chatId: String, text: String): Result<Unit>
    suspend fun addParticipants(chatId: String, userIds: List<String>): Result<Unit>
    suspend fun removeParticipant(chatId: String, userId: String): Result<Unit>
    suspend fun setAdmin(chatId: String, userId: String, isAdmin: Boolean): Result<Unit>
    suspend fun leaveGroup(chatId: String): Result<Unit>
    suspend fun deleteGroup(chatId: String): Result<Unit>

    suspend fun setPinned(chatId: String, pinned: Boolean)
    suspend fun setArchived(chatId: String, archived: Boolean)
    suspend fun setMuted(chatId: String, muted: Boolean)
    suspend fun clearChat(chatId: String)
    suspend fun deleteChat(chatId: String)
    suspend fun markRead(chatId: String)
    suspend fun setTyping(chatId: String, isTyping: Boolean)

    suspend fun createInviteCode(chatId: String): Result<String>
    suspend fun joinByInviteCode(code: String): Result<String>
}
