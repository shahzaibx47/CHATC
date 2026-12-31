package com.chatc.app.feature.settings

import android.content.Intent
import android.provider.Settings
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
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.chatc.app.core.designsystem.components.ChatcOutlinedButton
import com.chatc.app.core.designsystem.components.ChatcTopBar
import com.chatc.app.core.designsystem.components.InfoBanner
import com.chatc.app.core.designsystem.components.SwitchSettingRow
import com.chatc.app.core.designsystem.theme.ChatcTheme
import com.chatc.app.domain.model.AppSettings
import com.chatc.app.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NotificationSettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    fun update(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { settingsRepository.update(transform) }
    }
}

@Composable
fun NotificationSettingsScreen(
    onBack: () -> Unit,
    viewModel: NotificationSettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val colors = ChatcTheme.colors
    val context = LocalContext.current

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ChatcTopBar(
                title = "Notifications",
                subtitle = "Alerts, sounds and privacy",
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
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
            ) {
                Column {
                    SwitchSettingRow(
                        icon = Icons.Outlined.NotificationsActive,
                        title = "Message sound",
                        subtitle = "Play a sound for new messages",
                        checked = settings.messageSound,
                        onCheckedChange = { value ->
                            viewModel.update { it.copy(messageSound = value) }
                        },
                    )
                    SwitchSettingRow(
                        icon = Icons.Outlined.Call,
                        title = "Call sound",
                        subtitle = "Ringtone for incoming calls",
                        checked = settings.callSound,
                        onCheckedChange = { value ->
                            viewModel.update { it.copy(callSound = value) }
                        },
                    )
                    SwitchSettingRow(
                        icon = Icons.Outlined.Groups,
                        title = "Group notifications",
                        subtitle = "Alerts for group and community messages",
                        checked = settings.groupNotifications,
                        onCheckedChange = { value ->
                            viewModel.update { it.copy(groupNotifications = value) }
                        },
                    )
                    SwitchSettingRow(
                        icon = Icons.Outlined.Visibility,
                        title = "Show message preview",
                        subtitle = "Include message text in the notification",
                        checked = settings.notificationPreview,
                        onCheckedChange = { value ->
                            viewModel.update { it.copy(notificationPreview = value) }
                        },
                    )
                    SwitchSettingRow(
                        icon = Icons.Outlined.Lock,
                        title = "Hide content on lock screen",
                        subtitle = "Show only sender name when the device is locked",
                        checked = settings.lockScreenPrivacy,
                        onCheckedChange = { value ->
                            viewModel.update { it.copy(lockScreenPrivacy = value) }
                        },
                        showDivider = false,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            InfoBanner(
                text = "CHATC also needs the Android notification permission to alert you. If notifications are blocked, enable them in system settings.",
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Outlined.Notifications,
            )
            Spacer(Modifier.height(12.dp))
            ChatcOutlinedButton(
                text = "Open system notification settings",
                onClick = {
                    runCatching {
                        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        context.startActivity(intent)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            if (settings.lockScreenPrivacy) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Note: lock-screen content hiding is applied when the app posts notifications. System-level lock screen settings still control what is shown.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
