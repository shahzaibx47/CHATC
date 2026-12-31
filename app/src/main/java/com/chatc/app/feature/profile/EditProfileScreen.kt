
package com.chatc.app.feature.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.chatc.app.core.common.Validators
import com.chatc.app.core.designsystem.components.ChatcAvatar
import com.chatc.app.core.designsystem.components.ChatcIconButton
import com.chatc.app.core.designsystem.components.ChatcOutlinedButton
import com.chatc.app.core.designsystem.components.ChatcPrimaryButton
import com.chatc.app.core.designsystem.components.ChatcTextField
import com.chatc.app.core.designsystem.components.ChatcTopBar
import com.chatc.app.core.designsystem.components.InfoBanner
import com.chatc.app.core.designsystem.components.Pill
import com.chatc.app.core.designsystem.theme.ChatcTheme
import com.chatc.app.domain.model.User
import com.chatc.app.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

// -----------------------------------------------------------------------------
// Username Check
// -----------------------------------------------------------------------------

sealed interface UsernameCheck {
    data object Idle : UsernameCheck
    data object Checking : UsernameCheck
    data object Available : UsernameCheck
    data class Taken(val message: String) : UsernameCheck
}

// -----------------------------------------------------------------------------
// UI State
// -----------------------------------------------------------------------------

data class EditProfileUiState(
    val initialized: Boolean = false,
    val user: User? = null,
    val fullName: String = "",
    val username: String = "",
    val about: String = "",
    val photoUri: String? = null,
    val usernameCheck: UsernameCheck = UsernameCheck.Idle,
    val uploadProgress: Int? = null,
    val saving: Boolean = false,
    val verifying: Boolean = false,
    val message: String? = null,
    val error: String? = null
)

// -----------------------------------------------------------------------------
// ViewModel
// -----------------------------------------------------------------------------

@HiltViewModel
class EditProfileViewModel @Inject constructor(
    private val userRepository: UserRepository
) : ViewModel() {

    private val _state = MutableStateFlow(EditProfileUiState())
    val state: StateFlow<EditProfileUiState> = _state.asStateFlow()

    private var originalUsername: String = ""
    private var usernameJob: Job? = null

    init {
        viewModelScope.launch {
            userRepository.observeCurrentUser().collect { user ->

                val current = _state.value

                if (!current.initialized) {

                    originalUsername = user?.username.orEmpty()

                    _state.value = current.copy(
                        initialized = true,
                        user = user,
                        fullName = user?.fullName.orEmpty(),
                        username = user?.username.orEmpty(),
                        about = user?.about.orEmpty()
                    )

                } else if (user != null && current.user == null) {

                    originalUsername = user.username

                    _state.value = current.copy(
                        user = user,
                        fullName = if (current.fullName.isBlank()) {
                            user.fullName
                        } else current.fullName,
                        username = if (current.username.isBlank()) {
                            user.username
                        } else current.username,
                        about = if (current.about.isBlank()) {
                            user.about
                        } else current.about
                    )
                }
            }
        }
    }

    fun setFullName(value: String) {
        _state.value = _state.value.copy(
            fullName = value,
            error = null
        )
    }

    fun setAbout(value: String) {
        if (value.length <= 140) {
            _state.value = _state.value.copy(
                about = value,
                error = null
            )
        }
    }

    fun setPhotoUri(uri: String?) {
        _state.value = _state.value.copy(
            photoUri = uri,
            error = null
        )
    }

    fun setUsername(value: String) {

        val cleaned = value
            .lowercase()
            .filter { it.isLetterOrDigit() || it == '_' }
            .take(24)

        _state.value = _state.value.copy(
            username = cleaned,
            error = null
        )

        usernameJob?.cancel()

        val validationError = Validators.usernameError(cleaned)

        if (validationError != null) {
            _state.value = _state.value.copy(
                usernameCheck = UsernameCheck.Idle
            )
            return
        }

        if (cleaned == originalUsername) {
            _state.value = _state.value.copy(
                usernameCheck = UsernameCheck.Idle
            )
            return
        }

        _state.value = _state.value.copy(
            usernameCheck = UsernameCheck.Checking
        )

        usernameJob = viewModelScope.launch {
            delay(400)

            val available = userRepository.isUsernameAvailable(cleaned)

            if (_state.value.username == cleaned) {
                _state.value = _state.value.copy(
                    usernameCheck = if (available) {
                        UsernameCheck.Available
                    } else {
                        UsernameCheck.Taken("Username is already taken")
                    }
                )
            }
        }
    }

    fun verifyEmail() {

        _state.value = _state.value.copy(
            verifying = true,
            error = null,
            message = null
        )

        viewModelScope.launch {

            userRepository.verifyEmail().fold(

                onSuccess = {
                    _state.value = _state.value.copy(
                        verifying = false,
                        message = "Email verification status confirmed."
                    )
                },

                onFailure = { e ->
                    _state.value = _state.value.copy(
                        verifying = false,
                        error = e.message ?: "Could not verify email"
                    )
                }
            )
        }
    }

    fun save(onSaved: () -> Unit) {

        val s = _state.value

        if (s.saving) return

        if (!Validators.isValidFullName(s.fullName)) {
            _state.value = s.copy(
                error = "Name must be 2-60 characters"
            )
            return
        }

        val usernameError = Validators.usernameError(s.username)

        if (usernameError != null) {
            _state.value = s.copy(error = usernameError)
            return
        }

        if (s.usernameCheck is UsernameCheck.Taken) {
            _state.value = s.copy(
                error = "Username is already taken"
            )
            return
        }

        if (s.usernameCheck is UsernameCheck.Checking) {
            _state.value = s.copy(
                error = "Please wait while username is checked"
            )
            return
        }

        _state.value = s.copy(
            saving = true,
            error = null,
            uploadProgress = if (s.photoUri != null) 0 else null
        )

        viewModelScope.launch {

            val usernameChanged = s.username != originalUsername

            val result = userRepository.updateProfile(
                fullName = s.fullName.trim(),
                username = if (usernameChanged) s.username else null,
                about = s.about.trim(),
                photoUri = s.photoUri,
                onPhotoProgress = { progress ->
                    _state.value = _state.value.copy(
                        uploadProgress = progress
                    )
                }
            )

            result.fold(

                onSuccess = {
                    originalUsername = s.username

                    _state.value = _state.value.copy(
                        saving = false,
                        uploadProgress = null,
                        photoUri = null,
                        usernameCheck = UsernameCheck.Idle
                    )

                    onSaved()
                },

                onFailure = { e ->
                    _state.value = _state.value.copy(
                        saving = false,
                        uploadProgress = null,
                        error = e.message ?: "Could not update profile"
                    )
                }
            )
        }
    }
}

// -----------------------------------------------------------------------------
// Edit Profile Screen
// -----------------------------------------------------------------------------

@Composable
fun EditProfileScreen(
    onBack: () -> Unit,
    viewModel: EditProfileViewModel = hiltViewModel()
) {

    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = ChatcTheme.colors
    val user = state.user

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.setPhotoUri(uri.toString())
        }
    }

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),

        topBar = {
            ChatcTopBar(
                title = "Edit profile",
                subtitle = "Update your photo, name and username",
                onBack = onBack
            )
        },

        // Fixed Save Button
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.background)
                    .imePadding()
                    .padding(
                        horizontal = 16.dp,
                        vertical = 12.dp
                    )
            ) {

                ChatcPrimaryButton(
                    text = "Save changes",
                    onClick = {
                        viewModel.save(onBack)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = state.initialized && !state.saving,
                    loading = state.saving
                )
            }
        }

    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),

            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            // Profile Photo

            Box(
                contentAlignment = Alignment.BottomEnd
            ) {

                ChatcAvatar(
                    name = state.fullName.ifBlank {
                        user?.fullName ?: "?"
                    },
                    photoUrl = state.photoUri ?: user?.photoUrl,
                    size = 104.dp
                )

                ChatcIconButton(
                    icon = Icons.Filled.CameraAlt,
                    contentDescription = "Change photo",

                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(
                                ActivityResultContracts.PickVisualMedia.ImageOnly
                            )
                        )
                    },

                    filled = true,
                    modifier = Modifier.size(36.dp)
                )
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Tap the camera icon to change your profile photo",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )

            if (state.uploadProgress != null) {

                Spacer(Modifier.height(4.dp))

                Text(
                    text = "Uploading photo ${state.uploadProgress}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.brandPrimary
                )
            }

            Spacer(Modifier.height(20.dp))

            // Full Name

            ChatcTextField(
                value = state.fullName,
                onValueChange = viewModel::setFullName,
                modifier = Modifier.fillMaxWidth(),
                label = "Full name",
                singleLine = true
            )

            Spacer(Modifier.height(12.dp))

            // Username

            ChatcTextField(
                value = state.username,
                onValueChange = viewModel::setUsername,
                modifier = Modifier.fillMaxWidth(),
                label = "Username",
                placeholder = "lowercase, numbers, underscore",
                singleLine = true,

                error = when (val check = state.usernameCheck) {
                    is UsernameCheck.Taken -> check.message
                    else -> Validators.usernameError(state.username)
                        ?.takeIf { state.username.isNotEmpty() }
                }
            )

            val usernameHint = when (state.usernameCheck) {
                UsernameCheck.Checking -> "Checking availability..."
                UsernameCheck.Available -> "Username is available"
                else -> null
            }

            if (usernameHint != null) {

                Spacer(Modifier.height(4.dp))

                Text(
                    text = usernameHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (
                        state.usernameCheck is UsernameCheck.Available
                    ) {
                        colors.success
                    } else {
                        colors.textSecondary
                    }
                )
            }

            Spacer(Modifier.height(12.dp))

            // About

            ChatcTextField(
                value = state.about,
                onValueChange = viewModel::setAbout,
                modifier = Modifier.fillMaxWidth(),
                label = "About",
                placeholder = "Hey there! I am using CHATC.",
                singleLine = false,
                minLines = 2
            )

            // Email

            if (user != null) {

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {

                    Text(
                        text = "Email: ${user.email ?: "not added"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        modifier = Modifier.weight(1f)
                    )

                    if (user.emailVerified) {

                        Pill(text = "Verified")

                    } else {

                        ChatcOutlinedButton(
                            text = if (state.verifying) {
                                "Verifying..."
                            } else {
                                "Verify"
                            },
                            onClick = viewModel::verifyEmail,
                            enabled = !state.verifying
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                Text(
                    text = "Use the verification link sent to your email to verify your account.",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary
                )
            }

            // Success Message

            if (state.message != null) {

                Spacer(Modifier.height(12.dp))

                InfoBanner(
                    text = state.message ?: "",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Error Message

            if (state.error != null) {

                Spacer(Modifier.height(12.dp))

                InfoBanner(
                    text = state.error ?: "",
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = colors.danger.copy(alpha = 0.12f),
                    contentColor = colors.danger
                )
            }

            // Space for scrolling above fixed button

            Spacer(Modifier.height(24.dp))
        }
    }
}
