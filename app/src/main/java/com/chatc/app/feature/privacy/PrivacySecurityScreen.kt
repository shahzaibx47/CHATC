package com.chatc.app.feature.privacy

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Password
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WifiTethering
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.chatc.app.core.designsystem.components.ChatcTopBar
import com.chatc.app.core.designsystem.components.ConfirmDialog
import com.chatc.app.core.designsystem.components.InfoBanner
import com.chatc.app.core.designsystem.components.OptionSheet
import com.chatc.app.core.designsystem.components.SectionHeader
import com.chatc.app.core.designsystem.components.SettingRow
import com.chatc.app.core.designsystem.components.SheetOption
import com.chatc.app.core.designsystem.components.SwitchSettingRow
import com.chatc.app.core.designsystem.theme.ChatcTheme
import com.chatc.app.core.security.BiometricAuthManager
import com.chatc.app.domain.model.AppSettings
import com.chatc.app.domain.model.PrivacySettings
import com.chatc.app.domain.model.User
import com.chatc.app.domain.model.Visibility
import com.chatc.app.domain.repository.AuthRepository
import com.chatc.app.domain.repository.SettingsRepository
import com.chatc.app.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PrivacySecurityUiState(
    val user: User? = null,
    val settings: AppSettings = AppSettings(),
    val canUseAppLock: Boolean = false,
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
)

@HiltViewModel
class PrivacySecurityViewModel @Inject constructor(
    private val userRepository: UserRepository,
    private val settingsRepository: SettingsRepository,
    private val authRepository: AuthRepository,
    biometricAuthManager: BiometricAuthManager,
) : ViewModel() {

    private val canUseAppLock = biometricAuthManager.canAuthenticate()
    private val status = MutableStateFlow(Status())

    private data class Status(
        val busy: Boolean = false,
        val message: String? = null,
        val error: String? = null,
    )

    val uiState: StateFlow<PrivacySecurityUiState> = combine(
        userRepository.observeCurrentUser(),
        settingsRepository.settings,
        status,
    ) { user, settings, st ->
        PrivacySecurityUiState(
            user = user,
            settings = settings,
            canUseAppLock = canUseAppLock,
            busy = st.busy,
            message = st.message,
            error = st.error,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PrivacySecurityUiState())

    private fun updatePrivacy(transform: (PrivacySettings) -> PrivacySettings) {
        val current = uiState.value.user?.privacy ?: PrivacySettings()
        val updated = transform(current)
        viewModelScope.launch {
            userRepository.updatePrivacy(updated).fold(
                onSuccess = { status.value = status.value.copy(error = null) },
                onFailure = { e ->
                    status.value = status.value.copy(error = e.message ?: "Could not update privacy")
                },
            )
        }
    }

    fun setLastSeen(value: Visibility) = updatePrivacy { it.copy(lastSeen = value) }
    fun setOnline(value: Visibility) = updatePrivacy { it.copy(online = value) }
    fun setProfilePhoto(value: Visibility) = updatePrivacy { it.copy(profilePhoto = value) }
    fun setAbout(value: Visibility) = updatePrivacy { it.copy(about = value) }
    fun setGroupInvites(value: Visibility) = updatePrivacy { it.copy(allowGroupInvites = value) }
    fun setUpdatesVisibility(value: Visibility) = updatePrivacy { it.copy(updatesVisibility = value) }

    fun setReadReceipts(enabled: Boolean) = updatePrivacy { it.copy(readReceipts = enabled) }

    fun setAppLock(enabled: Boolean) {
        if (enabled && !canUseAppLock) {
            status.value = status.value.copy(
                error = "Set up a screen lock or biometrics on this device first.",
            )
            return
        }
        viewModelScope.launch {
            settingsRepository.update { it.copy(appLockEnabled = enabled) }
        }
    }

    fun setAnalyticsOptIn(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.update { it.copy(analyticsOptIn = enabled) }
        }
    }

    fun sendPasswordReset() {
        val email = uiState.value.user?.email
        if (email.isNullOrBlank()) {
            status.value = status.value.copy(error = "No email address on this account")
            return
        }
        status.value = Status(busy = true)
        viewModelScope.launch {
            authRepository.sendPasswordReset(email).fold(
                onSuccess = {
                    status.value = Status(message = "Password reset link sent to $email")
                },
                onFailure = { e ->
                    status.value = Status(error = e.message ?: "Could not send reset email")
                },
            )
        }
    }

    fun deleteAccount() {
        if (status.value.busy) return
        status.value = Status(busy = true)
        viewModelScope.launch {
            authRepository.deleteAccount().fold(
                onSuccess = { status.value = Status() },
                onFailure = { e ->
                    status.value = Status(error = e.message ?: "Could not delete account")
                },
            )
        }
    }
}

private fun visibilityLabel(v: Visibility): String = when (v) {
    Visibility.EVERYONE -> "Everyone"
    Visibility.CONTACTS -> "My contacts"
    Visibility.NOBODY -> "Nobody"
}

@Composable
fun PrivacySecurityScreen(
    onBack: () -> Unit,
    onBlockedUsers: () -> Unit,
    viewModel: PrivacySecurityViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = ChatcTheme.colors
    val privacy = state.user?.privacy ?: PrivacySettings()
    var sheet by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ChatcTopBar(
                title = "Privacy & security",
                subtitle = "Control who sees your info and how you sign in",
                onBack = onBack,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            SectionHeader(title = "Who can see")

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
            ) {
                Column {
                    SettingRow(
                        icon = Icons.Outlined.Schedule,
                        title = "Last seen & online",
                        trailingText = visibilityLabel(privacy.lastSeen),
                        onClick = { sheet = "lastSeen" },
                    )
                    SettingRow(
                        icon = Icons.Outlined.Visibility,
                        title = "Online status",
                        subtitle = "Show when you are active",
                        trailingText = visibilityLabel(privacy.online),
                        onClick = { sheet = "online" },
                    )
                    SettingRow(
                        icon = Icons.Outlined.Person,
                        title = "Profile photo",
                        trailingText = visibilityLabel(privacy.profilePhoto),
                        onClick = { sheet = "photo" },
                    )
                    SettingRow(
                        icon = Icons.Outlined.Info,
                        title = "About",
                        trailingText = visibilityLabel(privacy.about),
                        onClick = { sheet = "about" },
                    )
                    SettingRow(
                        icon = Icons.Outlined.WifiTethering,
                        title = "Group invites",
                        subtitle = "Who can add you to groups",
                        trailingText = visibilityLabel(privacy.allowGroupInvites),
                        onClick = { sheet = "invites" },
                    )
                    SettingRow(
                        icon = Icons.Outlined.PhoneAndroid,
                        title = "Status updates",
                        subtitle = "Who can see your 24h updates",
                        trailingText = visibilityLabel(privacy.updatesVisibility),
                        onClick = { sheet = "updates" },
                        showDivider = false,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            SectionHeader(title = "Messaging")

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
            ) {
                Column {
                    SwitchSettingRow(
                        icon = Icons.Outlined.Person,
                        title = "Read receipts",
                        subtitle = "Share blue ticks when you read messages",
                        checked = privacy.readReceipts,
                        onCheckedChange = viewModel::setReadReceipts,
                        showDivider = false,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            SectionHeader(title = "Security")

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
            ) {
                Column {
                    SwitchSettingRow(
                        icon = Icons.Outlined.Fingerprint,
                        title = "App lock",
                        subtitle = if (state.canUseAppLock) {
                            "Require biometrics or device PIN to open CHATC"
                        } else {
                            "Unavailable: set up a device screen lock first"
                        },
                        checked = state.settings.appLockEnabled,
                        onCheckedChange = viewModel::setAppLock,
                        enabled = state.canUseAppLock,
                    )
                    SettingRow(
                        icon = Icons.Outlined.Password,
                        title = "Change password",
                        subtitle = "Send a password reset link to your email",
                        onClick = viewModel::sendPasswordReset,
                        trailingText = if (state.busy) "..." else null,
                    )
                    SettingRow(
                        icon = Icons.Outlined.Lock,
                        title = "Blocked users",
                        subtitle = "Manage people you have blocked",
                        onClick = onBlockedUsers,
                        showDivider = false,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            SectionHeader(title = "Data")

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
            ) {
                Column {
                    SwitchSettingRow(
                        icon = Icons.Outlined.Info,
                        title = "Share anonymous analytics",
                        subtitle = "Off by default. Helps improve reliability.",
                        checked = state.settings.analyticsOptIn,
                        onCheckedChange = viewModel::setAnalyticsOptIn,
                    )
                    SettingRow(
                        icon = Icons.Outlined.DeleteForever,
                        title = "Delete account",
                        titleColor = colors.danger,
                        iconTint = colors.danger,
                        subtitle = "Permanently remove your account and data",
                        onClick = { showDeleteConfirm = true },
                        showDivider = false,
                    )
                }
            }

            if (state.message != null) {
                Spacer(Modifier.height(12.dp))
                InfoBanner(text = state.message ?: "", modifier = Modifier.fillMaxWidth())
            }
            if (state.error != null) {
                Spacer(Modifier.height(12.dp))
                InfoBanner(
                    text = state.error ?: "",
                    modifier = Modifier.fillMaxWidth(),
                    containerColor = colors.danger.copy(alpha = 0.12f),
                    contentColor = colors.danger,
                )
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "Privacy settings are stored on your profile and applied when others view your profile. Messages are not end-to-end encrypted in this version.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    val visibilityOptions = Visibility.entries
    val sheetTitle = when (sheet) {
        "lastSeen" -> "Last seen & online"
        "online" -> "Online status"
        "photo" -> "Profile photo"
        "about" -> "About"
        "invites" -> "Group invites"
        "updates" -> "Status updates"
        else -> null
    }
    if (sheet != null) {
        OptionSheet(
            options = visibilityOptions.map { SheetOption(label = visibilityLabel(it)) },
            onDismiss = { sheet = null },
            onSelect = { index ->
                val value = visibilityOptions[index]
                val which = sheet
                sheet = null
                when (which) {
                    "lastSeen" -> viewModel.setLastSeen(value)
                    "online" -> viewModel.setOnline(value)
                    "photo" -> viewModel.setProfilePhoto(value)
                    "about" -> viewModel.setAbout(value)
                    "invites" -> viewModel.setGroupInvites(value)
                    "updates" -> viewModel.setUpdatesVisibility(value)
                }
            },
            title = sheetTitle,
        )
    }

    if (showDeleteConfirm) {
        ConfirmDialog(
            title = "Delete account?",
            message = "This permanently deletes your profile, chats and updates. This cannot be undone.",
            confirmLabel = "Delete",
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deleteAccount()
            },
            onDismiss = { showDeleteConfirm = false },
            destructive = true,
        )
    }
}
