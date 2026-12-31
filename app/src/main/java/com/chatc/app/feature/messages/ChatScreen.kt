package com.chatc.app.feature.messages

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Forward
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Reply
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import coil.compose.SubcomposeAsyncImage
import com.chatc.app.core.common.DateTimeUtils
import com.chatc.app.core.designsystem.components.ChatcAvatar
import com.chatc.app.core.designsystem.components.ChatcIconButton
import com.chatc.app.core.designsystem.components.ChatcSearchField
import com.chatc.app.core.designsystem.components.ConfirmDialog
import com.chatc.app.core.designsystem.components.EmptyState
import com.chatc.app.core.designsystem.components.InfoBanner
import com.chatc.app.core.designsystem.components.LoadingState
import com.chatc.app.core.designsystem.components.OfflineBanner
import com.chatc.app.core.designsystem.components.OptionSheet
import com.chatc.app.core.designsystem.components.SheetOption
import com.chatc.app.core.designsystem.theme.ChatcTheme
import com.chatc.app.domain.model.ChatType
import com.chatc.app.domain.model.Message
import com.chatc.app.domain.model.MessageType
import kotlinx.coroutines.launch

private val reactionEmojis = listOf("👍", "❤️", "😂", "😮", "😢", "🙏", "🔥", "🎉")

@Composable
fun ChatScreen(
    onBack: () -> Unit,
    onOpenGroupInfo: (String) -> Unit,
    onOpenUser: (String) -> Unit,
    onCall: (peerId: String, video: Boolean) -> Unit = { _, _ -> },
    viewModel: ChatViewModel = hiltViewModel(),
) {
    val colors = ChatcTheme.colors
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    val header by viewModel.header.collectAsStateWithLifecycle()
    val chat by viewModel.chat.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val forwardTargets by viewModel.forwardTargets.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val users by viewModel.users.collectAsStateWithLifecycle()
    val myId by viewModel.currentUserId.collectAsStateWithLifecycle()
    val paged = viewModel.messages.collectAsLazyPagingItems()

    var inputText by remember { mutableStateOf("") }
    var replyTo by remember { mutableStateOf<Message?>(null) }
    var editingMessage by remember { mutableStateOf<Message?>(null) }
    var actionMessage by remember { mutableStateOf<Message?>(null) }
    var reactionFor by remember { mutableStateOf<Message?>(null) }
    var forwardFor by remember { mutableStateOf<Message?>(null) }
    var mediaPreview by remember { mutableStateOf<Message?>(null) }
    var searchVisible by remember { mutableStateOf(false) }
    var showChatMenu by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val usersById = remember(users) { users.associateBy { it.id } }

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    LaunchedEffect(paged.itemCount) {
        if (paged.itemCount > 0) {
            viewModel.markRead()
            runCatching { listState.scrollToItem(0) }
        }
    }

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (searchVisible) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.background)
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ChatcIconButton(
                        icon = Icons.Filled.Close,
                        contentDescription = "Close search",
                        onClick = {
                            searchVisible = false
                            viewModel.setSearchQuery("")
                        },
                    )
                    ChatcSearchField(
                        value = searchQuery,
                        onValueChange = viewModel::setSearchQuery,
                        placeholder = "Search in chat",
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                ChatHeaderBar(
                    header = header,
                    onBack = onBack,
                    onOpenProfile = {
                        if (header.isGroup) onOpenGroupInfo(viewModel.chatId)
                        else header.peerId?.let(onOpenUser)
                    },
                    onSearch = { searchVisible = true },
                    onAudioCall = { header.peerId?.let { onCall(it, false) } },
                    onVideoCall = { header.peerId?.let { onCall(it, true) } },
                    onMenu = { showChatMenu = true },
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
        ) {
            OfflineBanner(visible = !isOnline)

            if (searchVisible) {
                if (searchQuery.isBlank()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Type to search messages in this chat",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                    }
                } else if (searchResults.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No messages found",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(searchResults, key = { it.id }) { msg ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        searchVisible = false
                                        viewModel.setSearchQuery("")
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    text = if (msg.senderId == myId) "You" else usersById[msg.senderId]?.fullName ?: "User",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.brandPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = msg.text.ifBlank { msg.preview() },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = DateTimeUtils.formatFull(msg.timestamp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    }
                }
            } else {
                header.announcement?.takeIf { it.isNotBlank() }?.let { announcement ->
                    InfoBanner(
                        text = "Announcement: $announcement",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val refresh = paged.loadState.refresh
                    when {
                        refresh is LoadState.Loading && paged.itemCount == 0 -> LoadingState()
                        paged.itemCount == 0 && refresh is LoadState.NotLoading -> Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            EmptyState(
                                icon = Icons.Outlined.ChatBubbleOutline,
                                title = "No messages yet",
                                message = "Say hi! Send a message to start the conversation.",
                            )
                        }
                        else -> LazyColumn(
                            state = listState,
                            reverseLayout = true,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = 8.dp),
                        ) {
                            items(
                                count = paged.itemCount,
                                key = paged.itemKey { it.id },
                            ) { index ->
                                val message = paged[index] ?: return@items
                                val older = if (index + 1 < paged.itemCount) paged[index + 1] else null
                                val isOwn = message.senderId == myId
                                val showDateSeparator = older == null ||
                                    DateTimeUtils.dateSeparator(older.timestamp) != DateTimeUtils.dateSeparator(message.timestamp)
                                val showSender = header.isGroup && !isOwn && (older == null || older.senderId != message.senderId)
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    if (showDateSeparator) {
                                        DateSeparator(DateTimeUtils.dateSeparator(message.timestamp))
                                    }
                                    MessageBubble(
                                        message = message,
                                        isOwn = isOwn,
                                        senderName = usersById[message.senderId]?.fullName ?: "User",
                                        senderPhoto = usersById[message.senderId]?.photoUrl,
                                        showSender = showSender,
                                        showAvatar = header.isGroup && !isOwn && showSender,
                                        onLongClick = { actionMessage = it },
                                        onRetry = { viewModel.retry(it.id) },
                                        onOpenMedia = { msg -> mediaPreview = msg },
                                    )
                                }
                            }
                        }
                    }
                }

                ChatInputBar(
                    value = inputText,
                    onValueChange = { inputText = it },
                    replyPreview = replyTo?.preview(),
                    onCancelReply = { replyTo = null },
                    editing = editingMessage != null,
                    onCancelEdit = {
                        editingMessage = null
                        inputText = ""
                    },
                    contacts = contacts,
                    onSendText = {
                        val text = inputText.trim()
                        if (text.isNotEmpty()) {
                            val editing = editingMessage
                            if (editing != null) {
                                viewModel.editMessage(editing.id, text)
                                editingMessage = null
                            } else {
                                viewModel.sendText(text, replyTo)
                                replyTo = null
                            }
                            inputText = ""
                        }
                    },
                    onSendMedia = { uri, type, fileName, mimeType, fileSize ->
                        viewModel.sendMedia(
                            localUri = uri,
                            type = type,
                            replyTo = replyTo,
                            fileName = fileName,
                            mimeType = mimeType,
                            fileSize = fileSize,
                        )
                        replyTo = null
                    },
                    onSendVoice = { uri, durationMs ->
                        viewModel.sendMedia(
                            localUri = uri,
                            type = MessageType.VOICE,
                            replyTo = replyTo,
                            fileName = "voice_note.m4a",
                            mimeType = "audio/mp4",
                            durationMs = durationMs,
                        )
                        replyTo = null
                    },
                    onSendLocation = { lat, lng ->
                        viewModel.sendLocation(lat, lng, replyTo)
                        replyTo = null
                    },
                    onSendContact = { name, phone ->
                        viewModel.sendContact(name, phone, replyTo)
                        replyTo = null
                    },
                    onError = { message ->
                        scope.launch { snackbarHostState.showSnackbar(message) }
                    },
                    onTyping = { typing -> viewModel.setTyping(typing) },
                )
            }
        }
    }

    // ---- Chat menu ----
    if (showChatMenu) {
        val menuOptions = buildList {
            add(SheetOption(label = if (header.isGroup) "Group info" else "Contact info", icon = Icons.Outlined.Info))
            add(SheetOption(label = "Search in chat", icon = Icons.Filled.Search))
            add(
                SheetOption(
                    label = if (header.isMuted) "Unmute notifications" else "Mute notifications",
                    icon = if (header.isMuted) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsOff,
                ),
            )
            add(SheetOption(label = if (header.isPinned) "Unpin chat" else "Pin chat", icon = Icons.Outlined.PushPin))
            add(
                SheetOption(
                    label = if (header.isArchived) "Unarchive chat" else "Archive chat",
                    icon = if (header.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                ),
            )
            add(SheetOption(label = "Clear chat", icon = Icons.Outlined.DeleteOutline))
            add(SheetOption(label = "Delete chat", icon = Icons.Outlined.DeleteOutline, destructive = true))
        }
        OptionSheet(
            title = header.title,
            options = menuOptions,
            onDismiss = { showChatMenu = false },
            onSelect = { index ->
                showChatMenu = false
                when (index) {
                    0 -> {
                        if (header.isGroup) onOpenGroupInfo(viewModel.chatId)
                        else header.peerId?.let(onOpenUser)
                    }
                    1 -> searchVisible = true
                    2 -> viewModel.toggleMuted()
                    3 -> viewModel.togglePinned()
                    4 -> viewModel.toggleArchived()
                    5 -> showClearConfirm = true
                    6 -> showDeleteConfirm = true
                }
            },
        )
    }

    // ---- Message actions ----
    actionMessage?.let { msg ->
        val isOwn = msg.senderId == myId
        val canEdit = isOwn && msg.type == MessageType.TEXT && !msg.isDeletedForEveryone
        val canDeleteEveryone = isOwn && !msg.isDeletedForEveryone && msg.isWithinDeleteWindow()
        val options = buildList {
            if (!msg.isDeletedForEveryone) {
                add(SheetOption(label = "Reply", icon = Icons.Outlined.Reply))
                add(SheetOption(label = "React", icon = Icons.Outlined.EmojiEmotions))
                if (msg.text.isNotBlank()) add(SheetOption(label = "Copy text", icon = Icons.Outlined.ContentCopy))
                add(SheetOption(label = "Forward", icon = Icons.Outlined.Forward))
                if (canEdit) add(SheetOption(label = "Edit", icon = Icons.Outlined.Edit))
            }
            add(
                SheetOption(
                    label = if (msg.isPinned) "Unpin message" else "Pin message",
                    icon = Icons.Outlined.PushPin,
                ),
            )
            add(
                SheetOption(
                    label = if (msg.isStarred) "Unstar message" else "Star message",
                    icon = if (msg.isStarred) Icons.Outlined.Star else Icons.Outlined.StarOutline,
                ),
            )
            add(SheetOption(label = "Delete for me", icon = Icons.Outlined.DeleteOutline, destructive = true))
            if (canDeleteEveryone) {
                add(SheetOption(label = "Delete for everyone", icon = Icons.Outlined.DeleteOutline, destructive = true))
            }
            if (!isOwn) {
                add(SheetOption(label = "Report message", icon = Icons.Outlined.Info, destructive = true))
            }
        }
        OptionSheet(
            title = "Message",
            options = options,
            onDismiss = { actionMessage = null },
            onSelect = { index ->
                val label = options[index].label
                actionMessage = null
                when {
                    label == "Reply" -> {
                        replyTo = msg
                        editingMessage = null
                    }
                    label == "React" -> reactionFor = msg
                    label == "Copy text" -> {
                        clipboard.setText(AnnotatedString(msg.text))
                        scope.launch { snackbarHostState.showSnackbar("Copied to clipboard") }
                    }
                    label == "Forward" -> forwardFor = msg
                    label == "Edit" -> {
                        editingMessage = msg
                        replyTo = null
                        inputText = msg.text
                    }
                    label == "Pin message" -> viewModel.togglePin(msg.id)
                    label == "Unpin message" -> viewModel.togglePin(msg.id)
                    label == "Star message" -> viewModel.toggleStar(msg.id)
                    label == "Unstar message" -> viewModel.toggleStar(msg.id)
                    label == "Delete for me" -> viewModel.deleteForMe(msg.id)
                    label == "Delete for everyone" -> viewModel.deleteForEveryone(msg.id)
                    label == "Report message" -> viewModel.reportMessage(msg.id, "Inappropriate message reported by user")
                }
            },
        )
    }

    // ---- Reaction picker ----
    reactionFor?.let { msg ->
        ReactionPickerDialog(
            onDismiss = { reactionFor = null },
            onPick = { emoji ->
                reactionFor = null
                viewModel.toggleReaction(msg.id, emoji)
            },
        )
    }

    // ---- Forward dialog ----
    forwardFor?.let { msg ->
        ForwardDialog(
            chats = forwardTargets,
            myId = myId,
            usersById = usersById,
            onDismiss = { forwardFor = null },
            onPick = { targetId ->
                forwardFor = null
                viewModel.forward(msg.id, targetId)
            },
        )
    }

    // ---- Media preview ----
    mediaPreview?.let { msg ->
        val model = msg.mediaUrl ?: msg.localUri
        if (msg.type == MessageType.IMAGE && model != null) {
            Dialog(onDismissRequest = { mediaPreview = null }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black)
                        .padding(8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    SubcomposeAsyncImage(
                        model = model,
                        contentDescription = "Photo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp),
                        error = {
                            Box(
                                modifier = Modifier.padding(32.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("Unable to load image", color = Color.White)
                            }
                        },
                    )
                }
            }
        } else {
            LaunchedEffect(msg.id) {
                mediaPreview = null
                runCatching {
                    val uri = Uri.parse(msg.mediaUrl ?: msg.localUri ?: return@runCatching)
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, msg.mimeType ?: if (msg.type == MessageType.VIDEO) "video/*" else "*/*")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(intent)
                }.onFailure {
                    scope.launch { snackbarHostState.showSnackbar("No app available to open this file") }
                }
            }
        }
    }

    if (showClearConfirm) {
        ConfirmDialog(
            title = "Clear chat?",
            message = "All messages in this chat will be removed from this device. This cannot be undone.",
            confirmLabel = "Clear",
            destructive = true,
            onConfirm = {
                showClearConfirm = false
                viewModel.clearChat()
            },
            onDismiss = { showClearConfirm = false },
        )
    }

    if (showDeleteConfirm) {
        ConfirmDialog(
            title = "Delete chat?",
            message = "This chat and all its messages will be deleted from this device.",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deleteChat()
                onBack()
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}

@Composable
private fun ChatHeaderBar(
    header: ChatHeader,
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
    onSearch: () -> Unit,
    onAudioCall: () -> Unit,
    onVideoCall: () -> Unit,
    onMenu: () -> Unit,
) {
    val colors = ChatcTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background)
            .statusBarsPadding()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ChatcIconButton(icon = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", onClick = onBack)
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onOpenProfile)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChatcAvatar(
                name = header.title.ifBlank { "CHATC" },
                photoUrl = header.photoUrl,
                size = 40.dp,
                showOnline = !header.isGroup,
                isOnline = header.isOnline,
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = header.title.ifBlank { "Chat" },
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = header.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (header.isTyping || header.isOnline) colors.online else colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!header.isGroup && header.peerId != null) {
            ChatcIconButton(icon = Icons.Filled.Call, contentDescription = "Audio call", onClick = onAudioCall)
            ChatcIconButton(icon = Icons.Filled.Videocam, contentDescription = "Video call", onClick = onVideoCall)
        } else {
            ChatcIconButton(icon = Icons.Filled.Search, contentDescription = "Search in chat", onClick = onSearch)
        }
        ChatcIconButton(icon = Icons.Filled.MoreVert, contentDescription = "More options", onClick = onMenu)
    }
}

@Composable
private fun DateSeparator(label: String) {
    val colors = ChatcTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(colors.surface)
                .padding(horizontal = 12.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun ReactionPickerDialog(
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    val colors = ChatcTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("React with", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary) },
        text = {
            Column {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    reactionEmojis.take(4).forEach { emoji ->
                        Text(
                            text = emoji,
                            style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onPick(emoji) }
                                .padding(6.dp),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    reactionEmojis.drop(4).forEach { emoji ->
                        Text(
                            text = emoji,
                            style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onPick(emoji) }
                                .padding(6.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) }
        },
    )
}

@Composable
private fun ForwardDialog(
    chats: List<com.chatc.app.domain.model.Chat>,
    myId: String,
    usersById: Map<String, com.chatc.app.domain.model.User>,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    val colors = ChatcTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Forward to", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary) },
        text = {
            if (chats.isEmpty()) {
                Text("No chats available. Start a chat first.", color = colors.textSecondary)
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    items(chats, key = { it.id }) { chat ->
                        val isDirect = chat.type == ChatType.DIRECT
                        val peer = if (isDirect) usersById[chat.peerId(myId)] else null
                        val title = if (isDirect) peer?.fullName ?: "CHATC user" else chat.title ?: "Group"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPick(chat.id) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ChatcAvatar(name = title, photoUrl = if (isDirect) peer?.photoUrl else chat.photoUrl, size = 38.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(title, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) }
        },
    )
}
