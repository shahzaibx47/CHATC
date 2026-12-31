package com.chatc.app.feature.authentication

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chatc.app.core.designsystem.components.*
import com.chatc.app.core.designsystem.theme.ChatcTheme

@Composable
fun LoginScreen(
    onNavigateRegister: () -> Unit,
    onNavigateForgot: () -> Unit,
    viewModel: LoginViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = ChatcTheme.colors

    AuthScaffold(
        title = "Welcome back",
        subtitle = "Connect. Chat. Communicate.",
    ) {
        ChatcTextField(
            value = state.email,
            onValueChange = viewModel::onEmailChange,
            label = "Email",
            placeholder = "you@example.com",
            leadingIcon = Icons.Outlined.Email,
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next,
        )
        Spacer(Modifier.height(12.dp))
        ChatcPasswordField(
            value = state.password,
            onValueChange = viewModel::onPasswordChange,
            label = "Password",
            imeAction = ImeAction.Done,
            keyboardActions = KeyboardActions(onDone = { viewModel.login() }),
        )
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable { viewModel.onRememberChange(!state.rememberMe) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = state.rememberMe,
                    onCheckedChange = viewModel::onRememberChange,
                    colors = CheckboxDefaults.colors(
                        checkedColor = colors.brandPrimary,
                        checkmarkColor = Color.White,
                        uncheckedColor = colors.outline,
                    ),
                )
                Text("Remember me", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            }
            ChatcTextButton(text = "Forgot password?", onClick = onNavigateForgot)
        }

        if (state.error != null) {
            Spacer(Modifier.height(14.dp))
            InfoBanner(
                text = state.error.orEmpty(),
                icon = Icons.Outlined.ErrorOutline,
                containerColor = colors.danger.copy(alpha = 0.12f),
                contentColor = colors.danger,
            )
        }

        Spacer(Modifier.height(20.dp))
        ChatcPrimaryButton(
            text = "Log in",
            onClick = viewModel::login,
            loading = state.loading,
            enabled = state.email.isNotBlank() && state.password.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(24.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("New to CHATC?", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            ChatcTextButton(text = "Create account", onClick = onNavigateRegister)
        }
    }
}
