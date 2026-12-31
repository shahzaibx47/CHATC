package com.chatc.app.feature.settings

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.chatc.app.core.designsystem.components.ChatcAvatar
import com.chatc.app.core.designsystem.components.ChatcOutlinedButton
import com.chatc.app.core.designsystem.components.ChatcTopBar
import com.chatc.app.core.designsystem.components.EmptyState
import com.chatc.app.core.designsystem.components.InfoBanner
import com.chatc.app.core.designsystem.theme.ChatcTheme
import com.chatc.app.domain.model.User
import com.chatc.app.domain.repository.ContactRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BlockedUsersUiState(
    val loading: Boolean = true,
    val users: List<User> = emptyList(),
    val error: String? = null,
)

@HiltViewModel
class BlockedUsersViewModel @Inject constructor(
    private val contactRepository: ContactRepository,
) : ViewModel() {
    private val error = MutableStateFlow<String?>(null)

    val uiState: StateFlow<BlockedUsersUiState> = combine(
        contactRepository.observeBlockedUsers(),
        error,
    ) { users, err ->
        BlockedUsersUiState(loading = false, users = users, error = err)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BlockedUsersUiState())

    fun unblock(userId: String) {
        viewModelScope.launch {
            contactRepository.unblockUser(userId).fold(
                onSuccess = { error.value = null },
                onFailure = { e -> error.value = e.message ?: "Could not unblock user" },
            )
        }
    }
}

@Composable
fun BlockedUsersScreen(
    onBack: () -> Unit,
    viewModel: BlockedUsersViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = ChatcTheme.colors

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ChatcTopBar(
                title = "Blocked users",
                subtitle = "Blocked people cannot message or call you",
                onBack = onBack,
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!state.loading && state.users.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.Block,
                    title = "No blocked users",
                    message = "People you block will appear here. You can unblock them at any time.",
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    if (state.error != null) {
                        item {
                            InfoBanner(
                                text = state.error ?: "",
                                modifier = Modifier.padding(16.dp),
                                containerColor = colors.danger.copy(alpha = 0.12f),
                                contentColor = colors.danger,
                            )
                        }
                    }
                    items(state.users, key = { it.id }) { user ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ChatcAvatar(
                                name = user.fullName,
                                photoUrl = user.photoUrl,
                                size = 46.dp,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = user.fullName,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = "@${user.username}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                )
                            }
                            ChatcOutlinedButton(
                                text = "Unblock",
                                onClick = { viewModel.unblock(user.id) },
                            )
                        }
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }
}
