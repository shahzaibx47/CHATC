package com.chatc.app.feature.chats

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.chatc.app.core.common.DateTimeUtils
import com.chatc.app.core.designsystem.components.ChatcAvatar
import com.chatc.app.core.designsystem.components.ChatcTopBar
import com.chatc.app.core.designsystem.components.ConfirmDialog
import com.chatc.app.core.designsystem.components.EmptyState
import com.chatc.app.core.designsystem.components.ListSkeleton
import com.chatc.app.core.designsystem.components.OptionSheet
import com.chatc.app.core.designsystem.components.SheetOption
import com.chatc.app.core.designsystem.theme.ChatcTheme
import com.chatc.app.domain.model.Chat
import com.chatc.app.domain.model.User
import com.chatc.app.domain.repository.AuthRepository
import com.chatc.app.domain.repository.ChatRepository
import com.chatc.app.domain.repository.SessionState
import com.chatc.app.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ArchivedChatsUiState(
    val loading: Boolean = true,
    val chats: List<ChatItem> = emptyList(),
)

@HiltViewModel
class ArchivedChatsViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    userRepository: UserRepository,
    authRepository: AuthRepository,
) : ViewModel() {

    private val _events = Channel<String>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val myId = authRepository.sessionState.map { (it as? SessionState.Authenticated)?.userId ?: "" }

    val uiState: StateFlow<ArchivedChatsUiState> = combine(
        chatRepository.observeChats(archived = true),
        userRepository.observeAllUsers(),
        myId,
    ) { chats, users, me ->
        val usersById = users.associateBy { it.id }
        ArchivedChatsUiState(
            loading = false,
            chats = chats.map { it.toChatItem(usersById, me) },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ArchivedChatsUiState())

    fun unarchive(chatId: String) {
        viewModelScope.launch {
            runCatching { chatRepository.setArchived(chatId, false) }
                .onSuccess { _events.send("Chat restored to inbox") }
                .onFailure { _events.send(it.message ?: "Could not unarchive chat") }
        }
    }

    fun deleteChat(chatId: String) {
        viewModelScope.launch {
            runCatching { chatRepository.deleteChat(chatId) }
                .onFailure { _events.send(it.message ?: "Could not delete chat") }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ArchivedChatsScreen(
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit,
    viewModel: ArchivedChatsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = ChatcTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }
    var actionChat by remember { mutableStateOf<ChatItem?>(null) }
    var deleteTarget by remember { mutableStateOf<ChatItem?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { ChatcTopBar(title = "Archived chats", onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                state.loading -> ListSkeleton(rows = 6)
                state.chats.isEmpty() -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState(
                        icon = Icons.Outlined.Archive,
                        title = "No archived chats",
                        message = "Chats you archive will appear here. Tap and hold a chat to archive or pin it.",
                    )
                }
                else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(state.chats, key = { it.chat.id }) { item ->
                        ArchivedChatRow(
                            item = item,
                            onClick = { onOpenChat(item.chat.id) },
                            onLongClick = { actionChat = item },
                        )
                    }
                }
            }
        }
    }

    actionChat?.let { item ->
        OptionSheet(
            title = item.title,
            options = listOf(
                SheetOption(label = "Unarchive", icon = Icons.Outlined.Unarchive),
                SheetOption(label = "Delete chat", icon = Icons.Outlined.DeleteOutline, destructive = true),
            ),
            onDismiss = { actionChat = null },
            onSelect = { index ->
                actionChat = null
                when (index) {
                    0 -> viewModel.unarchive(item.chat.id)
                    1 -> deleteTarget = item
                }
            },
        )
    }

    deleteTarget?.let { target ->
        ConfirmDialog(
            title = "Delete chat?",
            message = "This will remove \"${target.title}\" and its messages from this device.",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                viewModel.deleteChat(target.chat.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ArchivedChatRow(
    item: ChatItem,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val colors = ChatcTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ChatcAvatar(name = item.title, photoUrl = item.photoUrl, size = 50.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontStyle = if (item.isTyping) FontStyle.Italic else FontStyle.Normal,
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = DateTimeUtils.formatChatTime(item.chat.lastMessageAt),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
            )
            Spacer(Modifier.height(4.dp))
            Icon(Icons.Outlined.Archive, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
        }
    }
}
