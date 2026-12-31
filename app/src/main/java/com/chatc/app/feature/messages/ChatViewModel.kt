package com.chatc.app.feature.messages

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.chatc.app.core.common.ConnectivityMonitor
import com.chatc.app.domain.model.Chat
import com.chatc.app.domain.model.ChatType
import com.chatc.app.domain.model.Contact
import com.chatc.app.domain.model.Message
import com.chatc.app.domain.model.MessageType
import com.chatc.app.domain.model.User
import com.chatc.app.domain.repository.AuthRepository
import com.chatc.app.domain.repository.ChatRepository
import com.chatc.app.domain.repository.ContactRepository
import com.chatc.app.domain.repository.MessageRepository
import com.chatc.app.domain.repository.ModerationRepository
import com.chatc.app.domain.repository.SessionState
import com.chatc.app.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChatHeader(
    val chatId: String = "",
    val title: String = "",
    val photoUrl: String? = null,
    val isGroup: Boolean = false,
    val subtitle: String = "",
    val isOnline: Boolean = false,
    val isTyping: Boolean = false,
    val isMuted: Boolean = false,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val announcement: String? = null,
    val peerId: String? = null,
    val participantCount: Int = 0,
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class ChatViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val chatRepository: ChatRepository,
    private val messageRepository: MessageRepository,
    private val userRepository: UserRepository,
    private val contactRepository: ContactRepository,
    private val authRepository: AuthRepository,
    private val moderationRepository: ModerationRepository,
    connectivity: ConnectivityMonitor,
) : ViewModel() {

    val chatId: String = savedStateHandle.get<String>("chatId") ?: ""

    private val _events = Channel<String>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val isOnline: StateFlow<Boolean> = connectivity.isOnline

    private val chatFlow: Flow<Chat?> = chatRepository.observeChat(chatId)
    private val usersFlow: Flow<List<User>> = userRepository.observeAllUsers()
    private val meFlow: Flow<User?> = userRepository.observeCurrentUser()

    val header: StateFlow<ChatHeader> = combine(chatFlow, usersFlow, meFlow) { chat, users, me ->
        if (chat == null) return@combine ChatHeader(chatId = chatId)
        val usersById = users.associateBy { it.id }
        val isDirect = chat.type == ChatType.DIRECT
        val peer = if (isDirect) usersById[chat.peerId(me?.id ?: "")] else null
        val typing = chat.typingUserIds.isNotEmpty()
        val subtitle = when {
            typing && !isDirect -> chat.typingUserIds.mapNotNull { usersById[it]?.fullName ?: it }.joinToString(", ") + " typing…"
            typing -> "typing…"
            isDirect && peer?.isOnline == true -> "online"
            isDirect -> peer?.lastSeen?.let { com.chatc.app.core.common.DateTimeUtils.formatLastSeen(it) } ?: "offline"
            else -> chat.participantIds.size.toString() + " members"
        }
        ChatHeader(
            chatId = chat.id,
            title = if (isDirect) peer?.fullName ?: "CHATC user" else chat.title ?: "Group",
            photoUrl = if (isDirect) peer?.photoUrl else chat.photoUrl,
            isGroup = !isDirect,
            subtitle = subtitle,
            isOnline = isDirect && peer?.isOnline == true,
            isTyping = typing,
            isMuted = chat.isMuted,
            isPinned = chat.isPinned,
            isArchived = chat.isArchived,
            announcement = chat.announcement,
            peerId = if (isDirect) chat.peerId(me?.id ?: "") else null,
            participantCount = chat.participantIds.size,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ChatHeader(chatId = chatId))

    private val _chat = MutableStateFlow<Chat?>(null)
    val chat: StateFlow<Chat?> = _chat

    val messages: Flow<PagingData<Message>> =
        messageRepository.messagesPaged(chatId).cachedIn(viewModelScope)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    val searchResults: StateFlow<List<Message>> = _searchQuery
        .debounce(250)
        .flatMapLatest { q ->
            if (q.isBlank()) flowOf(emptyList()) else messageRepository.searchMessagesInChat(chatId, q)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val contacts: StateFlow<List<Contact>> = contactRepository.observeContacts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val users: StateFlow<List<User>> = userRepository.observeAllUsers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val currentUserId: StateFlow<String> = authRepository.sessionState
        .map { (it as? SessionState.Authenticated)?.userId ?: "" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")

    val forwardTargets: StateFlow<List<Chat>> = chatRepository.observeChats(false)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var searchJob: kotlinx.coroutines.Job? = null

    init {
        viewModelScope.launch {
            chatRepository.observeChat(chatId).collect { _chat.value = it }
        }
        markRead()
    }

    fun markRead() {
        viewModelScope.launch {
            runCatching { messageRepository.markChatRead(chatId) }
        }
    }

    fun refreshCurrentUser() {
        viewModelScope.launch {
            userRepository.observeCurrentUser().collect { }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun sendText(text: String, replyTo: Message?) {
        viewModelScope.launch {
            messageRepository.sendText(chatId, text, replyTo)
                .onFailure { _events.send(it.message ?: "Could not send message") }
                .onSuccess { markRead() }
        }
    }

    fun sendMedia(
        localUri: String,
        type: MessageType,
        caption: String = "",
        replyTo: Message? = null,
        fileName: String? = null,
        mimeType: String? = null,
        fileSize: Long? = null,
        durationMs: Long? = null,
    ) {
        viewModelScope.launch {
            val persisted = runCatching {
                chatRepository.getChat(chatId)
                localUri
            }.getOrDefault(localUri)
            messageRepository.sendMedia(
                chatId = chatId,
                localUri = persisted,
                type = type,
                caption = caption,
                replyTo = replyTo,
                fileName = fileName,
                mimeType = mimeType,
                fileSize = fileSize,
                durationMs = durationMs,
            ).onFailure { _events.send(it.message ?: "Could not send attachment") }
        }
    }

    fun sendLocation(latitude: Double, longitude: Double, replyTo: Message? = null) {
        viewModelScope.launch {
            messageRepository.sendLocation(chatId, latitude, longitude, replyTo)
                .onFailure { _events.send(it.message ?: "Could not send location") }
        }
    }

    fun sendContact(name: String, phone: String, replyTo: Message? = null) {
        viewModelScope.launch {
            messageRepository.sendContact(chatId, name, phone, replyTo)
                .onFailure { _events.send(it.message ?: "Could not send contact") }
        }
    }

    fun editMessage(messageId: String, newText: String) {
        viewModelScope.launch {
            messageRepository.editMessage(messageId, newText)
                .onFailure { _events.send(it.message ?: "Could not edit message") }
        }
    }

    fun deleteForMe(messageId: String) {
        viewModelScope.launch {
            messageRepository.deleteForMe(messageId)
                .onFailure { _events.send(it.message ?: "Could not delete message") }
        }
    }

    fun deleteForEveryone(messageId: String) {
        viewModelScope.launch {
            messageRepository.deleteForEveryone(messageId)
                .onFailure { _events.send(it.message ?: "Could not delete message") }
        }
    }

    fun toggleReaction(messageId: String, emoji: String) {
        viewModelScope.launch {
            messageRepository.toggleReaction(messageId, emoji)
                .onFailure { _events.send(it.message ?: "Could not react") }
        }
    }

    fun togglePin(messageId: String) {
        viewModelScope.launch {
            messageRepository.togglePin(messageId)
                .onFailure { _events.send(it.message ?: "Could not pin message") }
        }
    }

    fun toggleStar(messageId: String) {
        viewModelScope.launch {
            messageRepository.toggleStar(messageId)
                .onFailure { _events.send(it.message ?: "Could not star message") }
        }
    }

    fun forward(messageId: String, toChatId: String) {
        viewModelScope.launch {
            messageRepository.forwardMessage(messageId, toChatId)
                .onSuccess { _events.send("Message forwarded") }
                .onFailure { _events.send(it.message ?: "Could not forward message") }
        }
    }

    fun retry(messageId: String) {
        viewModelScope.launch {
            messageRepository.retry(messageId)
                .onFailure { _events.send(it.message ?: "Could not retry message") }
        }
    }

    fun setTyping(typing: Boolean) {
        viewModelScope.launch {
            runCatching { chatRepository.setTyping(chatId, typing) }
        }
    }

    fun togglePinned() {
        val chat = _chat.value ?: return
        viewModelScope.launch {
            runCatching { chatRepository.setPinned(chatId, !chat.isPinned) }
                .onFailure { _events.send(it.message ?: "Could not update chat") }
        }
    }

    fun toggleMuted() {
        val chat = _chat.value ?: return
        viewModelScope.launch {
            runCatching { chatRepository.setMuted(chatId, !chat.isMuted) }
                .onFailure { _events.send(it.message ?: "Could not update chat") }
        }
    }

    fun toggleArchived() {
        val chat = _chat.value ?: return
        viewModelScope.launch {
            runCatching { chatRepository.setArchived(chatId, !chat.isArchived) }
                .onSuccess { _events.send(if (chat.isArchived) "Chat unarchived" else "Chat archived") }
                .onFailure { _events.send(it.message ?: "Could not update chat") }
        }
    }

    fun clearChat() {
        viewModelScope.launch {
            runCatching { chatRepository.clearChat(chatId) }
                .onSuccess { _events.send("Chat cleared") }
                .onFailure { _events.send(it.message ?: "Could not clear chat") }
        }
    }

    fun deleteChat() {
        viewModelScope.launch {
            runCatching { chatRepository.deleteChat(chatId) }
                .onFailure { _events.send(it.message ?: "Could not delete chat") }
        }
    }

    fun reportMessage(messageId: String, reason: String) {
        viewModelScope.launch {
            moderationRepository.reportMessage(messageId, reason)
                .onSuccess { _events.send("Report sent. Thanks for helping keep CHATC safe.") }
                .onFailure { _events.send(it.message ?: "Could not send report") }
        }
    }
}
