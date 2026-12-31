package com.chatc.app.data.remote.api

import com.chatc.app.core.database.CallDao
import com.chatc.app.core.network.CallLogDto
import com.chatc.app.core.network.ChatcApi
import com.chatc.app.core.network.CreateCallRequest
import com.chatc.app.core.network.IceCandidateRequest
import com.chatc.app.core.network.SdpRequest
import com.chatc.app.data.mapper.toDomain
import com.chatc.app.data.mapper.toEntity
import com.chatc.app.domain.model.CallLog
import com.chatc.app.domain.model.CallSession
import com.chatc.app.domain.model.CallSignal
import com.chatc.app.domain.model.CallType
import com.chatc.app.domain.repository.CallRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ApiCallRepository @Inject constructor(
    private val api: ChatcApi,
    private val callDao: CallDao,
) : CallRepository {

    override val supportsCalls: Boolean = true

    override fun observeCallLogs(): Flow<List<CallLog>> =
        callDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun saveCallLog(log: CallLog) {
        callDao.upsert(log.toEntity())
        runCatching {
            val dto = CallLogDto(
                id = log.id,
                peerId = log.peerId,
                peerName = log.peerName,
                peerPhoto = log.peerPhoto,
                type = log.type.name,
                direction = log.direction.name,
                timestamp = log.timestamp,
                durationSec = log.durationSec,
            )
            api.saveCallLog(dto)
        }
    }

    override suspend fun createCall(peerId: String, type: CallType): Result<CallSession> = runCatching {
        api.createCall(CreateCallRequest(peerId = peerId, type = type.name)).toDomain()
    }

    override fun observeIncomingCall(): Flow<CallSession?> = flow {
        while (true) {
            val incoming = runCatching { api.getIncomingCall()?.toDomain() }.getOrNull()
            emit(incoming)
            delay(3000)
        }
    }

    override fun observeCall(callId: String): Flow<CallSession?> = flow {
        while (true) {
            val session = runCatching { api.getCall(callId).toDomain() }.getOrNull()
            emit(session)
            delay(2000)
        }
    }

    override suspend fun acceptCall(callId: String) {
        runCatching { api.acceptCall(callId) }
    }

    override suspend fun declineCall(callId: String) {
        runCatching { api.declineCall(callId) }
    }

    override suspend fun endCall(callId: String) {
        runCatching { api.endCall(callId) }
    }

    override suspend fun markMissed(callId: String) {
        runCatching { api.markCallMissed(callId) }
    }

    override suspend fun setOffer(callId: String, sdp: String) {
        runCatching { api.setCallOffer(callId, SdpRequest(sdp)) }
    }

    override suspend fun setAnswer(callId: String, sdp: String) {
        runCatching { api.setCallAnswer(callId, SdpRequest(sdp)) }
    }

    override suspend fun sendIceCandidate(callId: String, from: String, candidateJson: String) {
        runCatching { api.sendIceCandidate(callId, IceCandidateRequest(from = from, candidateJson = candidateJson)) }
    }

    override fun observeIceCandidates(callId: String): Flow<List<CallSignal>> = flow {
        while (true) {
            val candidates = runCatching { api.getIceCandidates(callId).map { it.toDomain() } }.getOrDefault(emptyList())
            emit(candidates)
            delay(1500)
        }
    }
}
