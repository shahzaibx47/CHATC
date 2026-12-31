package com.chatc.app.domain.repository

import com.chatc.app.domain.model.CallLog
import com.chatc.app.domain.model.CallSession
import com.chatc.app.domain.model.CallSignal
import com.chatc.app.domain.model.CallType
import kotlinx.coroutines.flow.Flow

interface CallRepository {
    fun observeCallLogs(): Flow<List<CallLog>>
    suspend fun saveCallLog(log: CallLog)

    /** True when a real signaling backend is available. */
    val supportsCalls: Boolean

    suspend fun createCall(peerId: String, type: CallType): Result<CallSession>
    fun observeIncomingCall(): Flow<CallSession?>
    fun observeCall(callId: String): Flow<CallSession?>
    suspend fun acceptCall(callId: String)
    suspend fun declineCall(callId: String)
    suspend fun endCall(callId: String)
    suspend fun markMissed(callId: String)
    suspend fun setOffer(callId: String, sdp: String)
    suspend fun setAnswer(callId: String, sdp: String)
    suspend fun sendIceCandidate(callId: String, from: String, candidateJson: String)
    fun observeIceCandidates(callId: String): Flow<List<CallSignal>>
}
