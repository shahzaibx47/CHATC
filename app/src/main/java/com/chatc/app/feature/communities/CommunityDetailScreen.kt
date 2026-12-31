package com.chatc.app.feature.communities

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExitToApp
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.chatc.app.core.designsystem.components.ChatcAvatar
import com.chatc.app.core.designsystem.components.ChatcOutlinedButton
import com.chatc.app.core.designsystem.components.ChatcTopBar
import com.chatc.app.core.designsystem.components.ConfirmDialog
import com.chatc.app.core.designsystem.components.LoadingState
import com.chatc.app.core.designsystem.components.OptionSheet
import com.chatc.app.core.designsystem.components.Pill
import com.chatc.app.core.designsystem.components.SectionHeader
import com.chatc.app.core.designsystem.components.SettingRow
import com.chatc.app.core.designsystem.components.SheetOption
import com.chatc.app.core.designsystem.theme.ChatcTheme
import com.chatc.app.domain.model.Chat
import com.chatc.app.domain.model.ChatType
import com.chatc.app.domain.model.Community
import com.chatc.app.domain.model.User
import com.chatc.app.domain.repository.AuthRepository
import com.chatc.app.domain.repository.ChatRepository
import com.chatc.app.domain.repository.CommunityRepository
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

data class CommunityDetailUiState(
    val loading: Boolean = true,
    val community: Community? = null,
    val members: List<User> = emptyList(),
    val nonMembers: List<User> = emptyList(),
    val groups: List<Chat> = emptyList(),
    val availableGroups: List<Chat> = emptyList(),
    val myId: String = "",
    val isAdmin: Boolean = false,
)

@HiltViewModel
class CommunityDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val communityRepository: CommunityRepository,
    private val chatRepository: ChatRepository,
    userRepository: UserRepository,
    authRepository: AuthRepository,
) : ViewModel() {

    val communityId: String = savedStateHandle.get<String>("communityId") ?: ""

    private val _events = Channel<String>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()
    private val _inviteCodes = Channel<String>(Channel.BUFFERED)
    val inviteCodes = _inviteCodes.receiveAsFlow()
    private val _finished = Channel<Unit>(Channel.BUFFERED)
    val finished = _finished.receiveAsFlow()

    val uiState: StateFlow<CommunityDetailUiState> = combine(
        communityRepository.observeCommunity(communityId),
        userRepository.observeAllUsers(),
        chatRepository.observeChats(false),
        authRepository.sessionState.map { (it as? SessionState.Authenticated)?.userId ?: "" },
    ) { community, users, chats, myId ->
        val usersById = users.associateBy { it.id }
        val groupIds = community?.groupIds ?: emptyList()
        val memberIds = community?.memberIds ?: emptyList()
        val allGroups = chats.filter { it.type == ChatType.GROUP }
        CommunityDetailUiState(
            loading = false,
            community = community,
            members = memberIds.mapNotNull { usersById[it] ?: User(id = it, fullName = "CHATC user", username = it) },
            nonMembers = users.filter { it.id !in memberIds },
            groups = allGroups.filter { it.id in groupIds },
            availableGroups = allGroups.filter { it.id !in groupIds },
            myId = myId,
            isAdmin = community?.isAdmin(myId) == true,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CommunityDetailUiState())

    fun addGroup(chatId: String) = launch {
        communityRepository.addGroup(communityId, chatId).onSuccess { _events.send("Group added to community") }
    }

    fun removeGroup(chatId: String) = launch {
        communityRepository.removeGroup(communityId, chatId).onSuccess { _events.send("Group removed") }
    }

    fun createAnnouncementGroup() {
        viewModelScope.launch {
            communityRepository.createAnnouncementGroup(communityId)
                .onSuccess { _events.send("Announcement channel created") }
                .onFailure { _events.send(it.message ?: "Could not create announcement channel") }
        }
    }

    fun addMembers(ids: List<String>) = launch {
        communityRepository.addMembers(communityId, ids).onSuccess { _events.send("Members added") }
    }

    fun removeMember(userId: String) = launch {
        communityRepository.removeMember(communityId, userId).onSuccess { _events.send("Member removed") }
    }

    fun setAdmin(userId: String, isAdmin: Boolean) = launch {
        communityRepository.setAdmin(communityId, userId, isAdmin)
            .onSuccess { _events.send(if (isAdmin) "Promoted to admin" else "Admin removed") }
    }

    fun leave() = launch {
        communityRepository.leaveCommunity(communityId).onSuccess { _finished.send(Unit) }
    }

    fun createInvite() {
        viewModelScope.launch {
            communityRepository.createInviteCode(communityId)
                .onSuccess { _inviteCodes.send(it) }
                .onFailure { _events.send(it.message ?: "Could not create invite code") }
        }
    }

    private fun launch(block: suspend () -> Result<*>) {
        viewModelScope.launch {
            runCatching { block() }.onFailure { _events.send(it.message ?: "Action failed") }
        }
    }
}

@Composable
fun CommunityDetailScreen(
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenUser: (String) -> Unit,
    viewModel: CommunityDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = ChatcTheme.colors
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showAddGroup by remember { mutableStateOf(false) }
    var showAddMembers by remember { mutableStateOf(false) }
    var memberAction by remember { mutableStateOf<User?>(null) }
    var showLeaveConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.events.collect { snackbarHostState.showSnackbar(it) } }
    LaunchedEffect(Unit) {
        viewModel.inviteCodes.collect { code ->
            clipboard.setText(AnnotatedString(code))
            snackbarHostState.showSnackbar("Invite code $code copied to clipboard")
        }
    }
    LaunchedEffect(Unit) { viewModel.finished.collect { onBack() } }

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { ChatcTopBar(title = "Community", onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        val community = state.community
        if (state.loading) {
            LoadingState(modifier = Modifier.padding(padding))
        } else if (community == null) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Community not found", color = colors.textSecondary)
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        ChatcAvatar(name = community.name, photoUrl = community.photoUrl, size = 92.dp)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = community.name,
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center,
                        )
                        if (community.description.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = community.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Pill(text = "${community.memberIds.size} members")
                            Pill(text = "${community.groupIds.size} groups")
                            Pill(text = if (state.isAdmin) "Admin" else "Member")
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Invite via code",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        ChatcOutlinedButton(
                            text = community.inviteCode ?: "Generate code",
                            icon = Icons.Outlined.Link,
                            onClick = {
                                if (community.inviteCode != null) {
                                    clipboard.setText(AnnotatedString(community.inviteCode))
                                    scope.launch { snackbarHostState.showSnackbar("Invite code copied: ${community.inviteCode}") }
                                    runCatching {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, "Join my CHATC community \"${community.name}\". Invite code: ${community.inviteCode}")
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
                    SectionHeader(title = "Announcement channel")
                    val announcementId = community.announcementGroupId
                    if (announcementId != null) {
                        SettingRow(
                            icon = Icons.Outlined.Campaign,
                            title = "Open announcement group",
                            subtitle = "Official updates from admins",
                            onClick = { onOpenChat(announcementId) },
                        )
                    } else if (state.isAdmin) {
                        SettingRow(
                            icon = Icons.Outlined.Campaign,
                            title = "Create announcement group",
                            subtitle = "Admins can post, members can read",
                            onClick = viewModel::createAnnouncementGroup,
                        )
                    } else {
                        SettingRow(
                            icon = Icons.Outlined.Campaign,
                            title = "No announcement channel yet",
                            subtitle = "An admin can create one",
                            onClick = null,
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SectionHeader(title = "Groups (${state.groups.size})", modifier = Modifier.weight(1f))
                        if (state.isAdmin) {
                            TextButton(onClick = { showAddGroup = true }) {
                                Text("Add group", color = colors.brandPrimary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                if (state.groups.isEmpty()) {
                    item {
                        Text(
                            text = "No groups in this community yet. Create a group from Chats → New group, then add it here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                } else {
                    items(state.groups, key = { it.id }) { group ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenChat(group.id) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ChatcAvatar(name = group.title ?: "Group", photoUrl = group.photoUrl, size = 42.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = group.title ?: "Group",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${group.participantIds.size} members",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                )
                            }
                            if (state.isAdmin) {
                                IconButton(onClick = { viewModel.removeGroup(group.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove group", tint = colors.danger)
                                }
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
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
                    val memberIsAdmin = community.adminIds.contains(member.id)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = member.id != state.myId) { memberAction = member }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ChatcAvatar(name = member.fullName, photoUrl = member.photoUrl, size = 42.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (member.id == state.myId) "${member.fullName} (You)" else member.fullName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textPrimary,
                                )
                                if (memberIsAdmin) {
                                    Spacer(Modifier.width(6.dp))
                                    Pill(text = "Admin")
                                }
                            }
                            Text("@${member.username}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(12.dp))
                    SettingRow(
                        icon = Icons.Outlined.ExitToApp,
                        title = "Leave community",
                        titleColor = colors.danger,
                        iconTint = colors.danger,
                        onClick = { showLeaveConfirm = true },
                    )
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    if (showAddGroup) {
        val available = state.availableGroups
        AlertDialog(
            onDismissRequest = { showAddGroup = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Add a group", color = colors.textPrimary) },
            text = {
                if (available.isEmpty()) {
                    Text(
                        text = "No groups available. Create a group first (Chats → New group), then add it here.",
                        color = colors.textSecondary,
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                        items(available, key = { it.id }) { group ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showAddGroup = false
                                        viewModel.addGroup(group.id)
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ChatcAvatar(name = group.title ?: "Group", photoUrl = group.photoUrl, size = 36.dp)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(group.title ?: "Group", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                    Text("${group.participantIds.size} members", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showAddGroup = false }) { Text("Close", color = colors.textSecondary) } },
        )
    }

    if (showAddMembers) {
        var selected by remember { mutableStateOf(setOf<String>()) }
        val candidates = state.nonMembers
        AlertDialog(
            onDismissRequest = { showAddMembers = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Add members", color = colors.textPrimary) },
            text = {
                if (candidates.isEmpty()) {
                    Text("All CHATC users are already members.", color = colors.textSecondary)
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
                    onClick = {
                        showAddMembers = false
                        viewModel.addMembers(selected.toList())
                    },
                    enabled = selected.isNotEmpty(),
                ) { Text("Add (${selected.size})", color = colors.brandPrimary, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { showAddMembers = false }) { Text("Cancel", color = colors.textSecondary) } },
        )
    }

    memberAction?.let { member ->
        val community = state.community
        if (community != null) {
            val memberIsAdmin = community.adminIds.contains(member.id)
            val options = buildList {
                add(SheetOption(label = "View profile"))
                if (state.isAdmin) {
                    if (memberIsAdmin) add(SheetOption(label = "Dismiss as admin"))
                    else add(SheetOption(label = "Promote to admin"))
                    add(SheetOption(label = "Remove from community", destructive = true))
                }
            }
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
                        "Remove from community" -> viewModel.removeMember(member.id)
                    }
                },
            )
        }
    }

    if (showLeaveConfirm) {
        ConfirmDialog(
            title = "Leave community?",
            message = "You will be removed from this community's member list. Your groups stay in your chats.",
            confirmLabel = "Leave",
            destructive = true,
            onConfirm = {
                showLeaveConfirm = false
                viewModel.leave()
            },
            onDismiss = { showLeaveConfirm = false },
        )
    }
}
