package com.chatc.app.feature.contacts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PersonRemove
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.chatc.app.core.designsystem.components.ChatcTopBar
import com.chatc.app.core.designsystem.components.ConfirmDialog
import com.chatc.app.core.designsystem.components.LoadingState
import com.chatc.app.core.designsystem.components.Pill
import com.chatc.app.core.designsystem.components.SettingRow
import com.chatc.app.core.designsystem.theme.ChatcTheme
import com.chatc.app.domain.model.User
import com.chatc.app.domain.repository.ChatRepository
import com.chatc.app.domain.repository.ContactRepository
import com.chatc.app.domain.repository.ModerationRepository
import com.chatc.app.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class UserProfileUiState(
    val loading: Boolean = true,
    val user: User? = null,
    val isContact: Boolean = false,
    val isBlocked: Boolean = false,
    val isSelf: Boolean = false,
)

@HiltViewModel
class UserProfileViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val userRepository: UserRepository,
    private val contactRepository: ContactRepository,
    private val chatRepository: ChatRepository,
    private val moderationRepository: ModerationRepository,
) : ViewModel() {

    val userId: String = savedStateHandle.get<String>("userId") ?: ""
    private val meFlow = userRepository.observeCurrentUser()

    val uiState: StateFlow<UserProfileUiState> = combine(
        userRepository.observeUser(userId),
        meFlow,
        contactRepository.observeContacts(),
        contactRepository.observeBlockedUsers(),
    ) { user, me, contacts, blocked ->
        UserProfileUiState(
            loading = false,
            user = user,
            isContact = contacts.any { it.userId == userId },
            isBlocked = blocked.any { it.id == userId },
            isSelf = me?.id == userId,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserProfileUiState())

    private val _events = Channel<String>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()
    private val _openedChat = Channel<String>(Channel.BUFFERED)
    val openedChat = _openedChat.receiveAsFlow()

    fun addContact() {
        viewModelScope.launch {
            contactRepository.addContact(userId)
                .onSuccess { _events.send("Added to contacts") }
                .onFailure { _events.send(it.message ?: "Could not add contact") }
        }
    }

    fun removeContact() {
        viewModelScope.launch {
            contactRepository.removeContact(userId)
                .onSuccess { _events.send("Removed from contacts") }
                .onFailure { _events.send(it.message ?: "Could not remove contact") }
        }
    }

    fun block() {
        viewModelScope.launch {
            contactRepository.blockUser(userId)
                .onSuccess { _events.send("User blocked") }
                .onFailure { _events.send(it.message ?: "Could not block user") }
        }
    }

    fun unblock() {
        viewModelScope.launch {
            contactRepository.unblockUser(userId)
                .onSuccess { _events.send("User unblocked") }
                .onFailure { _events.send(it.message ?: "Could not unblock user") }
        }
    }

    fun report(reason: String) {
        viewModelScope.launch {
            moderationRepository.reportUser(userId, reason)
                .onSuccess { _events.send("Report sent. Thanks for helping keep CHATC safe.") }
                .onFailure { _events.send(it.message ?: "Could not send report") }
        }
    }

    fun startChat() {
        viewModelScope.launch {
            chatRepository.createOrGetDirectChat(userId)
                .onSuccess { _openedChat.send(it) }
                .onFailure { _events.send(it.message ?: "Could not start chat") }
        }
    }
}

@Composable
fun UserProfileScreen(
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit,
    onCall: (peerId: String, video: Boolean) -> Unit,
    viewModel: UserProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = ChatcTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }

    var showReportDialog by remember { mutableStateOf(false) }
    var showBlockConfirm by remember { mutableStateOf(false) }
    var showRemoveConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }
    LaunchedEffect(Unit) {
        viewModel.openedChat.collect { onOpenChat(it) }
    }

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { ChatcTopBar(title = "Profile", onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        val user = state.user
        if (state.loading) {
            LoadingState(modifier = Modifier.padding(padding))
        } else if (user == null) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("User not found", color = colors.textSecondary)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState()),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp, horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ChatcAvatar(name = user.fullName, photoUrl = user.photoUrl, size = 104.dp)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = user.fullName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "@${user.username}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.brandPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (user.isOnline) Pill(text = "Online")
                        if (state.isContact) Pill(text = "Contact")
                        if (user.emailVerified) Pill(text = "Email verified")
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = if (user.about.isNotBlank()) user.about else "About info is hidden",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                    if (user.lastSeen != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = DateTimeUtils.formatLastSeen(user.lastSeen),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                        )
                    }
                }

                if (!state.isSelf) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ChatcPrimaryButton(
                            text = "Message",
                            icon = Icons.Filled.Chat,
                            onClick = viewModel::startChat,
                            enabled = !state.isBlocked,
                            modifier = Modifier.weight(1f),
                        )
                        ChatcOutlinedButton(
                            text = "Audio",
                            icon = Icons.Filled.Call,
                            onClick = { onCall(user.id, false) },
                            enabled = !state.isBlocked,
                            modifier = Modifier.weight(1f),
                        )
                        ChatcOutlinedButton(
                            text = "Video",
                            icon = Icons.Filled.Videocam,
                            onClick = { onCall(user.id, true) },
                            enabled = !state.isBlocked,
                            modifier = Modifier.weight(0.8f),
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                }

                if (state.isBlocked) {
                    Text(
                        text = "You blocked this user. Unblock to message or call them again.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.warning,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.surface),
                ) {
                    if (!state.isSelf) {
                        if (state.isContact) {
                            SettingRow(
                                icon = Icons.Outlined.PersonRemove,
                                title = "Remove from contacts",
                                onClick = { showRemoveConfirm = true },
                            )
                        } else {
                            SettingRow(
                                icon = Icons.Outlined.PersonAdd,
                                title = "Add to contacts",
                                onClick = viewModel::addContact,
                            )
                        }
                        if (state.isBlocked) {
                            SettingRow(
                                icon = Icons.Outlined.Block,
                                title = "Unblock user",
                                onClick = viewModel::unblock,
                            )
                        } else {
                            SettingRow(
                                icon = Icons.Outlined.Block,
                                title = "Block user",
                                titleColor = colors.danger,
                                iconTint = colors.danger,
                                onClick = { showBlockConfirm = true },
                            )
                        }
                        SettingRow(
                            icon = Icons.Outlined.Report,
                            title = "Report user",
                            titleColor = colors.danger,
                            iconTint = colors.danger,
                            showDivider = false,
                            onClick = { showReportDialog = true },
                        )
                    } else {
                        SettingRow(
                            icon = Icons.Outlined.ChatBubbleOutline,
                            title = "This is you",
                            subtitle = "Manage your profile from the Profile tab",
                            onClick = null,
                            showDivider = false,
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showBlockConfirm) {
        ConfirmDialog(
            title = "Block user?",
            message = "Blocked users cannot message or call you. You can unblock them anytime.",
            confirmLabel = "Block",
            destructive = true,
            onConfirm = {
                showBlockConfirm = false
                viewModel.block()
            },
            onDismiss = { showBlockConfirm = false },
        )
    }

    if (showRemoveConfirm) {
        ConfirmDialog(
            title = "Remove contact?",
            message = "This removes the contact from your contact list. Your chat history stays intact.",
            confirmLabel = "Remove",
            destructive = true,
            onConfirm = {
                showRemoveConfirm = false
                viewModel.removeContact()
            },
            onDismiss = { showRemoveConfirm = false },
        )
    }

    if (showReportDialog) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Report user", color = colors.textPrimary) },
            text = {
                Column {
                    Text(
                        text = "Tell us what is wrong. Reports are reviewed by the moderation team.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it.take(300) },
                        placeholder = { Text("Reason (spam, abuse, impersonation…)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showReportDialog = false
                        viewModel.report(reason.ifBlank { "Reported by user" })
                    },
                ) { Text("Submit report", color = colors.danger, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text("Cancel", color = colors.textSecondary) }
            },
        )
    }
}
