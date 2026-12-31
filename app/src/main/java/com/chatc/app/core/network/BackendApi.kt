
package com.chatc.app.core.network

import javax.inject.Inject
import kotlin.collections.emptyMap
/**
 * Abstraction over the CHATC backend.
 */
interface BackendApi {

    suspend fun health(): Result<Boolean>

    suspend fun iceServers(): Result<List<IceServerDto>>

    suspend fun submitReport(
        request: ReportRequest
    ): Result<Unit>

    suspend fun registerDevice(
        fcmToken: String
    ): Result<Unit>
}

class RetrofitBackendApi @Inject constructor(
    private val api: ChatcApi
) : BackendApi {

    override suspend fun health(): Result<Boolean> =
        runCatching {
            api.health().success
        }

    override suspend fun iceServers(): Result<List<IceServerDto>> =
        runCatching {
            api.iceServers(emptyMap()).iceServers
        }

    override suspend fun submitReport(
        request: ReportRequest
    ): Result<Unit> =
        runCatching {
            api.submitReport(request)
            Unit
        }

    override suspend fun registerDevice(
        fcmToken: String
    ): Result<Unit> =
        runCatching {
            api.registerDevice(
                mapOf("token" to fcmToken)
            )
            Unit
        }
}
