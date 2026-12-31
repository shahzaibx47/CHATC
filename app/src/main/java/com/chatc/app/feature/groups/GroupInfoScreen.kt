package com.chatc.app.feature.groups

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExitToApp
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PersonAdd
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.chatc.app.core.designsystem.components.ChatcAvatar
import com.chatc.app.core.designsystem.components.ChatcIconButton
import com.chatc.app.core.designsystem.components.ChatcOutlinedButton
import com.chatc.app.core.designsystem.components.ChatcTopBar
import com.chatc.app.core.designsystem.components.ConfirmDialog
import com.chatc.app.core.designsystem.components.LoadingState
import com.chatc.app.core.designsystem.components.OptionSheet
import com.chatc.app.core.designsystem.components.Pill
import com.chatc.app.core.designsystem.components.SectionHeader
import com.chatc.app.core.designsystem.components.SettingRow
import com.chatc.app.core.designsystem.components.SheetOption
import com.chatc.app.core.designsystem.components.SwitchSettingRow
import com.chatc.app.core.designsystem.theme.ChatcTheme
import com.chatc.app.domain.model.Chat
import com.chatc.app.domain.model.ChatType
import com.chatc.app.domain.model.User
import com.chatc.app.domain.repository.AuthRepository
import com.chatc.app.domain.repository.ChatRepository
import com.chatc.app.domain.repository.ModerationRepository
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

data class GroupInfoUiState(
    val loading: Boolean = true,
    val chat: Chat? = null,
    val members: List<User> = emptyList(),
    val nonMembers: List<User> = emptyList(),
    val myId: String = "",
    val isAdmin: Boolean = false,
)

@HiltViewModel
class GroupInfoViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val chatRepository: ChatRepository,
    private val moderationRepository: ModerationRepository,
    userRepository: UserRepository,
    authRepository: AuthRepository,
) : ViewModel() {

    val chatId: String = savedStateHandle.get<String>("chatId") ?: ""

    private val _events = Channel<String>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()
    private val _inviteCodes = Channel<String>(Channel.BUFFERED)
    val inviteCodes = _inviteCodes.receiveAsFlow()
    private val _finished = Channel<Unit>(Channel.BUFFERED)
    val finished = _finished.receiveAsFlow()

    val uiState: StateFlow<GroupInfoUiState> = combine(
        chatRepository.observeChat(chatId),
        userRepository.observeAllUsers(),
        authRepository.sessionState.map { (it as? SessionState.Authenticated)?.userId ?: "" },
    ) { chat, users, myId ->
        val usersById = users.associateBy { it.id }
        val participants = chat?.participantIds ?: emptyList()
        GroupInfoUiState(
            loading = false,
            chat = chat,
            members = participants.mapNotNull { usersById[it] ?: User(id = it, fullName = "CHATC user", username = it) },
            nonMembers = users.filter { it.id !in participants && it.id != myId },
            myId = myId,
            isAdmin = chat?.isAdmin(myId) == true,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GroupInfoUiState())

    fun updateGroupInfo(name: String, description: String, photoUri: String?) = launch {
        chatRepository.updateGroupInfo(chatId, name, description, photoUri)
    }

    fun updateAnnouncement(text: String) = launch {
        chatRepository.updateAnnouncement(chatId, text)
    }

    fun addParticipants(ids: List<String>) = launch {
        chatRepository.addParticipants(chatId, ids).onSuccess { _events.send("Members added") }
    }

    fun removeParticipant(userId: String) = launch {
        chatRepository.removeParticipant(chatId, userId).onSuccess { _events.send("Member removed") }
    }

    fun setAdmin(userId: String, isAdmin: Boolean) = launch {
        chatRepository.setAdmin(chatId, userId, isAdmin)
            .onSuccess { _events.send(if (isAdmin) "Promoted to admin" else "Admin removed") }
    }

    fun setMuted(muted: Boolean) = launch {
        chatRepository.setMuted(chatId, muted)
    }

    fun createInvite() {
        viewModelScope.launch {
            chatRepository.createInviteCode(chatId)
                .onSuccess { _inviteCodes.send(it) }
                .onFailure { _events.send(it.message ?: "Could not create invite code") }
        }
    }

    fun leaveGroup() = launch {
        chatRepository.leaveGroup(chatId)
            .onSuccess { _finished.send(Unit) }
    }

    fun deleteGroup() = launch {
        chatRepository.deleteGroup(chatId)
            .onSuccess { _finished.send(Unit) }
    }

    fun report(reason: String) = launch {
        moderationRepository.reportGroup(chatId, reason)
            .onSuccess { _events.send("Report sent. Thanks for helping keep CHATC safe.") }
    }

    private fun launch(block: suspend () -> Any?) {
        viewModelScope.launch {
            runCatching { block() }.onFailure { _events.send(it.message ?: "Action failed") }
        }
    }
}

@Composable
fun GroupInfoScreen(
    onBack: () -> Unit,
    onOpenUser: (String) -> Unit,
    viewModel: GroupInfoViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = ChatcTheme.colors
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showEditDialog by remember { mutableStateOf(false) }
    var showAnnouncementDialog by remember { mutableStateOf(false) }
    var showAddMembers by remember { mutableStateOf(false) }
    var memberAction by remember { mutableStateOf<User?>(null) }
    var showLeaveConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var reportTarget by remember { mutableStateOf<User?>(null) }
    var showReportGroupConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }
    LaunchedEffect(Unit) {
        viewModel.inviteCodes.collect { code ->
            clipboard.setText(AnnotatedString(code))
            snackbarHostState.showSnackbar("Invite code $code copied to clipboard")
        }
    }
    LaunchedEffect(Unit) {
        viewModel.finished.collect { onBack() }
    }

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ChatcTopBar(
                title = "Group info",
                onBack = onBack,
                actions = {
                    if (state.isAdmin) {
                        ChatcIconButton(
                            icon = Icons.Outlined.Edit,
                            contentDescription = "Edit group",
                            onClick = { showEditDialog = true },
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        val chat = state.chat
        if (state.loading) {
            LoadingState(modifier = Modifier.padding(padding))
        } else if (chat == null || chat.type != ChatType.GROUP) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Group not found", color = colors.textSecondary)
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        ChatcAvatar(name = chat.title ?: "Group", photoUrl = chat.photoUrl, size = 92.dp)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = chat.title ?: "Group",
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${chat.participantIds.size} members",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                        if (!chat.description.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = chat.description ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 32.dp),
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Pill(text = if (state.isAdmin) "You are admin" else "Member")
                            if (chat.isMuted) Pill(text = "Muted", containerColor = colors.warning.copy(alpha = 0.16f), contentColor = colors.warning)
                        }
                    }
                }

                item {
                    SectionHeader(title = "Announcement")
                    SettingRow(
                        icon = Icons.Outlined.Campaign,
                        title = chat.announcement?.takeIf { it.isNotBlank() } ?: "No announcement",
                        subtitle = if (state.isAdmin) "Tap to edit announcement" else null,
                        onClick = if (state.isAdmin) ({ showAnnouncementDialog = true }) else null,
                        showDivider = false,
                    )
                }

                item {
                    SwitchSettingRow(
                        icon = if (chat.isMuted) Icons.Outlined.NotificationsOff else Icons.Outlined.NotificationsActive,
                        title = "Mute notifications",
                        subtitle = "Silence alerts for this group",
                        checked = chat.isMuted,
                        onCheckedChange = viewModel::setMuted,
                        showDivider = false,
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Invite via code",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        ChatcOutlinedButton(
                            text = chat.inviteCode ?: "Generate code",
                            icon = Icons.Outlined.Link,
                            onClick = {
                                if (chat.inviteCode != null) {
                                    clipboard.setText(AnnotatedString(chat.inviteCode))
                                    scope.launch { snackbarHostState.showSnackbar("Invite code copied: ${chat.inviteCode}") }
                                    runCatching {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, "Join my CHATC group \"${chat.title}\" with invite code: ${chat.inviteCode}")
                                        }
                                        context.startActivity(Intent.createChooser(share, "Share invite code"))
                                    }
                                } else {
                                    viewModel.createInvite()
                                }
                            },
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SectionHeader(title = "Members (${state.members.size})", modifier = Modifier.weight(1f))
                        if (state.isAdmin) {
                            TextButton(onClick = { showAddMembers = true }) {
                                Text("Add members", color = colors.brandPrimary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                items(state.members, key = { it.id }) { member ->
                    val isGroupAdmin = chat.adminIds.contains(member.id)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = member.id != state.myId) { memberAction = member }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ChatcAvatar(name = member.fullName, photoUrl = member.photoUrl, size = 44.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (member.id == state.myId) "${member.fullName} (You)" else member.fullName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textPrimary,
                                )
                                if (isGroupAdmin) {
                                    Spacer(Modifier.width(6.dp))
                                    Pill(text = "Admin")
                                }
                            }
                            Text("@${member.username}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        if (member.id == chat.createdBy) {
                            Pill(text = "Creator")
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(12.dp))
                    SettingRow(
                        icon = Icons.Outlined.PersonAdd,
                        title = "Message a member",
                        subtitle = "Open a member's profile from the list above",
                        onClick = null,
                    )
                    SettingRow(
                        icon = Icons.Outlined.Report,
                        title = "Report group",
                        onClick = { showReportGroupConfirm = true },
                    )
                    SettingRow(
                        icon = Icons.Outlined.ExitToApp,
                        title = "Leave group",
                        titleColor = colors.danger,
                        iconTint = colors.danger,
                        onClick = { showLeaveConfirm = true },
                    )
                    if (state.isAdmin || chat.createdBy == state.myId) {
                        SettingRow(
                            icon = Icons.Outlined.DeleteOutline,
                            title = "Delete group",
                            subtitle = "Remove the group for everyone",
                            titleColor = colors.danger,
                            iconTint = colors.danger,
                            onClick = { showDeleteConfirm = true },
                        )
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    if (showEditDialog) {
        val chat = state.chat
        if (chat != null) {
            EditGroupDialog(
                initialName = chat.title ?: "",
                initialDescription = chat.description ?: "",
                onDismiss = { showEditDialog = false },
                onSave = { name, description, photoUri ->
                    showEditDialog = false
                    viewModel.updateGroupInfo(name, description, photoUri)
                },
            )
        }
    }

    if (showAnnouncementDialog) {
        val chat = state.chat
        if (chat != null) {
            var text by remember(chat.announcement) { mutableStateOf(chat.announcement ?: "") }
            AlertDialog(
                onDismissRequest = { showAnnouncementDialog = false },
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text("Announcement", color = colors.textPrimary) },
                text = {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it.take(500) },
                        placeholder = { Text("Write an announcement for members") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        showAnnouncementDialog = false
                        viewModel.updateAnnouncement(text)
                    }) { Text("Save", color = colors.brandPrimary, fontWeight = FontWeight.SemiBold) }
                },
                dismissButton = {
                    TextButton(onClick = { showAnnouncementDialog = false }) { Text("Cancel", color = colors.textSecondary) }
                },
            )
        }
    }

    if (showAddMembers) {
        AddMembersDialog(
            candidates = state.nonMembers,
            onDismiss = { showAddMembers = false },
            onAdd = { ids ->
                showAddMembers = false
                viewModel.addParticipants(ids)
            },
        )
    }

    memberAction?.let { member ->
        val chat = state.chat
        if (chat != null) {
            val isGroupAdmin = chat.adminIds.contains(member.id)
            val isCreator = member.id == chat.createdBy
            val options = buildList {
                if (member.id != state.myId) add(SheetOption(label = "View profile", icon = Icons.Outlined.PersonAdd))
                if (state.isAdmin && member.id != state.myId && !isCreator) {
                    if (isGroupAdmin) add(SheetOption(label = "Dismiss as admin"))
                    else add(SheetOption(label = "Promote to admin"))
                    add(SheetOption(label = "Remove from group", destructive = true))
                }
                if (member.id != state.myId) {
                    add(SheetOption(label = "Report member", icon = Icons.Outlined.Report, destructive = true))
                }
            }
            if (options.isEmpty()) {
                memberAction = null
                onOpenUser(member.id)
            } else {
                OptionSheet(
                    title = member.fullName,
                    options = options,
                    onDismiss = { memberAction = null },
                    onSelect = { index ->
                        val label = options[index].label
                        memberAction = null
                        when (label) {
                            "View profile" -> onOpenUser(member.id)
                            "Promote to admin" -> viewModel.setAdmin(member.id, true)
                            "Dismiss as admin" -> viewModel.setAdmin(member.id, false)
                            "Remove from group" -> viewModel.removeParticipant(member.id)
                            "Report member" -> reportTarget = member
                        }
                    },
                )
            }
        }
    }

    reportTarget?.let { user ->
        AlertDialog(
            onDismissRequest = { reportTarget = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Report ${user.fullName}?", color = colors.textPrimary) },
            text = { Text("Send a report to the CHATC moderation team about this member's behaviour in the group.", color = colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    reportTarget = null
                    viewModel.report("Reported group member ${user.username}")
                }) { Text("Report", color = colors.danger, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { reportTarget = null }) { Text("Cancel", color = colors.textSecondary) }
            },
        )
    }

    if (showReportGroupConfirm) {
        AlertDialog(
            onDismissRequest = { showReportGroupConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Report group?", color = colors.textPrimary) },
            text = { Text("Send a report about this group to the CHATC moderation team.", color = colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showReportGroupConfirm = false
                    viewModel.report("Group reported by user")
                }) { Text("Report", color = colors.danger, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showReportGroupConfirm = false }) { Text("Cancel", color = colors.textSecondary) }
            },
        )
    }

    if (showLeaveConfirm) {
        ConfirmDialog(
            title = "Leave group?",
            message = "You will stop receiving messages from this group.",
            confirmLabel = "Leave",
            destructive = true,
            onConfirm = {
                showLeaveConfirm = false
                viewModel.leaveGroup()
            },
            onDismiss = { showLeaveConfirm = false },
        )
    }

    if (showDeleteConfirm) {
        ConfirmDialog(
            title = "Delete group?",
            message = "This deletes the group and all its messages for everyone. This cannot be undone.",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deleteGroup()
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}

@Composable
private fun EditGroupDialog(
    initialName: String,
    initialDescription: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String?) -> Unit,
) {
    val colors = ChatcTheme.colors
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }
    var photoUri by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoUri = uri.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Edit group info", color = colors.textPrimary) },
        text = {
            Column {
                ChatcOutlinedButton(
                    text = if (photoUri == null) "Change photo" else "Photo selected",
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = { Text("Group name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(200) },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name, description, photoUri) },
                enabled = name.trim().length >= 2,
            ) { Text("Save", color = colors.brandPrimary, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) }
        },
    )
}

@Composable
private fun AddMembersDialog(
    candidates: List<User>,
    onDismiss: () -> Unit,
    onAdd: (List<String>) -> Unit,
) {
    val colors = ChatcTheme.colors
    var selected by remember { mutableStateOf(setOf<String>()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Add members", color = colors.textPrimary) },
        text = {
            if (candidates.isEmpty()) {
                Text("All available users are already in this group.", color = colors.textSecondary)
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                    items(candidates, key = { it.id }) { user ->
                        val isSelected = user.id in selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) colors.brandPrimary.copy(alpha = 0.15f) else Color.Transparent)
                                .clickable {
                                    selected = if (isSelected) selected - user.id else selected + user.id
                                }
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ChatcAvatar(name = user.fullName, photoUrl = user.photoUrl, size = 36.dp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(user.fullName, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                Text("@${user.username}", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onAdd(selected.toList()) },
                enabled = selected.isNotEmpty(),
            ) { Text("Add (${selected.size})", color = colors.brandPrimary, fontWeight = FontWeight.SemiBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) }
        },
    )
}
