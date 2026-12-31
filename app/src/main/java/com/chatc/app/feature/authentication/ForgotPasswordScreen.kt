package com.chatc.app.feature.authentication

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chatc.app.core.designsystem.components.*
import com.chatc.app.core.designsystem.theme.ChatcTheme

@Composable
fun ForgotPasswordScreen(
    onBack: () -> Unit,
    viewModel: ForgotPasswordViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = ChatcTheme.colors

    AuthScaffold(
        title = "Reset password",
        subtitle = "Enter the email linked to your CHATC account and we'll send you a reset link.",
        onBack = onBack,
        showLogo = false,
    ) {
        if (state.sent) {
            InfoBanner(
                text = "If an account exists for ${state.email}, a password reset link is on its way.",
                icon = Icons.Outlined.CheckCircle,
                containerColor = colors.success.copy(alpha = 0.14f),
                contentColor = colors.success,
            )
            Spacer(Modifier.height(20.dp))
            ChatcPrimaryButton(text = "Back to login", onClick = onBack, modifier = Modifier.fillMaxWidth())
        } else {
            ChatcTextField(
                value = state.email,
                onValueChange = viewModel::onEmailChange,
                label = "Email",
                placeholder = "you@example.com",
                leadingIcon = Icons.Outlined.Email,
                keyboardType = KeyboardType.Email,
            )
            if (state.error != null) {
                Spacer(Modifier.height(12.dp))
                InfoBanner(
                    text = state.error.orEmpty(),
                    icon = Icons.Outlined.ErrorOutline,
                    containerColor = colors.danger.copy(alpha = 0.12f),
                    contentColor = colors.danger,
                )
            }
            Spacer(Modifier.height(20.dp))
            ChatcPrimaryButton(
                text = "Send reset link",
                onClick = viewModel::submit,
                loading = state.loading,
                enabled = state.email.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
