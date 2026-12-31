package com.chatc.app.feature.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.chatc.app.core.designsystem.components.ChatcAvatar
import com.chatc.app.core.designsystem.components.ChatcIconButton
import com.chatc.app.core.designsystem.components.ChatcSearchField
import com.chatc.app.core.designsystem.components.EmptyState
import com.chatc.app.core.designsystem.components.SectionHeader
import com.chatc.app.core.designsystem.theme.ChatcTheme
import com.chatc.app.domain.model.Chat
import com.chatc.app.domain.model.ChatType
import com.chatc.app.domain.model.Message
import com.chatc.app.domain.model.User
import com.chatc.app.domain.repository.SearchRepository
import com.chatc.app.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

enum class SearchFilter(val label: String) {
    ALL("All"),
    CHATS("Chats"),
    MESSAGES("Messages"),
    CONTACTS("Contacts"),
    GROUPS("Groups"),
    COMMUNITIES("Communities"),
}

data class ChatHit(val chatId: String, val title: String, val preview: String, val photoUrl: String?)
data class MessageHit(val messageId: String, val chatId: String, val title: String, val preview: String)
data class ContactHit(val userId: String, val name: String, val username: String, val photoUrl: String?)
data class CommunityHit(val id: String, val name: String, val description: String, val photoUrl: String?)

data class SearchUiState(
    val query: String = "",
    val filter: SearchFilter = SearchFilter.ALL,
    val searching: Boolean = false,
    val chatHits: List<ChatHit> = emptyList(),
    val messageHits: List<MessageHit> = emptyList(),
    val contactHits: List<ContactHit> = emptyList(),
    val groupHits: List<ChatHit> = emptyList(),
    val communityHits: List<CommunityHit> = emptyList(),
) {
    val hasResults: Boolean
        get() = chatHits.isNotEmpty() || messageHits.isNotEmpty() || contactHits.isNotEmpty() ||
            groupHits.isNotEmpty() || communityHits.isNotEmpty()

    val visibleChats: List<ChatHit>
        get() = if (filter == SearchFilter.ALL || filter == SearchFilter.CHATS) chatHits else emptyList()
    val visibleMessages: List<MessageHit>
        get() = if (filter == SearchFilter.ALL || filter == SearchFilter.MESSAGES) messageHits else emptyList()
    val visibleContacts: List<ContactHit>
        get() = if (filter == SearchFilter.ALL || filter == SearchFilter.CONTACTS) contactHits else emptyList()
    val visibleGroups: List<ChatHit>
        get() = if (filter == SearchFilter.ALL || filter == SearchFilter.GROUPS) groupHits else emptyList()
    val visibleCommunities: List<CommunityHit>
        get() = if (filter == SearchFilter.ALL || filter == SearchFilter.COMMUNITIES) communityHits else emptyList()
}

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val searchRepository: SearchRepository,
    private val userRepository: UserRepository,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query

    private val _filter = MutableStateFlow(SearchFilter.ALL)
    val filter: StateFlow<SearchFilter> = _filter

    private val currentUserId = MutableStateFlow<String?>(null)

    private val rawResults = combine(
        _query.debounce(300).distinctUntilChanged(),
        userRepository.observeAllUsers(),
        userRepository.observeCurrentUser().map { it?.id }.distinctUntilChanged(),
    ) { q, users, uid -> Triple(q.trim(), users.associateBy { it.id }, uid) }
        .flatMapLatest { (q, userMap, uid) ->
            if (q.length < 2) {
                flowOf(Parsed(q, userMap, uid, com.chatc.app.domain.model.SearchResults()))
            } else {
                searchRepository.search(q).map { res ->
                    Parsed(q, userMap, uid, res)
                }
            }
        }

    private data class Parsed(
        val query: String,
        val userMap: Map<String, User>,
        val myId: String?,
        val results: com.chatc.app.domain.model.SearchResults,
    )

    private val parsed = rawResults

    val uiState: StateFlow<SearchUiState> = combine(
        _query,
        _filter,
        parsed,
    ) { query, filter, p ->
        val userMap = p.userMap
        val myId = p.myId
        fun chatTitle(chat: Chat): String {
            val t = chat.title
            if (!t.isNullOrBlank()) return t
            val peerId = chat.peerId(myId ?: "")
            return userMap[peerId]?.fullName ?: if (chat.type == ChatType.GROUP) "Group" else "Chat"
        }
        fun chatPhoto(chat: Chat): String? {
            if (!chat.photoUrl.isNullOrBlank()) return chat.photoUrl
            val peerId = chat.peerId(myId ?: "")
            return userMap[peerId]?.photoUrl
        }
        val r = p.results
        SearchUiState(
            query = query,
            filter = filter,
            searching = p.query.length >= 2 && query.trim() != p.query,
            chatHits = r.chats.map { chat ->
                ChatHit(
                    chatId = chat.id,
                    title = chatTitle(chat),
                    preview = chat.lastMessagePreview ?: "Direct chat",
                    photoUrl = chatPhoto(chat),
                )
            },
            messageHits = r.messages.map { msg ->
                val sender = userMap[msg.senderId]?.fullName ?: if (msg.senderId == myId) "You" else "User"
                MessageHit(
                    messageId = msg.id,
                    chatId = msg.chatId,
                    title = sender,
                    preview = msg.preview(),
                )
            },
            contactHits = r.users.map { u ->
                ContactHit(userId = u.id, name = u.fullName, username = u.username, photoUrl = u.photoUrl)
            },
            groupHits = r.groups.map { chat ->
                ChatHit(
                    chatId = chat.id,
                    title = chatTitle(chat),
                    preview = chat.lastMessagePreview ?: "Group chat",
                    photoUrl = chatPhoto(chat),
                )
            },
            communityHits = r.communities.map { c ->
                CommunityHit(id = c.id, name = c.name, description = c.description, photoUrl = c.photoUrl)
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState())

    fun setQuery(value: String) {
        _query.value = value
    }

    fun setFilter(value: SearchFilter) {
        _filter.value = value
    }
}

@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenCommunity: (String) -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = ChatcTheme.colors

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ChatcIconButton(
                    icon = Icons.Filled.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                )
                ChatcSearchField(
                    value = state.query,
                    onValueChange = viewModel::setQuery,
                    modifier = Modifier.weight(1f),
                    placeholder = "Search chats, people, groups...",
                    onClear = { viewModel.setQuery("") },
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(SearchFilter.entries.toList()) { filter ->
                    val selected = state.filter == filter
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (selected) colors.brandPrimary else colors.surface)
                            .clickable { viewModel.setFilter(filter) }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) Color.White else colors.textSecondary,
                        )
                    }
                }
            }

            when {
                state.query.trim().length < 2 -> {
                    EmptyState(
                        icon = Icons.Outlined.Search,
                        title = "Search CHATC",
                        message = "Type at least 2 characters to search chats, messages, contacts, groups and communities.",
                    )
                }
                !state.hasResults && !state.searching -> {
                    EmptyState(
                        icon = Icons.Outlined.Search,
                        title = "No results",
                        message = "Nothing matched \"${state.query.trim()}\". Try a different name or keyword.",
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        if (state.visibleChats.isNotEmpty()) {
                            item { SectionHeader(title = "Chats") }
                            items(state.visibleChats, key = { "chat_${it.chatId}" }) { hit ->
                                ResultRow(
                                    title = hit.title,
                                    subtitle = hit.preview,
                                    photoUrl = hit.photoUrl,
                                    onClick = { onOpenChat(hit.chatId) },
                                )
                            }
                        }
                        if (state.visibleMessages.isNotEmpty()) {
                            item { SectionHeader(title = "Messages") }
                            items(state.visibleMessages, key = { "msg_${it.messageId}" }) { hit ->
                                ResultRow(
                                    title = hit.title,
                                    subtitle = hit.preview,
                                    photoUrl = null,
                                    onClick = { onOpenChat(hit.chatId) },
                                )
                            }
                        }
                        if (state.visibleContacts.isNotEmpty()) {
                            item { SectionHeader(title = "People") }
                            items(state.visibleContacts, key = { "user_${it.userId}" }) { hit ->
                                ResultRow(
                                    title = hit.name,
                                    subtitle = "@${hit.username}",
                                    photoUrl = hit.photoUrl,
                                    onClick = { onOpenUser(hit.userId) },
                                )
                            }
                        }
                        if (state.visibleGroups.isNotEmpty()) {
                            item { SectionHeader(title = "Groups") }
                            items(state.visibleGroups, key = { "group_${it.chatId}" }) { hit ->
                                ResultRow(
                                    title = hit.title,
                                    subtitle = hit.preview,
                                    photoUrl = hit.photoUrl,
                                    onClick = { onOpenChat(hit.chatId) },
                                )
                            }
                        }
                        if (state.visibleCommunities.isNotEmpty()) {
                            item { SectionHeader(title = "Communities") }
                            items(state.visibleCommunities, key = { "community_${it.id}" }) { hit ->
                                ResultRow(
                                    title = hit.name,
                                    subtitle = hit.description,
                                    photoUrl = hit.photoUrl,
                                    onClick = { onOpenCommunity(hit.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultRow(
    title: String,
    subtitle: String,
    photoUrl: String?,
    onClick: () -> Unit,
) {
    val colors = ChatcTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ChatcAvatar(name = title, photoUrl = photoUrl, size = 44.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
