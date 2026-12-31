package com.chatc.app.feature.calls

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.chatc.app.core.common.DateTimeUtils
import com.chatc.app.core.designsystem.components.ChatcAvatar
import com.chatc.app.core.designsystem.components.ChatcOutlinedButton
import com.chatc.app.core.designsystem.components.ChatcPrimaryButton
import com.chatc.app.domain.model.CallDirection
import com.chatc.app.domain.model.CallLog
import com.chatc.app.domain.model.CallSession
import com.chatc.app.domain.model.CallStatus
import com.chatc.app.domain.model.CallType
import com.chatc.app.domain.model.User
import com.chatc.app.domain.repository.AuthRepository
import com.chatc.app.domain.repository.CallRepository
import com.chatc.app.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class CallUiState(
    val loading: Boolean = true,
    val supportsCalls: Boolean = false,
    val peer: User? = null,
    val type: CallType = CallType.AUDIO,
    val callId: String? = null,
    val incoming: Boolean = false,
    val status: CallStatus? = null,
    val error: String? = null,
    val ended: Boolean = false,
    val elapsedSeconds: Long = 0L,
    val micMuted: Boolean = false,
    val speakerOn: Boolean = false,
    val cameraOn: Boolean = true,
)

@HiltViewModel
class CallViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val callRepository: CallRepository,
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    val peerId: String = savedStateHandle.get<String>("peerId") ?: ""
    private val videoArg: Boolean = when (val raw: Any? = savedStateHandle.get<Any>("video")) {
        is Boolean -> raw
        is String -> raw.equals("true", ignoreCase = true)
        else -> false
    }
    private val initialCallId: String = savedStateHandle.get<String>("callId").orEmpty()
    private val incomingArg: Boolean = when (val raw: Any? = savedStateHandle.get<Any>("incoming")) {
        is Boolean -> raw
        is String -> raw.equals("true", ignoreCase = true)
        else -> false
    }
    private val requestedType: CallType = if (videoArg) CallType.VIDEO else CallType.AUDIO

    private val _state = MutableStateFlow(CallUiState(loading = true, supportsCalls = callRepository.supportsCalls))
    val state: StateFlow<CallUiState> = _state.asStateFlow()

    private var observeJob: Job? = null
    private var timerJob: Job? = null
    private var savedLog = false

    init {
        viewModelScope.launch {
            val peer = runCatching { userRepository.getUser(peerId) }.getOrNull()
            _state.value = _state.value.copy(peer = peer)
        }
        if (!callRepository.supportsCalls) {
            _state.value = _state.value.copy(
                loading = false,
                supportsCalls = false,
                type = requestedType,
                incoming = incomingArg,
                callId = initialCallId.ifBlank { null },
            )
        } else if (incomingArg && initialCallId.isNotBlank()) {
            _state.value = _state.value.copy(loading = false, incoming = true, callId = initialCallId)
            observeSession(initialCallId)
            // Mark missed if it never gets answered within 45 seconds
            viewModelScope.launch {
                delay(45_000)
                if (_state.value.status == CallStatus.RINGING) {
                    runCatching { callRepository.markMissed(initialCallId) }
                    _state.value = _state.value.copy(ended = true)
                }
            }
        } else {
            viewModelScope.launch {
                callRepository.createCall(peerId, requestedType)
                    .onSuccess { session ->
                        _state.value = _state.value.copy(
                            loading = false,
                            supportsCalls = true,
                            callId = session.id,
                            type = session.type,
                            status = session.status,
                        )
                        observeSession(session.id)
                    }
                    .onFailure { error ->
                        _state.value = _state.value.copy(
                            loading = false,
                            supportsCalls = true,
                            error = error.message ?: "Could not start call",
                        )
                    }
            }
        }
    }

    private fun observeSession(callId: String) {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            callRepository.observeCall(callId).collect { session ->
                if (session == null) return@collect
                val prev = _state.value.status
                _state.value = _state.value.copy(
                    status = session.status,
                    type = session.type,
                    incoming = if (session.calleeId == authRepository.currentUserId()) true else _state.value.incoming,
                )
                if (session.status == CallStatus.ACCEPTED && prev != CallStatus.ACCEPTED) {
                    startTimer()
                }
                if (session.status == CallStatus.ENDED || session.status == CallStatus.DECLINED || session.status == CallStatus.MISSED) {
                    timerJob?.cancel()
                    _state.value = _state.value.copy(ended = true)
                    saveLogIfNeeded(session)
                }
            }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        val start = System.currentTimeMillis()
        timerJob = viewModelScope.launch {
            while (true) {
                _state.value = _state.value.copy(elapsedSeconds = (System.currentTimeMillis() - start) / 1000)
                delay(1000)
            }
        }
    }

    private fun saveLogIfNeeded(session: CallSession) {
        if (savedLog) return
        savedLog = true
        val myId = authRepository.currentUserId() ?: return
        val isCaller = session.callerId == myId
        val otherId = if (isCaller) session.calleeId else session.callerId
        val peer = _state.value.peer
        val direction = when {
            session.status == CallStatus.MISSED -> CallDirection.MISSED
            session.status == CallStatus.DECLINED && !isCaller -> CallDirection.INCOMING
            session.status == CallStatus.DECLINED && isCaller -> CallDirection.OUTGOING
            isCaller -> CallDirection.OUTGOING
            else -> CallDirection.INCOMING
        }
        viewModelScope.launch {
            runCatching {
                callRepository.saveCallLog(
                    CallLog(
                        id = "call_" + UUID.randomUUID().toString().take(10),
                        peerId = otherId,
                        peerName = peer?.fullName ?: "CHATC user",
                        peerPhoto = peer?.photoUrl,
                        type = session.type,
                        direction = direction,
                        timestamp = session.createdAt.takeIf { it > 0 } ?: System.currentTimeMillis(),
                        durationSec = _state.value.elapsedSeconds,
                    ),
                )
            }
        }
    }

    fun accept() {
        val id = _state.value.callId ?: return
        viewModelScope.launch {
            runCatching { callRepository.acceptCall(id) }
                .onFailure { _state.value = _state.value.copy(error = it.message ?: "Could not accept call") }
        }
    }

    fun decline() {
        val id = _state.value.callId ?: return
        viewModelScope.launch {
            runCatching { callRepository.declineCall(id) }
            _state.value = _state.value.copy(ended = true)
        }
    }

    fun end() {
        val id = _state.value.callId ?: return
        viewModelScope.launch {
            runCatching { callRepository.endCall(id) }
            timerJob?.cancel()
            _state.value = _state.value.copy(ended = true)
        }
    }

    fun toggleMute() {
        _state.value = _state.value.copy(micMuted = !_state.value.micMuted)
    }

    fun toggleSpeaker() {
        _state.value = _state.value.copy(speakerOn = !_state.value.speakerOn)
    }

    fun toggleCamera() {
        _state.value = _state.value.copy(cameraOn = !_state.value.cameraOn)
    }
}

@Composable
fun CallScreen(
    onBack: () -> Unit,
    viewModel: CallViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF141B33), Color(0xFF0B1020)),
                ),
            ),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().systemBarsPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(24.dp))
            if (!state.supportsCalls && !state.loading) {
                Spacer(Modifier.weight(0.4f))
                ChatcAvatar(
                    name = state.peer?.fullName ?: "CHATC user",
                    photoUrl = state.peer?.photoUrl,
                    size = 104.dp,
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    text = state.peer?.fullName ?: "Call",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color(0xFFF8FAFC),
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "Calling needs the backend server",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFFBBF24),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Real audio and video calls require connecting the backend API for signaling. No call was placed.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFB6C2DA),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.weight(0.6f))
                ChatcPrimaryButton(
                    text = "Go back",
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(16.dp))
                return@Column
            }

            ChatcAvatar(
                name = state.peer?.fullName ?: "CHATC user",
                photoUrl = state.peer?.photoUrl,
                size = 110.dp,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = state.peer?.fullName ?: "CHATC user",
                style = MaterialTheme.typography.headlineSmall,
                color = Color(0xFFF8FAFC),
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (state.type == CallType.VIDEO) "CHATC video call" else "CHATC audio call",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF94A3B8),
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = when {
                    state.error != null -> state.error!!
                    state.loading -> "Starting…"
                    state.ended -> "Call ended"
                    state.status == CallStatus.ACCEPTED ->
                        "Connected · ${DateTimeUtils.formatDuration(state.elapsedSeconds)}"
                    state.status == CallStatus.RINGING && state.incoming -> "Incoming call"
                    state.status == CallStatus.RINGING -> "Ringing…"
                    state.status == CallStatus.DECLINED -> "Call declined"
                    state.status == CallStatus.MISSED -> "Missed call"
                    else -> "Connecting…"
                },
                style = MaterialTheme.typography.titleMedium,
                color = if (state.status == CallStatus.ACCEPTED) Color(0xFF34D399) else Color(0xFFF8FAFC),
                textAlign = TextAlign.Center,
            )

            if (state.status == CallStatus.ACCEPTED) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Call signaling is connected through the backend API. Audio/video media (WebRTC) is not bundled yet in this build.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFFBBF24),
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(Modifier.weight(1f))

            if (state.status == CallStatus.RINGING && state.incoming && !state.ended) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    CallControlCircle(
                        icon = Icons.Filled.CallEnd,
                        label = "Decline",
                        background = Color(0xFFEF4444),
                        onClick = viewModel::decline,
                    )
                    CallControlCircle(
                        icon = Icons.Filled.Call,
                        label = "Accept",
                        background = Color(0xFF22C55E),
                        onClick = viewModel::accept,
                    )
                }
            } else if (state.status == CallStatus.RINGING || state.status == CallStatus.ACCEPTED) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    CallControlCircle(
                        icon = if (state.micMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                        label = if (state.micMuted) "Unmute" else "Mute",
                        background = if (state.micMuted) Color(0xFF475569) else Color(0xFF1E293B),
                        onClick = viewModel::toggleMute,
                    )
                    if (state.type == CallType.VIDEO) {
                        CallControlCircle(
                            icon = if (state.cameraOn) Icons.Filled.Videocam else Icons.Filled.VideocamOff,
                            label = if (state.cameraOn) "Camera off" else "Camera on",
                            background = if (state.cameraOn) Color(0xFF1E293B) else Color(0xFF475569),
                            onClick = viewModel::toggleCamera,
                        )
                    }
                    CallControlCircle(
                        icon = Icons.Filled.VolumeUp,
                        label = if (state.speakerOn) "Speaker on" else "Speaker",
                        background = if (state.speakerOn) Color(0xFF5145D9) else Color(0xFF1E293B),
                        onClick = viewModel::toggleSpeaker,
                    )
                }
                Spacer(Modifier.height(22.dp))
                CallControlCircle(
                    icon = Icons.Filled.CallEnd,
                    label = "End call",
                    background = Color(0xFFEF4444),
                    onClick = viewModel::end,
                )
            } else {
                ChatcOutlinedButton(
                    text = "Close",
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun CallControlCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    background: Color,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(background)
                .clickableNoRipple(onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFFCBD5E1))
    }
}

@Composable
private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier =
    this.clickable(onClick = onClick)
