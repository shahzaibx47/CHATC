package com.chatc.app.feature.updates

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil.compose.SubcomposeAsyncImage
import com.chatc.app.core.designsystem.components.ChatcOutlinedButton
import com.chatc.app.core.designsystem.components.ChatcPrimaryButton
import com.chatc.app.core.designsystem.components.ChatcTextField
import com.chatc.app.core.designsystem.components.ChatcTopBar
import com.chatc.app.core.designsystem.components.InfoBanner
import com.chatc.app.core.designsystem.components.Pill
import com.chatc.app.core.designsystem.theme.ChatcTheme
import com.chatc.app.domain.model.UpdateType
import com.chatc.app.domain.repository.UpdateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

private val UPDATE_BG_COLORS = listOf(
    "#5145D9",
    "#8B5CF6",
    "#0EA5E9",
    "#10B981",
    "#F59E0B",
    "#EF4444",
    "#EC4899",
    "#1E293B",
)

data class NewUpdateUiState(
    val mode: UpdateType = UpdateType.TEXT,
    val text: String = "",
    val caption: String = "",
    val mediaUri: String? = null,
    val backgroundColor: String = UPDATE_BG_COLORS.first(),
    val saving: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class NewUpdateViewModel @Inject constructor(
    private val updateRepository: UpdateRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(NewUpdateUiState())
    val state: StateFlow<NewUpdateUiState> = _state.asStateFlow()

    fun setMode(mode: UpdateType) {
        _state.value = _state.value.copy(mode = mode, error = null)
    }

    fun setText(value: String) {
        _state.value = _state.value.copy(text = value, error = null)
    }

    fun setCaption(value: String) {
        _state.value = _state.value.copy(caption = value, error = null)
    }

    fun setMediaUri(uri: String?) {
        _state.value = _state.value.copy(mediaUri = uri, error = null)
    }

    fun setBackground(color: String) {
        _state.value = _state.value.copy(backgroundColor = color)
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }

    fun submit(onDone: () -> Unit) {
        val s = _state.value
        if (s.saving) return
        when (s.mode) {
            UpdateType.TEXT -> {
                if (s.text.isBlank()) {
                    _state.value = s.copy(error = "Write something to share")
                    return
                }
                _state.value = s.copy(saving = true, error = null)
                viewModelScope.launch {
                    val result = updateRepository.createTextUpdate(s.text.trim(), s.backgroundColor)
                    result.fold(
                        onSuccess = {
                            _state.value = _state.value.copy(saving = false)
                            onDone()
                        },
                        onFailure = { e ->
                            _state.value = _state.value.copy(
                                saving = false,
                                error = e.message ?: "Could not post update",
                            )
                        },
                    )
                }
            }
            UpdateType.IMAGE, UpdateType.VIDEO -> {
                val uri = s.mediaUri
                if (uri == null) {
                    _state.value = s.copy(error = "Pick a ${if (s.mode == UpdateType.IMAGE) "photo" else "video"} first")
                    return
                }
                _state.value = s.copy(saving = true, error = null)
                viewModelScope.launch {
                    val result = updateRepository.createMediaUpdate(uri, s.mode, s.caption.trim())
                    result.fold(
                        onSuccess = {
                            _state.value = _state.value.copy(saving = false)
                            onDone()
                        },
                        onFailure = { e ->
                            _state.value = _state.value.copy(
                                saving = false,
                                error = e.message ?: "Could not post update",
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun NewUpdateScreen(
    onBack: () -> Unit,
    onPosted: () -> Unit,
    viewModel: NewUpdateViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = ChatcTheme.colors

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.setMediaUri(uri.toString())
    }

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ChatcTopBar(
                title = "New update",
                subtitle = "Visible for 24 hours",
                onBack = onBack,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ModeChip(
                    label = "Text",
                    selected = state.mode == UpdateType.TEXT,
                    onClick = { viewModel.setMode(UpdateType.TEXT) },
                )
                ModeChip(
                    label = "Photo",
                    selected = state.mode == UpdateType.IMAGE,
                    onClick = { viewModel.setMode(UpdateType.IMAGE) },
                )
                ModeChip(
                    label = "Video",
                    selected = state.mode == UpdateType.VIDEO,
                    onClick = { viewModel.setMode(UpdateType.VIDEO) },
                )
            }

            Spacer(Modifier.height(16.dp))

            when (state.mode) {
                UpdateType.TEXT -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        parseColor(state.backgroundColor),
                                        parseColor(state.backgroundColor).copy(alpha = 0.75f),
                                    ),
                                ),
                            )
                            .padding(16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = state.text.ifBlank { "Type your status..." },
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    ChatcTextField(
                        value = state.text,
                        onValueChange = viewModel::setText,
                        modifier = Modifier.fillMaxWidth(),
                        label = "Status text",
                        placeholder = "What's on your mind?",
                        singleLine = false,
                        minLines = 2,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Background",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textSecondary,
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(UPDATE_BG_COLORS) { hex ->
                            val selected = state.backgroundColor == hex
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(parseColor(hex))
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) colors.textPrimary else colors.outline,
                                        shape = CircleShape,
                                    )
                                    .clickable { viewModel.setBackground(hex) },
                            )
                        }
                    }
                }
                UpdateType.IMAGE, UpdateType.VIDEO -> {
                    val isVideo = state.mode == UpdateType.VIDEO
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(colors.surface),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (state.mediaUri != null) {
                            SubcomposeAsyncImage(
                                model = state.mediaUri,
                                contentDescription = if (isVideo) "Selected video" else "Selected photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                                error = {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            imageVector = if (isVideo) Icons.Filled.Videocam else Icons.Filled.Image,
                                            contentDescription = null,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(40.dp),
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = "Unable to load media",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textSecondary,
                                        )
                                    }
                                },
                            )
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = if (isVideo) Icons.Filled.Videocam else Icons.Filled.Image,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(40.dp),
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = if (isVideo) "No video selected" else "No photo selected",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    ChatcOutlinedButton(
                        text = if (state.mediaUri == null) {
                            if (isVideo) "Pick video" else "Pick photo"
                        } else {
                            if (isVideo) "Change video" else "Change photo"
                        },
                        onClick = {
                            imagePicker.launch(
                                PickVisualMediaRequest(
                                    if (isVideo) {
                                        ActivityResultContracts.PickVisualMedia.VideoOnly
                                    } else {
                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                    },
                                ),
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                    ChatcTextField(
                        value = state.caption,
                        onValueChange = viewModel::setCaption,
                        modifier = Modifier.fillMaxWidth(),
                        label = "Caption (optional)",
                        placeholder = "Add a caption",
                        singleLine = false,
                        minLines = 2,
                    )
                }
            }

            if (state.error != null) {
                Spacer(Modifier.height(12.dp))
                InfoBanner(text = state.error ?: "", modifier = Modifier.fillMaxWidth())
            }

            Spacer(Modifier.height(20.dp))
            ChatcPrimaryButton(
                text = "Share update",
                onClick = { viewModel.submit(onPosted) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.saving,
                loading = state.saving,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Updates disappear automatically after 24 hours.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun ModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = ChatcTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) colors.brandPrimary else colors.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color.White else colors.textSecondary,
        )
    }
}

private fun parseColor(hex: String): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrDefault(Color(0xFF5145D9))
