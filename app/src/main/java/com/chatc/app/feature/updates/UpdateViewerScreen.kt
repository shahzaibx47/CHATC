package com.chatc.app.feature.updates

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.SubcomposeAsyncImage
import com.chatc.app.core.designsystem.components.ChatcAvatar
import com.chatc.app.core.designsystem.components.ChatcIconButton
import com.chatc.app.core.designsystem.components.ChatcTextField
import com.chatc.app.core.designsystem.components.ConfirmDialog
import com.chatc.app.core.designsystem.components.OptionSheet
import com.chatc.app.core.designsystem.components.SheetOption
import com.chatc.app.core.designsystem.theme.ChatcTheme
import com.chatc.app.domain.model.Update
import com.chatc.app.domain.model.UpdateType
import com.chatc.app.domain.model.User
import com.chatc.app.domain.repository.ChatRepository
import com.chatc.app.domain.repository.MessageRepository
import com.chatc.app.domain.repository.UpdateRepository
import com.chatc.app.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private val REACTION_EMOJIS = listOf("❤️", "😂", "😮", "😢", "👍", "🔥")

data class UpdateViewerUiState(
    val loading: Boolean = true,
    val update: Update? = null,
    val author: User? = null,
    val isMine: Boolean = false,
    val viewers: List<User> = emptyList(),
    val replySending: Boolean = false,
    val replySent: Boolean = false,
    val error: String? = null,
)

private data class ReplyUi(
    val sending: Boolean = false,
    val sent: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class UpdateViewerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val updateRepository: UpdateRepository,
    private val userRepository: UserRepository,
    private val chatRepository: ChatRepository,
    private val messageRepository: MessageRepository,
) : ViewModel() {

    private val updateId: String = savedStateHandle["updateId"] ?: ""

    private val authorState = MutableStateFlow<AuthorLoad>(AuthorLoad())
    private val viewersState = MutableStateFlow<List<User>>(emptyList())
    private val replyState = MutableStateFlow(ReplyUi())

    private data class AuthorLoad(val loaded: Boolean = false, val author: User? = null)

    val uiState: StateFlow<UpdateViewerUiState> = combine(
        updateRepository.observeUpdate(updateId),
        authorState,
        userRepository.observeCurrentUser(),
        viewersState,
        replyState,
    ) { update, authorLoad, me, viewers, reply ->
        UpdateViewerUiState(
            loading = !authorLoad.loaded,
            update = update,
            author = authorLoad.author,
            isMine = update != null && me != null && update.authorId == me.id,
            viewers = viewers,
            replySending = reply.sending,
            replySent = reply.sent,
            error = reply.error,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UpdateViewerUiState())

    init {
        viewModelScope.launch {
            val update = updateRepository.getUpdate(updateId)
            if (update == null) {
                authorState.value = AuthorLoad(loaded = true, author = null)
                return@launch
            }
            val author = userRepository.getUser(update.authorId)
            authorState.value = AuthorLoad(loaded = true, author = author)
            val me = userRepository.observeCurrentUser().first()
            if (me == null || me.id != update.authorId) {
                updateRepository.markViewed(updateId)
            }
            updateRepository.observeUpdate(updateId)
                .map { it?.viewerIds ?: emptyList() }
                .distinctUntilChanged()
                .collect { ids ->
                    viewersState.value = if (ids.isEmpty()) emptyList() else userRepository.getUsers(ids)
                }
        }
    }

    fun toggleReaction(emoji: String) {
        viewModelScope.launch { updateRepository.toggleReaction(updateId, emoji) }
    }

    fun sendReply(text: String, onSent: () -> Unit) {
        val update = uiState.value.update ?: return
        if (text.isBlank()) return
        replyState.value = ReplyUi(sending = true)
        viewModelScope.launch {
            val chatId = chatRepository.createOrGetDirectChat(update.authorId).getOrElse { e ->
                replyState.value = ReplyUi(error = e.message ?: "Could not open chat")
                return@launch
            }
            messageRepository.sendText(chatId, "Replied to your status: ${text.trim()}").fold(
                onSuccess = {
                    replyState.value = ReplyUi(sent = true)
                    onSent()
                },
                onFailure = { e ->
                    replyState.value = ReplyUi(error = e.message ?: "Could not send reply")
                },
            )
        }
    }

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            updateRepository.deleteUpdate(updateId).fold(
                onSuccess = { onDeleted() },
                onFailure = { e ->
                    replyState.value = replyState.value.copy(error = e.message ?: "Could not delete update")
                },
            )
        }
    }
}

@Composable
fun UpdateViewerScreen(
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit,
    viewModel: UpdateViewerViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = ChatcTheme.colors
    var replyText by remember { mutableStateOf("") }
    var showReactions by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val update = state.update
    val progress = remember(update?.createdAt, update?.expiresAt) {
        val created = update?.createdAt ?: 0L
        val expires = update?.expiresAt ?: 0L
        val total = (expires - created).coerceAtLeast(1L)
        val remaining = (expires - System.currentTimeMillis()).coerceAtLeast(0L)
        (remaining.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }

    Scaffold(
        containerColor = Color(0xFF0B1020),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (update == null) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = if (state.loading) "Loading update..." else "This update is no longer available",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White,
                    )
                    Spacer(Modifier.height(12.dp))
                    ChatcIconButton(
                        icon = Icons.Filled.Close,
                        contentDescription = "Close",
                        onClick = onBack,
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(3.dp),
                        color = colors.brandPrimary,
                        trackColor = Color.White.copy(alpha = 0.2f),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ChatcAvatar(
                            name = state.author?.fullName ?: update.authorName,
                            photoUrl = state.author?.photoUrl ?: update.authorPhoto,
                            size = 38.dp,
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.author?.fullName ?: update.authorName.ifBlank { "CHATC user" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                            )
                            Text(
                                text = if (state.isMine) "Your status · 24h" else update.authorName,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.7f),
                            )
                        }
                        ChatcIconButton(
                            icon = Icons.Filled.Close,
                            contentDescription = "Close",
                            onClick = onBack,
                            tint = Color.White,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        when (update.type) {
                            UpdateType.TEXT -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(320.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    parseUpdateColor(update.backgroundColor),
                                                    parseUpdateColor(update.backgroundColor).copy(alpha = 0.7f),
                                                ),
                                            ),
                                        )
                                        .padding(20.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = update.text,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = Color.White,
                                    )
                                }
                            }
                            UpdateType.IMAGE, UpdateType.VIDEO -> {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(420.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(colors.surface),
                                    ) {
                                        if (update.mediaUrl != null) {
                                            if (update.type == UpdateType.VIDEO) {
                                                Column(
                                                    modifier = Modifier.fillMaxSize(),
                                                    verticalArrangement = Arrangement.Center,
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.EmojiEmotions,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(40.dp),
                                                    )
                                                    Spacer(Modifier.height(8.dp))
                                                    Text(
                                                        text = "Video update",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = Color.White,
                                                    )
                                                }
                                            } else {
                                                SubcomposeAsyncImage(
                                                    model = update.mediaUrl,
                                                    contentDescription = "Update media",
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier.fillMaxSize(),
                                                    error = {
                                                        Box(
                                                            modifier = Modifier.fillMaxSize(),
                                                            contentAlignment = Alignment.Center,
                                                        ) {
                                                            Text(
                                                                text = "Media unavailable",
                                                                style = MaterialTheme.typography.bodyMedium,
                                                                color = Color.White.copy(alpha = 0.7f),
                                                            )
                                                        }
                                                    },
                                                )
                                            }
                                        }
                                    }
                                    if (update.text.isNotBlank()) {
                                        Spacer(Modifier.height(12.dp))
                                        Text(
                                            text = update.text,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = Color.White,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (state.isMine) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = "Viewed by ${state.viewers.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.8f),
                            )
                            if (state.viewers.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    state.viewers.take(6).forEach { viewer ->
                                        ChatcAvatar(
                                            name = viewer.fullName,
                                            photoUrl = viewer.photoUrl,
                                            size = 28.dp,
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                androidx.compose.material3.OutlinedButton(
                                    onClick = { showDeleteConfirm = true },
                                    modifier = Modifier.weight(1f),
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        Color.White.copy(alpha = 0.4f),
                                    ),
                                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                                        contentColor = Color.White,
                                    ),
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Delete update")
                                }
                            }
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                            val reactionSummary = update.reactions.entries
                                .filter { it.value.isNotEmpty() }
                                .joinToString("  ") { "${it.key} ${it.value.size}" }
                            if (reactionSummary.isNotBlank()) {
                                Text(
                                    text = reactionSummary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                )
                                Spacer(Modifier.height(8.dp))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ChatcIconButton(
                                    icon = Icons.Outlined.EmojiEmotions,
                                    contentDescription = "React",
                                    onClick = { showReactions = true },
                                    tint = Color.White,
                                )
                                Spacer(Modifier.width(8.dp))
                                ChatcTextField(
                                    value = replyText,
                                    onValueChange = { replyText = it },
                                    modifier = Modifier.weight(1f),
                                    placeholder = "Reply to status...",
                                    singleLine = true,
                                )
                                Spacer(Modifier.width(8.dp))
                                ChatcIconButton(
                                    icon = Icons.Filled.Send,
                                    contentDescription = "Send reply",
                                    onClick = {
                                        val text = replyText
                                        replyText = ""
                                        viewModel.sendReply(text) { onBack() }
                                    },
                                    enabled = replyText.isNotBlank() && !state.replySending,
                                    tint = colors.brandPrimary,
                                )
                            }
                            if (state.replySent) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Reply sent in chat",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.8f),
                                )
                            }
                        }
                    }

                    if (state.error != null) {
                        Text(
                            text = state.error ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFCA5A5),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }

    if (showReactions) {
        OptionSheet(
            options = REACTION_EMOJIS.map { SheetOption(label = it) },
            onDismiss = { showReactions = false },
            onSelect = { index ->
                showReactions = false
                viewModel.toggleReaction(REACTION_EMOJIS[index])
            },
            title = "React to update",
        )
    }

    if (showDeleteConfirm) {
        ConfirmDialog(
            title = "Delete update?",
            message = "This status will be removed immediately.",
            confirmLabel = "Delete",
            onConfirm = {
                showDeleteConfirm = false
                viewModel.delete(onBack)
            },
            onDismiss = { showDeleteConfirm = false },
            destructive = true,
        )
    }
}

private fun parseUpdateColor(hex: String?): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex ?: "#5145D9"))
}.getOrDefault(Color(0xFF5145D9))
