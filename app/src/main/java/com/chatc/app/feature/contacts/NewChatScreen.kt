package com.chatc.app.feature.contacts

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.chatc.app.core.common.Constants
import com.chatc.app.core.designsystem.components.ChatcAvatar
import com.chatc.app.core.designsystem.components.ChatcIconButton
import com.chatc.app.core.designsystem.components.ChatcSearchField
import com.chatc.app.core.designsystem.components.EmptyState
import com.chatc.app.core.designsystem.components.LoadingState
import com.chatc.app.core.designsystem.components.Pill
import com.chatc.app.core.designsystem.theme.ChatcTheme
import com.chatc.app.domain.model.Contact
import com.chatc.app.domain.model.User
import com.chatc.app.domain.repository.AuthRepository
import com.chatc.app.domain.repository.ChatRepository
import com.chatc.app.domain.repository.ContactRepository
import com.chatc.app.domain.repository.SessionState
import com.chatc.app.domain.repository.UserRepository
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NewChatUiState(
    val myUser: User? = null,
    val contacts: List<Contact> = emptyList(),
    val discover: List<User> = emptyList(),
    val query: String = "",
    val searching: Boolean = false,
    val loading: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class NewChatViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val contactRepository: ContactRepository,
    private val userRepository: UserRepository,
    authRepository: AuthRepository,
) : ViewModel() {

    private val query = MutableStateFlow("")
    val queryState: StateFlow<String> = query

    private val contactsFlow = contactRepository.observeContacts()
    private val meFlow = userRepository.observeCurrentUser()

    private val discoverFlow = combine(query, authRepository.sessionState) { q, session ->
        q to ((session as? SessionState.Authenticated)?.userId)
    }.flatMapLatest { (q, _) ->
        flow {
            emit(emptyList<User>())
            val result = runCatching {
                if (q.trim().length >= 2) userRepository.searchUsers(q.trim()) else userRepository.getAllUsersExceptMe()
            }.getOrDefault(emptyList())
            emit(result)
        }
    }

    val uiState: StateFlow<NewChatUiState> = combine(
        meFlow,
        contactsFlow,
        discoverFlow,
        query,
    ) { me, contacts, discover, q ->
        NewChatUiState(
            myUser = me,
            contacts = contacts,
            discover = discover,
            query = q,
            loading = false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NewChatUiState())

    private val _events = Channel<String>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()
    private val _openedChat = Channel<String>(Channel.BUFFERED)
    val openedChat = _openedChat.receiveAsFlow()

    fun setQuery(value: String) {
        query.value = value
    }

    fun startChat(userId: String) {
        viewModelScope.launch {
            chatRepository.createOrGetDirectChat(userId)
                .onSuccess { _openedChat.send(it) }
                .onFailure { _events.send(it.message ?: "Could not start chat") }
        }
    }

    fun addContact(userId: String) {
        viewModelScope.launch {
            contactRepository.addContact(userId)
                .onSuccess { _events.send("Added to contacts") }
                .onFailure { _events.send(it.message ?: "Could not add contact") }
        }
    }

    fun joinWithCode(code: String) {
        val clean = code.trim().uppercase()
        if (clean.length < 4) {
            viewModelScope.launch { _events.send("Enter a valid invite code") }
            return
        }
        viewModelScope.launch {
            chatRepository.joinByInviteCode(clean)
                .onSuccess { _openedChat.send(it) }
                .onFailure { _events.send(it.message ?: "Invalid invite code") }
        }
    }
}

@Composable
fun NewChatScreen(
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenUser: (String) -> Unit,
    viewModel: NewChatViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val query by viewModel.queryState.collectAsStateWithLifecycle()
    val colors = ChatcTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }

    var tab by remember { mutableIntStateOf(0) }
    var showJoinDialog by remember { mutableStateOf(false) }
    var showQr by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }
    LaunchedEffect(Unit) {
        viewModel.openedChat.collect { chatId -> onOpenChat(chatId) }
    }

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(modifier = Modifier.background(colors.background).statusBarsPadding()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ChatcIconButton(
                        icon = Icons.Filled.Close,
                        contentDescription = "Close",
                        onClick = onBack,
                    )
                    Text(
                        text = "New chat",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    ChatcIconButton(
                        icon = Icons.Filled.QrCode2,
                        contentDescription = "My QR code",
                        onClick = { showQr = true },
                    )
                    ChatcIconButton(
                        icon = Icons.Filled.Add,
                        contentDescription = "Join with invite code",
                        onClick = { showJoinDialog = true },
                    )
                }
                ChatcSearchField(
                    value = query,
                    onValueChange = { viewModel.setQuery(it); if (tab == 0) tab = 1 },
                    placeholder = "Search name, @username or email",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
                Spacer(Modifier.height(8.dp))
                TabRow(
                    selectedTabIndex = tab,
                    containerColor = colors.background,
                    contentColor = colors.brandPrimary,
                    indicator = { positions ->
                        if (positions.isNotEmpty()) {
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(positions[tab]),
                                color = colors.brandPrimary,
                            )
                        }
                    },
                ) {
                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Contacts") })
                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Discover") })
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        val contentModifier = Modifier.fillMaxSize().padding(padding)
        if (state.loading) {
            LoadingState(modifier = contentModifier)
        } else if (tab == 0) {
            val contactIds = state.contacts.map { it.userId }.toSet()
            if (state.contacts.isEmpty()) {
                Box(modifier = contentModifier, contentAlignment = Alignment.Center) {
                    EmptyState(
                        icon = Icons.Outlined.PersonAdd,
                        title = "No contacts yet",
                        message = "Find people on the Discover tab or share your QR code to get started.",
                        actionLabel = "Discover people",
                        onAction = { tab = 1 },
                    )
                }
            } else {
                LazyColumn(modifier = contentModifier) {
                    items(state.contacts, key = { it.userId }) { contact ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.startChat(contact.userId) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ChatcAvatar(name = contact.name, photoUrl = contact.photoUrl, size = 48.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(contact.name, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                                Text(
                                    text = "@${contact.username}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                )
                            }
                            Text(
                                text = "Message",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.brandPrimary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    item {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Tap a contact to open a chat.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            }
        } else {
            if (state.discover.isEmpty()) {
                Box(modifier = contentModifier, contentAlignment = Alignment.Center) {
                    EmptyState(
                        icon = Icons.Outlined.PersonSearch,
                        title = if (query.isBlank()) "No other users yet" else "No users found",
                        message = if (query.isBlank()) "Invite friends to CHATC so they show up here."
                        else "Try a different name, @username or email. Minimum 2 characters.",
                    )
                }
            } else {
                val contactIds = remember(state.contacts) { state.contacts.map { it.userId }.toSet() }
                LazyColumn(modifier = contentModifier) {
                    item {
                        Text(
                            text = if (query.isBlank()) "All CHATC users" else "Search results",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                    items(state.discover, key = { it.id }) { user ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenUser(user.id) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ChatcAvatar(
                                name = user.fullName,
                                photoUrl = user.photoUrl,
                                size = 48.dp,
                                showOnline = true,
                                isOnline = user.isOnline,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(user.fullName, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                                    if (user.id in contactIds) {
                                        Spacer(Modifier.width(6.dp))
                                        Pill(text = "Contact")
                                    }
                                }
                                Text("@${user.username}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                            if (user.id !in contactIds) {
                                ChatcIconButton(
                                    icon = Icons.Outlined.PersonAdd,
                                    contentDescription = "Add contact",
                                    tint = colors.brandPrimary,
                                    onClick = { viewModel.addContact(user.id) },
                                )
                            }
                            TextButton(onClick = { viewModel.startChat(user.id) }) {
                                Text("Message", color = colors.brandPrimary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showJoinDialog) {
        var code by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showJoinDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Join with invite code", color = colors.textPrimary) },
            text = {
                Column {
                    Text(
                        text = "Enter a group or community invite code shared with you.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    androidx.compose.material3.OutlinedTextField(
                        value = code,
                        onValueChange = { code = it.uppercase().take(16) },
                        singleLine = true,
                        placeholder = { Text("e.g. CHATC2024") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showJoinDialog = false
                        viewModel.joinWithCode(code)
                    },
                    enabled = code.trim().length >= 4,
                ) { Text("Join", color = colors.brandPrimary, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { showJoinDialog = false }) { Text("Cancel", color = colors.textSecondary) }
            },
        )
    }

    if (showQr) {
        QrCodeDialog(
            user = state.myUser,
            onDismiss = { showQr = false },
        )
    }
}

@Composable
fun QrCodeDialog(
    user: User?,
    onDismiss: () -> Unit,
) {
    val colors = ChatcTheme.colors
    val payload = "${Constants.QR_PREFIX}${user?.username ?: ""}"
    val qr = remember(payload) { generateQrBitmap(payload) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("My QR code", color = colors.textPrimary) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (qr != null) {
                    Image(
                        bitmap = qr,
                        contentDescription = "QR code for @${user?.username ?: ""}",
                        modifier = Modifier
                            .size(220.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .padding(8.dp),
                    )
                } else {
                    Text("Could not generate QR code", color = colors.textSecondary)
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = user?.fullName ?: "CHATC user",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = "@${user?.username ?: ""}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.brandPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Ask a friend to scan this code to add you on CHATC.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done", color = colors.brandPrimary, fontWeight = FontWeight.SemiBold) }
        },
    )
}

fun generateQrBitmap(text: String, size: Int = 512): androidx.compose.ui.graphics.ImageBitmap? {
    return runCatching {
        val hints = mapOf(EncodeHintType.MARGIN to 1)
        val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints)
        val width = matrix.width
        val height = matrix.height
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            val offset = y * width
            for (x in 0 until width) {
                pixels[offset + x] = if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
            }
        }
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        bitmap.asImageBitmap()
    }.getOrNull()
}
