package com.chatc.app.feature.settings

import android.os.Build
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.chatc.app.core.designsystem.components.ChatcTopBar
import com.chatc.app.core.designsystem.components.InfoBanner
import com.chatc.app.core.designsystem.components.SectionHeader
import com.chatc.app.core.designsystem.theme.ChatcTheme

@Composable
fun ActiveSessionsScreen(
    onBack: () -> Unit,
) {
    val colors = ChatcTheme.colors

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ChatcTopBar(
                title = "Active sessions",
                subtitle = "Devices signed in to your account",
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
                text = "Session tracking is not implemented in this build. CHATC does not store a server-side list of signed-in devices yet, so remote sign-out cannot be offered. You can still log out on this device from Profile.",
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(16.dp))
            SectionHeader(title = "This device")

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    SessionInfoRow(label = "Device", value = "${Build.MANUFACTURER} ${Build.MODEL}".trim())
                    Spacer(Modifier.height(10.dp))
                    SessionInfoRow(label = "Platform", value = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                    Spacer(Modifier.height(10.dp))
                    SessionInfoRow(label = "Status", value = "Currently active on this device")
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "Planned: server-side session tracking with device metadata and a button to revoke access on other devices. See docs/ARCHITECTURE.md for planned work.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SessionInfoRow(label: String, value: String) {
    val colors = ChatcTheme.colors
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textPrimary,
        )
    }
}
