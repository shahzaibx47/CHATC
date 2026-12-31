package com.chatc.app.feature.authentication

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.chatc.app.core.designsystem.components.ChatcLogo
import com.chatc.app.core.designsystem.theme.ChatcTheme

@Composable
fun AuthScaffold(
    title: String,
    subtitle: String?,
    onBack: (() -> Unit)? = null,
    showLogo: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = ChatcTheme.colors
    Scaffold(
        containerColor = colors.background,
        topBar = {
            if (onBack != null) {
                com.chatc.app.core.designsystem.components.ChatcTopBar(title = "", onBack = onBack)
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (showLogo) {
                Spacer(Modifier.height(if (onBack == null) 36.dp else 8.dp))
                ChatcLogo(iconSize = 44.dp, showWordmark = true)
                Spacer(Modifier.height(28.dp))
            } else {
                Spacer(Modifier.height(16.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
                textAlign = TextAlign.Center,
            )
            if (subtitle != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(28.dp))
            content()
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
fun PasswordStrengthBar(strength: Int, modifier: Modifier = Modifier) {
    val colors = ChatcTheme.colors
    val activeColor = when (strength) {
        0, 1 -> colors.danger
        2 -> colors.warning
        3 -> colors.success
        else -> colors.success
    }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(4) { index ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .background(
                            color = if (index < strength) activeColor else colors.outline,
                            shape = RoundedCornerShape(50),
                        ),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = when (strength) {
                0 -> ""
                1 -> "Weak password"
                2 -> "Fair password"
                3 -> "Good password"
                else -> "Strong password"
            },
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSecondary,
        )
    }
}

@Composable
fun LegalDialog(title: String, body: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                Text(body, style = MaterialTheme.typography.bodyMedium, color = ChatcTheme.colors.textSecondary)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

const val TERMS_TEXT = "By creating a CHATC account you agree to use the platform lawfully, respect other users, and not send spam, abusive content or illegal material.\n\n" +
    "CHATC may suspend accounts that violate these terms. You can report abuse from any chat or profile. " +
    "The full Terms of Service are maintained by the CHATC project owner and must be published before a Play Store release (see docs/PRIVACY_POLICY.md)."

const val PRIVACY_TEXT = "CHATC collects only the data needed to run the service: your profile details, messages you send, and device information required for notifications and calls.\n\n" +
    "Privacy controls let you limit last seen, online status, profile photo, about, read receipts and update visibility. " +
    "You can delete your account and data from Settings. See docs/PRIVACY_POLICY.md for the full policy."
