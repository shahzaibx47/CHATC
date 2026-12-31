package com.chatc.app.feature.profile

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.chatc.app.core.designsystem.components.ChatcAvatar
import com.chatc.app.core.designsystem.components.ChatcOutlinedButton
import com.chatc.app.core.designsystem.components.ChatcTopBar
import com.chatc.app.core.designsystem.components.ConfirmDialog
import com.chatc.app.core.designsystem.components.InfoBanner
import com.chatc.app.core.designsystem.components.SettingRow
import com.chatc.app.core.designsystem.theme.ChatcTheme
import com.chatc.app.domain.model.User
import com.chatc.app.domain.repository.AuthRepository
import com.chatc.app.domain.repository.UserRepository
import com.chatc.app.feature.contacts.QrCodeDialog
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val loading: Boolean = true,
    val user: User? = null,
    val busy: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    userRepository: UserRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val status = MutableStateFlow(Status())

    private data class Status(
        val busy: Boolean = false,
        val error: String? = null,
    )

    val uiState: StateFlow<ProfileUiState> = combine(
        userRepository.observeCurrentUser(),
        status,
    ) { user, s ->
        ProfileUiState(loading = false, user = user, busy = s.busy, error = s.error)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProfileUiState())

    fun clearError() {
        status.value = status.value.copy(error = null)
    }

    fun signOut() {
        if (status.value.busy) return
        status.value = Status(busy = true)
        viewModelScope.launch {
            authRepository.signOut()
            status.value = Status()
        }
    }

    fun deleteAccount(onDone: () -> Unit) {
        if (status.value.busy) return
        status.value = Status(busy = true)
        viewModelScope.launch {
            authRepository.deleteAccount().fold(
                onSuccess = {
                    status.value = Status()
                    onDone()
                },
                onFailure = { e ->
                    status.value = Status(error = e.message ?: "Could not delete account")
                },
            )
        }
    }
}

@Composable
fun ProfileScreen(
    onEditProfile: () -> Unit,
    onPrivacySecurity: () -> Unit,
    onSettings: () -> Unit,
    onBlockedUsers: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = ChatcTheme.colors
    val user = state.user
    var showQr by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ChatcTopBar(
                title = "Profile",
                subtitle = "Your CHATC account",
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
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = colors.surface,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ChatcAvatar(
                        name = user?.fullName ?: "CHATC user",
                        photoUrl = user?.photoUrl,
                        size = 96.dp,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = user?.fullName ?: "Loading...",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                    if (user != null) {
                        Text(
                            text = "@${user.username}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = user.about,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ChatcOutlinedButton(
                            text = "Edit profile",
                            onClick = onEditProfile,
                            modifier = Modifier.weight(1f),
                            icon = Icons.Filled.Edit,
                        )
                        ChatcOutlinedButton(
                            text = "QR code",
                            onClick = { showQr = true },
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.QrCode2,
                        )
                    }
                }
            }

            if (state.error != null) {
                Spacer(Modifier.height(12.dp))
                InfoBanner(text = state.error ?: "", modifier = Modifier.fillMaxWidth())
            }

            Spacer(Modifier.height(16.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
            ) {
                Column {
                    SettingRow(
                        icon = Icons.Outlined.Lock,
                        title = "Privacy & security",
                        subtitle = "Last seen, read receipts, app lock, blocked users",
                        onClick = onPrivacySecurity,
                    )
                    SettingRow(
                        icon = Icons.Outlined.Settings,
                        title = "Settings",
                        subtitle = "Appearance, notifications, storage",
                        onClick = onSettings,
                    )
                    SettingRow(
                        icon = Icons.Outlined.Info,
                        title = "About CHATC",
                        subtitle = "Version, terms & privacy policy",
                        onClick = onSettings,
                        showDivider = false,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
            ) {
                Column {
                    SettingRow(
                        icon = Icons.Outlined.Logout,
                        title = "Log out",
                        subtitle = "Sign out from this device",
                        onClick = { showLogoutConfirm = true },
                    )
                    SettingRow(
                        icon = Icons.Outlined.DeleteForever,
                        title = "Delete account",
                        titleColor = colors.danger,
                        iconTint = colors.danger,
                        subtitle = "Permanently remove your profile and data",
                        onClick = { showDeleteConfirm = true },
                        showDivider = false,
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showQr) {
        QrCodeDialog(user = user, onDismiss = { showQr = false })
    }

    if (showLogoutConfirm) {
        ConfirmDialog(
            title = "Log out?",
            message = "You will need to sign in again to use CHATC on this device.",
            confirmLabel = "Log out",
            onConfirm = {
                showLogoutConfirm = false
                viewModel.signOut()
            },
            onDismiss = { showLogoutConfirm = false },
        )
    }

    if (showDeleteConfirm) {
        ConfirmDialog(
            title = "Delete account?",
            message = "This permanently deletes your profile, chats and updates. This action cannot be undone.",
            confirmLabel = "Delete",
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deleteAccount {}
            },
            onDismiss = { showDeleteConfirm = false },
            destructive = true,
        )
    }
}
