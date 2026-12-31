package com.chatc.app.feature.settings

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarRate
import androidx.compose.material.icons.outlined.Description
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.chatc.app.BuildConfig
import com.chatc.app.core.designsystem.components.ChatcLogo
import com.chatc.app.core.designsystem.components.ChatcTopBar
import com.chatc.app.core.designsystem.components.InfoBanner
import com.chatc.app.core.designsystem.components.SettingRow
import com.chatc.app.core.designsystem.theme.ChatcTheme
import com.chatc.app.feature.authentication.LegalDialog
import com.chatc.app.feature.authentication.PRIVACY_TEXT
import com.chatc.app.feature.authentication.TERMS_TEXT

private const val HELP_TEXT = "Frequently asked questions\n\n" +
    "• Authentication: login and sign-up use Firebase Auth. Chats, messages, groups, updates, and calls use the backend API.\n\n" +
    "• Calling: call signalling uses the backend API. Audio/video media (WebRTC) is not bundled yet in this build.\n\n" +
    "• Encryption: messages are not end-to-end encrypted in this version. Transport is protected by HTTPS. See docs/ENCRYPTION.md.\n\n" +
    "• Data & privacy: chats are stored in a local Room database and synced to your backend. You can delete your account from Profile."

@Composable
fun AboutScreen(
    onBack: () -> Unit,
) {
    val colors = ChatcTheme.colors
    val context = LocalContext.current
    var dialog by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ChatcTopBar(
                title = "About CHATC",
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
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(12.dp))
            ChatcLogo(showWordmark = true, iconSize = 44.dp)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Connect. Chat. Communicate.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
            )
            Spacer(Modifier.height(16.dp))

            InfoBanner(
                text = "Backend: Custom API · Auth: Firebase Auth.",
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
            ) {
                Column {
                    SettingRow(
                        icon = Icons.Outlined.Description,
                        title = "Terms of Service",
                        onClick = { dialog = "terms" },
                    )
                    SettingRow(
                        icon = Icons.Outlined.Policy,
                        title = "Privacy Policy",
                        onClick = { dialog = "privacy" },
                    )
                    SettingRow(
                        icon = Icons.Outlined.HelpOutline,
                        title = "Help & FAQ",
                        onClick = { dialog = "help" },
                    )
                    SettingRow(
                        icon = Icons.Outlined.Share,
                        title = "Share CHATC",
                        onClick = {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "Check out CHATC — Connect. Chat. Communicate.")
                            }
                            runCatching { context.startActivity(Intent.createChooser(send, "Share CHATC")) }
                        },
                    )
                    SettingRow(
                        icon = Icons.Outlined.StarRate,
                        title = "Rate CHATC",
                        subtitle = "Open Play Store listing",
                        onClick = {
                            val pkg = context.packageName
                            val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg"))
                            val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg"))
                            runCatching {
                                context.startActivity(market)
                            }.onFailure {
                                runCatching { context.startActivity(web) }
                            }
                        },
                        showDivider = false,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "CHATC is an independent messaging app project. Built with Kotlin, Jetpack Compose, and Firebase Auth.",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    when (dialog) {
        "terms" -> LegalDialog(title = "Terms of Service", body = TERMS_TEXT, onDismiss = { dialog = null })
        "privacy" -> LegalDialog(title = "Privacy Policy", body = PRIVACY_TEXT, onDismiss = { dialog = null })
        "help" -> LegalDialog(title = "Help & FAQ", body = HELP_TEXT, onDismiss = { dialog = null })
    }
}
