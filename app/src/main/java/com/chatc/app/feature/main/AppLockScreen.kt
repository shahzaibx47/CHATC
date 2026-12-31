package com.chatc.app.feature.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chatc.app.core.common.findActivity
import com.chatc.app.core.designsystem.components.ChatcLogo
import com.chatc.app.core.designsystem.components.ChatcPrimaryButton
import com.chatc.app.core.designsystem.components.InfoBanner
import com.chatc.app.core.designsystem.theme.ChatcTheme
import com.chatc.app.core.security.AppLockManager
import com.chatc.app.core.security.BiometricAuthManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

data class AppLockUiState(
    val prompting: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class AppLockViewModel @Inject constructor(
    private val appLockManager: AppLockManager,
    private val biometricAuthManager: BiometricAuthManager,
) : ViewModel() {
    private val _state = MutableStateFlow(AppLockUiState())
    val state: StateFlow<AppLockUiState> = _state.asStateFlow()

    fun authenticate(activity: FragmentActivity) {
        if (_state.value.prompting) return
        _state.value = AppLockUiState(prompting = true)
        biometricAuthManager.authenticate(
            activity = activity,
            onSuccess = {
                _state.value = AppLockUiState()
                appLockManager.markUnlocked()
            },
            onError = { message ->
                _state.value = AppLockUiState(error = message)
            },
        )
    }
}

@Composable
fun AppLockScreen(
    viewModel: AppLockViewModel = hiltViewModel(),
) {
    val colors = ChatcTheme.colors
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() as? FragmentActivity }
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        activity?.let { viewModel.authenticate(it) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ChatcLogo(showWordmark = true, iconSize = 48.dp)
        Spacer(Modifier.height(24.dp))
        Icon(
            imageVector = Icons.Outlined.Fingerprint,
            contentDescription = null,
            tint = colors.brandPrimary,
            modifier = Modifier.size(56.dp),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "CHATC is locked",
            style = MaterialTheme.typography.headlineSmall,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Use your fingerprint, face or device PIN to unlock.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        if (state.error != null) {
            Spacer(Modifier.height(12.dp))
            InfoBanner(
                text = state.error ?: "",
                modifier = Modifier.fillMaxWidth(),
                containerColor = colors.danger.copy(alpha = 0.12f),
                contentColor = colors.danger,
            )
        }
        Spacer(Modifier.height(20.dp))
        ChatcPrimaryButton(
            text = if (state.prompting) "Waiting for authentication..." else "Unlock",
            onClick = { activity?.let { viewModel.authenticate(it) } },
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.prompting && activity != null,
        )
        if (activity == null) {
            Spacer(Modifier.height(12.dp))
            InfoBanner(
                text = "Biometric prompt is unavailable in this context.",
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
