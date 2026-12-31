package com.chatc.app.domain.repository

interface ModerationRepository {
    suspend fun reportUser(userId: String, reason: String): Result<Unit>
    suspend fun reportGroup(chatId: String, reason: String): Result<Unit>
    suspend fun reportMessage(messageId: String, reason: String): Result<Unit>
}
