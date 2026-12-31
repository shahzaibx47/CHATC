package com.chatc.app.feature.communities

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.compose.SubcomposeAsyncImage
import com.chatc.app.core.designsystem.components.ChatcPrimaryButton
import com.chatc.app.core.designsystem.components.ChatcTextField
import com.chatc.app.core.designsystem.components.ChatcTopBar
import com.chatc.app.core.designsystem.theme.ChatcTheme
import com.chatc.app.domain.repository.CommunityRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NewCommunityViewModel @Inject constructor(
    private val communityRepository: CommunityRepository,
) : ViewModel() {
    private val _created = Channel<String>(Channel.BUFFERED)
    val created = _created.receiveAsFlow()
    private val _errors = Channel<String>(Channel.BUFFERED)
    val errors = _errors.receiveAsFlow()

    var creating by mutableStateOf(false)
        private set

    fun create(name: String, description: String, photoUri: String?) {
        if (creating) return
        if (name.trim().length < 2) {
            viewModelScope.launch { _errors.send("Enter a community name (at least 2 characters)") }
            return
        }
        creating = true
        viewModelScope.launch {
            communityRepository.createCommunity(name, description, photoUri)
                .onSuccess {
                    creating = false
                    _created.send(it)
                }
                .onFailure {
                    creating = false
                    _errors.send(it.message ?: "Could not create community")
                }
        }
    }
}

@Composable
fun NewCommunityScreen(
    onBack: () -> Unit,
    onCreated: (String) -> Unit,
    viewModel: NewCommunityViewModel = hiltViewModel(),
) {
    val colors = ChatcTheme.colors
    val snackbarHostState = remember { SnackbarHostState() }
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photoUri = uri.toString()
    }

    LaunchedEffect(Unit) { viewModel.errors.collect { snackbarHostState.showSnackbar(it) } }
    LaunchedEffect(Unit) { viewModel.created.collect { onCreated(it) } }

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { ChatcTopBar(title = "New community", onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Box(modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.outline, CircleShape)
                        .clickable {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (photoUri != null) {
                        SubcomposeAsyncImage(
                            model = photoUri,
                            contentDescription = "Community photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            error = {
                                Icon(Icons.Outlined.Groups, contentDescription = "Community photo", tint = colors.textSecondary, modifier = Modifier.size(42.dp))
                            },
                        )
                    } else {
                        Icon(Icons.Outlined.Groups, contentDescription = "Community photo", tint = colors.textSecondary, modifier = Modifier.size(42.dp))
                    }
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(colors.brandPrimary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
            Spacer(Modifier.height(20.dp))
            ChatcTextField(
                value = name,
                onValueChange = { name = it.take(60) },
                label = "Community name",
                placeholder = "e.g. Design Club",
            )
            Spacer(Modifier.height(10.dp))
            ChatcTextField(
                value = description,
                onValueChange = { description = it.take(300) },
                label = "Description (optional)",
                placeholder = "What is this community about?",
                singleLine = false,
                minLines = 3,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Communities let you group multiple chats together, add an announcement channel and manage members and admins.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
            Spacer(Modifier.weight(1f))
            ChatcPrimaryButton(
                text = "Create community",
                onClick = { viewModel.create(name, description, photoUri) },
                enabled = name.trim().length >= 2 && !viewModel.creating,
                loading = viewModel.creating,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
