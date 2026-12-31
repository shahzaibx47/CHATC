package com.chatc.app.feature.calls

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallMade
import androidx.compose.material.icons.filled.CallMissed
import androidx.compose.material.icons.filled.CallReceived
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.chatc.app.core.common.DateTimeUtils
import com.chatc.app.core.designsystem.components.ChatcAvatar
import com.chatc.app.core.designsystem.components.ChatcFab
import com.chatc.app.core.designsystem.components.ChatcTopBar
import com.chatc.app.core.designsystem.components.EmptyState
import com.chatc.app.core.designsystem.components.OptionSheet
import com.chatc.app.core.designsystem.components.SheetOption
import com.chatc.app.core.designsystem.theme.ChatcTheme
import com.chatc.app.domain.model.CallDirection
import com.chatc.app.domain.model.CallLog
import com.chatc.app.domain.model.CallType
import com.chatc.app.domain.model.User
import com.chatc.app.domain.repository.CallRepository
import com.chatc.app.domain.repository.ContactRepository
import com.chatc.app.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class CallsUiState(
    val loading: Boolean = true,
    val logs: List<CallLog> = emptyList(),
    val people: List<User> = emptyList(),
)

@HiltViewModel
class CallsViewModel @Inject constructor(
    callRepository: CallRepository,
    userRepository: UserRepository,
    contactRepository: ContactRepository,
) : ViewModel() {

    val uiState: StateFlow<CallsUiState> = combine(
        callRepository.observeCallLogs(),
        userRepository.observeAllUsers(),
        contactRepository.observeContacts(),
    ) { logs, users, contacts ->
        val usersById = users.associateBy { it.id }
        val contactIds = contacts.map { it.userId }.toSet()
        val ordered = users.filter { it.id in contactIds } + users.filter { it.id !in contactIds }
        CallsUiState(
            loading = false,
            logs = logs,
            people = ordered,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CallsUiState())
}

@Composable
fun CallsScreen(
    onCall: (peerId: String, video: Boolean) -> Unit,
    viewModel: CallsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = ChatcTheme.colors
    var pickTarget by remember { mutableStateOf<User?>(null) }
    var showPicker by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { ChatcTopBar(title = "Calls", subtitle = "Recent audio & video calls") },
        floatingActionButton = {
            ChatcFab(
                icon = Icons.Filled.Add,
                contentDescription = "New call",
                onClick = { showPicker = true },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                state.loading -> com.chatc.app.core.designsystem.components.LoadingState()
                state.logs.isEmpty() -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState(
                        icon = Icons.Outlined.Call,
                        title = "No calls yet",
                        message = "Your audio and video call history will appear here. Tap the button below to call someone.",
                    )
                }
                else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(state.logs, key = { it.id }) { log ->
                        CallLogRow(
                            log = log,
                            onClick = { },
                            onCallBack = { onCall(log.peerId, log.type == CallType.VIDEO) },
                        )
                    }
                    item { Spacer(Modifier.height(88.dp)) }
                }
            }
        }
    }

    if (showPicker) {
        val options = state.people.map { SheetOption(label = it.fullName, icon = Icons.Outlined.Person) }
        if (options.isEmpty()) {
            OptionSheet(
                title = "No one to call yet",
                options = listOf(SheetOption(label = "Invite friends first — open Chats → New chat", enabled = false)),
                onDismiss = { showPicker = false },
                onSelect = { showPicker = false },
            )
        } else {
            OptionSheet(
                title = "Call someone",
                options = options,
                onDismiss = { showPicker = false },
                onSelect = { index ->
                    showPicker = false
                    pickTarget = state.people.getOrNull(index)
                },
            )
        }
    }

    pickTarget?.let { target ->
        OptionSheet(
            title = "Call ${target.fullName}",
            options = listOf(
                SheetOption(label = "Audio call", icon = Icons.Outlined.Call),
                SheetOption(label = "Video call", icon = Icons.Outlined.Videocam),
            ),
            onDismiss = { pickTarget = null },
            onSelect = { index ->
                pickTarget = null
                onCall(target.id, index == 1)
            },
        )
    }
}

@Composable
private fun CallLogRow(
    log: CallLog,
    onClick: () -> Unit,
    onCallBack: () -> Unit,
) {
    val colors = ChatcTheme.colors
    val directionIcon = when (log.direction) {
        CallDirection.INCOMING -> Icons.Filled.CallReceived
        CallDirection.OUTGOING -> Icons.Filled.CallMade
        CallDirection.MISSED -> Icons.Filled.CallMissed
    }
    val directionTint = when (log.direction) {
        CallDirection.MISSED -> colors.danger
        else -> colors.success
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ChatcAvatar(name = log.peerName, photoUrl = log.peerPhoto, size = 48.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = log.peerName,
                style = MaterialTheme.typography.bodyLarge,
                color = if (log.direction == CallDirection.MISSED) colors.danger else colors.textPrimary,
                fontWeight = FontWeight.SemiBold,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(directionIcon, contentDescription = null, tint = directionTint, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = buildString {
                        append(DateTimeUtils.formatChatTime(log.timestamp))
                        if (log.durationSec > 0) append(" · ${DateTimeUtils.formatDuration(log.durationSec)}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(colors.brandPrimary.copy(alpha = 0.12f))
                .clickable(onClick = onCallBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (log.type == CallType.VIDEO) Icons.Filled.Videocam else Icons.Filled.Call,
                contentDescription = if (log.type == CallType.VIDEO) "Video call back" else "Audio call back",
                tint = colors.brandPrimary,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}
