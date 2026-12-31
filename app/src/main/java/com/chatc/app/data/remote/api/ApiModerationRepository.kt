package com.chatc.app.data.remote.api

import com.chatc.app.core.network.ChatcApi
import com.chatc.app.core.network.ReportGroupRequest
import com.chatc.app.core.network.ReportMessageRequest
import com.chatc.app.core.network.ReportUserRequest
import com.chatc.app.domain.repository.ModerationRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ApiModerationRepository @Inject constructor(
    private val api: ChatcApi,
) : ModerationRepository {

    override suspend fun reportUser(userId: String, reason: String): Result<Unit> = runCatching {
        api.reportUser(ReportUserRequest(userId = userId, reason = reason))
        Unit
    }

    override suspend fun reportGroup(chatId: String, reason: String): Result<Unit> = runCatching {
        api.reportGroup(ReportGroupRequest(chatId = chatId, reason = reason))
        Unit
    }

    override suspend fun reportMessage(messageId: String, reason: String): Result<Unit> = runCatching {
        api.reportMessage(ReportMessageRequest(messageId = messageId, reason = reason))
        Unit
    }
}
