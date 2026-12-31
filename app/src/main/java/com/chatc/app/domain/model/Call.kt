package com.chatc.app.domain.model

enum class CallType { AUDIO, VIDEO }

enum class CallDirection { INCOMING, OUTGOING, MISSED }

data class CallLog(
    val id: String,
    val peerId: String,
    val peerName: String,
    val peerPhoto: String? = null,
    val type: CallType = CallType.AUDIO,
    val direction: CallDirection = CallDirection.OUTGOING,
    val timestamp: Long = 0L,
    val durationSec: Long = 0L,
)

enum class CallStatus { RINGING, ACCEPTED, DECLINED, ENDED, MISSED }

enum class CallSignalType { OFFER, ANSWER, ICE_CANDIDATE, HANGUP }

data class CallSignal(
    val id: String,
    val from: String,
    val type: CallSignalType,
    val payload: String,
)

/** A call signaling session. Media is negotiated peer-to-peer over WebRTC using these signals. */
data class CallSession(
    val id: String,
    val callerId: String,
    val calleeId: String,
    val type: CallType,
    val status: CallStatus = CallStatus.RINGING,
    val offer: String? = null,
    val answer: String? = null,
    val createdAt: Long = 0L,
)
