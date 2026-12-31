package com.chatc.app.feature.chats

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.MarkChatUnread
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chatc.app.core.designsystem.components.*
import com.chatc.app.core.designsystem.theme.ChatcTheme
import com.chatc.app.core.common.DateTimeUtils
import com.chatc.app.domain.model.Chat

@Composable
fun ChatsScreen(
    onOpenChat: (String) -> Unit,
    onSearch: () -> Unit,
    onNewChat: () -> Unit,
    onOpenArchived: () -> Unit,
    viewModel: ChatsViewModel = hiltViewModel(),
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
        topBar = { ChatsTopBar(onSearch = onSearch, onNewChat = onNewChat) },
        floatingActionButton = {
            ChatcFab(
                icon = Icons.Filled.AddComment,
                contentDescription = "New chat",
                onClick = onNewChat,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            OfflineBanner(visible = !state.isOnline)
            when {
                state.loading -> ListSkeleton(rows = 7)
                state.chats.isEmpty() -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState(
                        icon = Icons.Outlined.ChatBubbleOutline,
                        title = "No conversations yet",
                        message = "Start a new chat with a contact or discover people on CHATC.",
                        actionLabel = "New chat",
                        onAction = onNewChat,
                    )
                }
                else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                    if (state.archivedCount > 0) {
                        item(key = "archived") {
                            ArchivedRow(count = state.archivedCount, onClick = onOpenArchived)
                        }
                    }
                    items(state.chats, key = { it.chat.id }) { item ->
                        ChatListItem(
                            item = item,
                            onClick = { onOpenChat(item.chat.id) },
                            onLongClick = { actionChat = item },
                        )
                    }
                    item { Spacer(Modifier.height(96.dp)) }
                }
            }
        }
    }

    actionChat?.let { item ->
        val chat = item.chat
        OptionSheet(
            title = item.title,
            onDismiss = { actionChat = null },
            onSelect = { index ->
                actionChat = null
                when (index) {
                    0 -> viewModel.setPinned(chat.id, !chat.isPinned)
                    1 -> viewModel.setMuted(chat.id, !chat.isMuted)
                    2 -> viewModel.setArchived(chat.id, !chat.isArchived)
                    3 -> viewModel.markRead(chat.id)
                    4 -> deleteTarget = item
                }
            },
            options = buildList {
                add(SheetOption(if (chat.isPinned) "Unpin chat" else "Pin chat", Icons.Outlined.PushPin))
                add(SheetOption(if (chat.isMuted) "Unmute notifications" else "Mute notifications", if (chat.isMuted) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsOff))
                add(SheetOption(if (chat.isArchived) "Unarchive chat" else "Archive chat", if (chat.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive))
                if (chat.unreadCount > 0) add(SheetOption("Mark as read", Icons.Outlined.DoneAll))
                add(SheetOption("Delete chat", Icons.Outlined.DeleteOutline, destructive = true))
            },
        )
    }

    deleteTarget?.let { target ->
        val label = if (target.chat.type == com.chatc.app.domain.model.ChatType.GROUP) "Delete group chat" else "Delete chat"
        ConfirmDialog(
            title = label,
            message = "Delete \"${target.title}\" and all its messages from this device? This cannot be undone.",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                deleteTarget = null
                viewModel.deleteChat(target.chat.id)
            },
            onDismiss = { deleteTarget = null },
        )
    }
}

@Composable
private fun ChatsTopBar(onSearch: () -> Unit, onNewChat: () -> Unit) {
    val colors = ChatcTheme.colors
    Surface(color = colors.background) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(60.dp)
                .padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChatcLogo(iconSize = 30.dp)
            Spacer(Modifier.weight(1f))
            ChatcIconButton(icon = Icons.Filled.Search, contentDescription = "Search", onClick = onSearch)
            ChatcIconButton(icon = Icons.Filled.AddComment, contentDescription = "New chat", onClick = onNewChat)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatListItem(
    item: ChatItem,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ChatcTheme.colors
    val chat = item.chat
    Row(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ChatcAvatar(
            name = item.title,
            photoUrl = item.photoUrl,
            size = 54.dp,
            showOnline = chat.type == com.chatc.app.domain.model.ChatType.DIRECT,
            isOnline = item.isOnline,
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (chat.lastMessageAt > 0) DateTimeUtils.formatChatTime(chat.lastMessageAt) else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (chat.unreadCount > 0) colors.brandPrimary else colors.textSecondary,
                )
            }
            Spacer(Modifier.height(3.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (item.isOwnLast && !item.isTyping) {
                    Icon(
                        imageVector = Icons.Filled.DoneAll,
                        contentDescription = "Sent",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontStyle = if (item.isTyping) FontStyle.Italic else FontStyle.Normal,
                    ),
                    color = when {
                        item.isTyping -> colors.brandPrimary
                        chat.unreadCount > 0 -> colors.textPrimary
                        else -> colors.textSecondary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (chat.isMuted) {
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Outlined.NotificationsOff,
                        contentDescription = "Muted",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(15.dp),
                    )
                }
                if (chat.unreadCount > 0) {
                    Spacer(Modifier.width(6.dp))
                    ChatcBadge(count = chat.unreadCount)
                }
            }
        }
    }
}

@Composable
private fun ArchivedRow(count: Int, onClick: () -> Unit) {
    val colors = ChatcTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .combinedClickableCompat(onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Archive, contentDescription = null, tint = colors.brandPrimary)
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = "Archived",
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelLarge,
            color = colors.brandPrimary,
        )
    }
}

private fun Modifier.combinedClickableCompat(onClick: () -> Unit): Modifier =
    this.then(Modifier.clickable(onClick = onClick))
