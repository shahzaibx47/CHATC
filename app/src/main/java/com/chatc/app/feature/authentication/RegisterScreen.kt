package com.chatc.app.feature.authentication

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import com.chatc.app.core.common.Validators
import com.chatc.app.core.designsystem.components.*
import com.chatc.app.core.designsystem.theme.ChatcTheme

@Composable
fun RegisterScreen(
    onBack: () -> Unit,
    viewModel: RegisterViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = ChatcTheme.colors
    var showTerms by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.onPhotoPicked(uri.toString())
    }

    AuthScaffold(
        title = "Create your account",
        subtitle = "Join CHATC and start connecting",
        onBack = onBack,
        showLogo = false,
    ) {
        // Profile photo
        Box(
            modifier = Modifier.size(96.dp).clip(CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (state.photoUri != null) {
                SubcomposeAsyncImage(
                    model = state.photoUri,
                    contentDescription = "Profile photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                    error = {
                        Box(
                            modifier = Modifier.fillMaxSize().background(colors.brandPrimary.copy(alpha = 0.14f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Outlined.AddAPhoto, contentDescription = null, tint = colors.brandPrimary, modifier = Modifier.size(32.dp))
                        }
                    },
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize().background(colors.brandPrimary.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.AddAPhoto, contentDescription = null, tint = colors.brandPrimary, modifier = Modifier.size(32.dp))
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(colors.brandPrimary)
                    .clickable {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.AddAPhoto, contentDescription = "Add profile photo", tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        ChatcTextButton(
            text = if (state.photoUri == null) "Add profile photo (optional)" else "Change photo",
            onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        )
        Spacer(Modifier.height(8.dp))

        ChatcTextField(
            value = state.fullName,
            onValueChange = viewModel::onFullNameChange,
            label = "Full name",
            placeholder = "Your name",
            leadingIcon = Icons.Outlined.Person,
            error = state.fieldErrors["fullName"],
            imeAction = ImeAction.Next,
        )
        Spacer(Modifier.height(10.dp))
        ChatcTextField(
            value = state.username,
            onValueChange = viewModel::onUsernameChange,
            label = "Username",
            placeholder = "yourhandle",
            leadingIcon = Icons.Outlined.Person,
            error = state.fieldErrors["username"] ?: if (state.usernameAvailable == false) "Username is already taken" else null,
            trailingIcon = {
                when {
                    state.usernameChecking -> CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    state.usernameAvailable == true -> Icon(Icons.Outlined.CheckCircle, contentDescription = "Username available", tint = colors.success)
                    state.usernameAvailable == false -> Icon(Icons.Outlined.ErrorOutline, contentDescription = "Username taken", tint = colors.danger)
                }
            },
            imeAction = ImeAction.Next,
        )
        Spacer(Modifier.height(10.dp))
        ChatcTextField(
            value = state.email,
            onValueChange = viewModel::onEmailChange,
            label = "Email",
            placeholder = "you@example.com",
            leadingIcon = Icons.Outlined.Email,
            error = state.fieldErrors["email"],
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next,
        )
        Spacer(Modifier.height(10.dp))
        ChatcPasswordField(
            value = state.password,
            onValueChange = viewModel::onPasswordChange,
            label = "Password",
            error = state.fieldErrors["password"],
        )
        if (state.password.isNotEmpty()) {
            PasswordStrengthBar(strength = Validators.passwordStrength(state.password), modifier = Modifier.padding(top = 4.dp))
        }
        Spacer(Modifier.height(10.dp))
        ChatcPasswordField(
            value = state.confirmPassword,
            onValueChange = viewModel::onConfirmPasswordChange,
            label = "Confirm password",
            error = state.fieldErrors["confirmPassword"],
        )
        Spacer(Modifier.height(12.dp))

        // Terms
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = state.acceptedTerms,
                onCheckedChange = viewModel::onTermsChange,
                colors = CheckboxDefaults.colors(
                    checkedColor = colors.brandPrimary,
                    checkmarkColor = Color.White,
                    uncheckedColor = colors.outline,
                ),
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("I agree to the ", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Text(
                        "Terms of Service",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.brandPrimary,
                        modifier = Modifier.clickable { showTerms = true },
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("and ", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Text(
                        "Privacy Policy",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.brandPrimary,
                        modifier = Modifier.clickable { showPrivacy = true },
                    )
                }
            }
        }
        if (state.fieldErrors["terms"] != null) {
            Text(
                state.fieldErrors["terms"].orEmpty(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 12.dp),
            )
        }

        if (state.error != null) {
            Spacer(Modifier.height(12.dp))
            InfoBanner(
                text = state.error.orEmpty(),
                icon = Icons.Outlined.ErrorOutline,
                containerColor = colors.danger.copy(alpha = 0.12f),
                contentColor = colors.danger,
            )
        }

        Spacer(Modifier.height(18.dp))
        ChatcPrimaryButton(
            text = if (state.loading && state.progress > 0) "Uploading photo ${state.progress}%…" else "Create account",
            onClick = viewModel::register,
            loading = state.loading,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Already have an account?", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            ChatcTextButton(text = "Log in", onClick = onBack)
        }
    }

    if (showTerms) LegalDialog(title = "Terms of Service", body = TERMS_TEXT, onDismiss = { showTerms = false })
    if (showPrivacy) LegalDialog(title = "Privacy Policy", body = PRIVACY_TEXT, onDismiss = { showPrivacy = false })
}
