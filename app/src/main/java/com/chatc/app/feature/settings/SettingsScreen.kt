package com.chatc.app.feature.settings

import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.chatc.app.BuildConfig
import com.chatc.app.core.designsystem.components.ChatcTopBar
import com.chatc.app.core.designsystem.components.InfoBanner
import com.chatc.app.core.designsystem.components.SettingRow
import com.chatc.app.core.designsystem.components.SectionHeader
import com.chatc.app.core.designsystem.theme.ChatcTheme

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onAppearance: () -> Unit,
    onNotifications: () -> Unit,
    onPrivacySecurity: () -> Unit,
    onStorage: () -> Unit,
    onSessions: () -> Unit,
    onBlockedUsers: () -> Unit,
    onAbout: () -> Unit,
) {
    val colors = ChatcTheme.colors

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ChatcTopBar(
                title = "Settings",
                subtitle = "Version ${BuildConfig.VERSION_NAME}",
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
            InfoBanner(
                text = "Custom API backend · Firebase Auth.",
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
            ) {
                Column {
                    SettingRow(
                        icon = Icons.Outlined.Palette,
                        title = "Appearance",
                        subtitle = "Theme, chat wallpaper, bubble style",
                        onClick = onAppearance,
                    )
                    SettingRow(
                        icon = Icons.Outlined.Notifications,
                        title = "Notifications",
                        subtitle = "Sounds, previews, lock screen privacy",
                        onClick = onNotifications,
                    )
                    SettingRow(
                        icon = Icons.Outlined.Lock,
                        title = "Privacy & security",
                        subtitle = "Last seen, read receipts, app lock",
                        onClick = onPrivacySecurity,
                    )
                    SettingRow(
                        icon = Icons.Outlined.Storage,
                        title = "Storage & data",
                        subtitle = "Cache, auto-download",
                        onClick = onStorage,
                        showDivider = false,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            SectionHeader(title = "Account & device")

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
            ) {
                Column {
                    SettingRow(
                        icon = Icons.Outlined.Devices,
                        title = "Active sessions",
                        subtitle = "Devices signed in to your account",
                        onClick = onSessions,
                    )
                    SettingRow(
                        icon = Icons.Outlined.Block,
                        title = "Blocked users",
                        subtitle = "Manage people you blocked",
                        onClick = onBlockedUsers,
                    )
                    SettingRow(
                        icon = Icons.Outlined.Info,
                        title = "About CHATC",
                        subtitle = "Version, terms, privacy policy",
                        onClick = onAbout,
                        showDivider = false,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "Backend: Custom API · Auth: Firebase · CHATC ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}
