package com.chatc.app.feature.groups

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.SubcomposeAsyncImage
import com.chatc.app.core.designsystem.components.ChatcAvatar
import com.chatc.app.core.designsystem.components.ChatcPrimaryButton
import com.chatc.app.core.designsystem.components.ChatcTextField
import com.chatc.app.core.designsystem.components.ChatcTopBar
import com.chatc.app.core.designsystem.components.EmptyState
import com.chatc.app.core.designsystem.components.ListSkeleton
import com.chatc.app.core.designsystem.components.Pill
import com.chatc.app.core.designsystem.theme.ChatcTheme
import com.chatc.app.domain.model.User
import com.chatc.app.domain.repository.ChatRepository
import com.chatc.app.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NewGroupUiState(
    val loading: Boolean = true,
    val users: List<User> = emptyList(),
    val selectedIds: Set<String> = emptySet(),
    val creating: Boolean = false,
)

@HiltViewModel
class NewGroupViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val userRepository: UserRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NewGroupUiState())
    val uiState: StateFlow<NewGroupUiState> = _uiState.asStateFlow()

    private val _errors = Channel<String>(Channel.BUFFERED)
    val errors = _errors.receiveAsFlow()
    private val _created = Channel<String>(Channel.BUFFERED)
    val created = _created.receiveAsFlow()

    init {
        viewModelScope.launch {
            val users = runCatching { userRepository.getAllUsersExceptMe() }.getOrDefault(emptyList())
            _uiState.value = _uiState.value.copy(loading = false, users = users)
        }
    }

    fun toggle(userId: String) {
        val current = _uiState.value.selectedIds
        _uiState.value = _uiState.value.copy(
            selectedIds = if (current.contains(userId)) current - userId else current + userId,
        )
    }

    fun create(name: String, description: String, photoUri: String?) {
        if (_uiState.value.creating) return
        val selected = _uiState.value.selectedIds.toList()
        if (name.trim().length < 2) {
            viewModelScope.launch { _errors.send("Enter a group name (at least 2 characters)") }
            return
        }
        if (selected.isEmpty()) {
            viewModelScope.launch { _errors.send("Select at least one participant") }
            return
        }
        _uiState.value = _uiState.value.copy(creating = true)
        viewModelScope.launch {
            chatRepository.createGroup(name, description, selected, photoUri)
                .onSuccess { chatId ->
                    _uiState.value = _uiState.value.copy(creating = false)
                    _created.send(chatId)
                }
                .onFailure {
                    _uiState.value = _uiState.value.copy(creating = false)
                    _errors.send(it.message ?: "Could not create group")
                }
        }
    }
}

@Composable
fun NewGroupScreen(
    onBack: () -> Unit,
    onCreated: (String) -> Unit,
    viewModel: NewGroupViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = ChatcTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoUri = uri.toString()
    }

    LaunchedEffect(Unit) {
        viewModel.errors.collect { snackbarHostState.showSnackbar(it) }
    }
    LaunchedEffect(Unit) {
        viewModel.created.collect { chatId -> onCreated(chatId) }
    }

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { ChatcTopBar(title = "New group", onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Box(contentAlignment = Alignment.BottomEnd, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceElevated)
                            .border(1.dp, colors.outline, CircleShape)
                            .clickable {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (photoUri != null) {
                            SubcomposeAsyncImage(
                                model = photoUri,
                                contentDescription = "Group photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                                error = {
                                    Icon(Icons.Outlined.Groups, contentDescription = "Group photo", tint = colors.textSecondary, modifier = Modifier.size(40.dp))
                                },
                            )
                        } else {
                            Icon(Icons.Outlined.Groups, contentDescription = "Group photo", tint = colors.textSecondary, modifier = Modifier.size(40.dp))
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(colors.brandPrimary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Outlined.CameraAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(Modifier.height(12.dp))
                ChatcTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = "Group name",
                    placeholder = "e.g. Weekend Trip",
                )
                Spacer(Modifier.height(8.dp))
                ChatcTextField(
                    value = description,
                    onValueChange = { description = it.take(200) },
                    label = "Description (optional)",
                    placeholder = "What is this group about?",
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Participants",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                Pill(text = "${state.selectedIds.size} selected")
            }

            when {
                state.loading -> ListSkeleton(rows = 5)
                state.users.isEmpty() -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState(
                        icon = Icons.Outlined.Groups,
                        title = "No people to add",
                        message = "Invite friends to CHATC first, then create a group with them.",
                    )
                }
                else -> LazyColumn(modifier = Modifier.weight(1f)) {
                    items(state.users, key = { it.id }) { user ->
                        val selected = user.id in state.selectedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.toggle(user.id) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ChatcAvatar(name = user.fullName, photoUrl = user.photoUrl, size = 44.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(user.fullName, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                                Text("@${user.username}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) colors.brandPrimary else Color.Transparent)
                                    .border(1.5.dp, if (selected) colors.brandPrimary else colors.outline, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(Icons.Filled.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }
            }

            Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                ChatcPrimaryButton(
                    text = "Create group",
                    onClick = { viewModel.create(name, description, photoUri) },
                    enabled = name.trim().length >= 2 && state.selectedIds.isNotEmpty(),
                    loading = state.creating,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
