package com.chatc.app.feature.chats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chatc.app.core.common.ConnectivityMonitor
import com.chatc.app.domain.model.Chat
import com.chatc.app.domain.model.ChatType
import com.chatc.app.domain.model.User
import com.chatc.app.domain.repository.AuthRepository
import com.chatc.app.domain.repository.ChatRepository
import com.chatc.app.domain.repository.MessageRepository
import com.chatc.app.domain.repository.SessionState
import com.chatc.app.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChatItem(
    val chat: Chat,
    val title: String,
    val photoUrl: String?,
    val subtitle: String,
    val isOwnLast: Boolean,
    val isTyping: Boolean,
    val isOnline: Boolean,
    val peerId: String?,
)

data class ChatsUiState(
    val loading: Boolean = true,
    val chats: List<ChatItem> = emptyList(),
    val archivedCount: Int = 0,
    val isOnline: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ChatsViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val messageRepository: MessageRepository,
    userRepository: UserRepository,
    authRepository: AuthRepository,
    connectivity: ConnectivityMonitor,
) : ViewModel() {

    private val _events = Channel<String>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private val activeChats: Flow<List<Chat>> = chatRepository.observeChats(archived = false)
    private val archivedCount: Flow<Int> = chatRepository.observeChats(archived = true).map { it.size }
    private val currentUserId: Flow<String?> = authRepository.sessionState.map { (it as? SessionState.Authenticated)?.userId }

    val uiState: StateFlow<ChatsUiState> = combine(
        activeChats,
        userRepository.observeAllUsers(),
        userRepository.observeCurrentUser(),
        connectivity.isOnline,
        archivedCount,
    ) { chats, users, me, online, archived ->
        val usersById = users.associateBy { it.id }
        val myId = me?.id ?: ""
        ChatsUiState(
            loading = false,
            chats = chats.map { chat -> chat.toChatItem(usersById, myId) },
            archivedCount = archived,
            isOnline = online,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ChatsUiState(loading = true))

    fun setPinned(chatId: String, pinned: Boolean) = launchAction { chatRepository.setPinned(chatId, pinned) }
    fun setMuted(chatId: String, muted: Boolean) = launchAction { chatRepository.setMuted(chatId, muted) }
    fun setArchived(chatId: String, archived: Boolean) = launchAction { chatRepository.setArchived(chatId, archived) }
    fun markRead(chatId: String) = launchAction { messageRepository.markChatRead(chatId) }

    fun deleteChat(chatId: String) {
        viewModelScope.launch {
            runCatching { chatRepository.deleteChat(chatId) }
                .onFailure { _events.send(it.message ?: "Could not delete chat") }
        }
    }

    private fun launchAction(block: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { block() }.onFailure { _events.send(it.message ?: "Action failed") }
        }
    }
}

/** Maps a domain Chat to a UI row using the known users map and the current user id. */
internal fun Chat.toChatItem(usersById: Map<String, User>, myId: String): ChatItem {
    val isDirect = type == ChatType.DIRECT
    val peer = if (isDirect) usersById[peerId(myId)] else null
    val displayTitle = when {
        isDirect -> peer?.fullName ?: "CHATC user"
        else -> title ?: "Group"
    }
    val preview = lastMessagePreview
    val subtitle = when {
        typingUserIds.isNotEmpty() -> "typing…"
        !preview.isNullOrBlank() -> if (lastMessageSenderId == myId) "You: $preview" else preview
        else -> "Tap to start chatting"
    }
    return ChatItem(
        chat = this,
        title = displayTitle,
        photoUrl = if (isDirect) peer?.photoUrl else photoUrl,
        subtitle = subtitle,
        isOwnLast = lastMessageSenderId == myId && !preview.isNullOrBlank(),
        isTyping = typingUserIds.isNotEmpty(),
        isOnline = isDirect && peer?.isOnline == true,
        peerId = if (isDirect) peerId(myId) else null,
    )
}
