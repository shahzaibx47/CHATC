package com.chatc.app.feature.communities

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.chatc.app.core.designsystem.components.ChatcAvatar
import com.chatc.app.core.designsystem.components.ChatcFab
import com.chatc.app.core.designsystem.components.ChatcTopBar
import com.chatc.app.core.designsystem.components.EmptyState
import com.chatc.app.core.designsystem.components.ListSkeleton
import com.chatc.app.core.designsystem.components.Pill
import com.chatc.app.core.designsystem.theme.ChatcTheme
import com.chatc.app.domain.model.Community
import com.chatc.app.domain.repository.CommunityRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class CommunitiesUiState(
    val loading: Boolean = true,
    val communities: List<Community> = emptyList(),
)

@HiltViewModel
class CommunitiesViewModel @Inject constructor(
    communityRepository: CommunityRepository,
) : ViewModel() {
    val uiState: StateFlow<CommunitiesUiState> = communityRepository.observeCommunities()
        .map { CommunitiesUiState(loading = false, communities = it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CommunitiesUiState())
}

@Composable
fun CommunitiesScreen(
    onOpenCommunity: (String) -> Unit,
    onNewCommunity: () -> Unit,
    viewModel: CommunitiesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = ChatcTheme.colors

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ChatcTopBar(
                title = "Communities",
                subtitle = "Organise groups for your club, class or team",
            )
        },
        floatingActionButton = {
            ChatcFab(
                icon = Icons.Filled.Add,
                contentDescription = "New community",
                onClick = onNewCommunity,
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                state.loading -> ListSkeleton(rows = 5)
                state.communities.isEmpty() -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState(
                        icon = Icons.Outlined.Groups,
                        title = "No communities yet",
                        message = "Create a community for your club, class or organization and organize groups inside it.",
                        actionLabel = "Create community",
                        onAction = onNewCommunity,
                    )
                }
                else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(state.communities, key = { it.id }) { community ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenCommunity(community.id) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ChatcAvatar(name = community.name, photoUrl = community.photoUrl, size = 54.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = community.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (community.description.isNotBlank()) {
                                    Text(
                                        text = community.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Pill(text = "${community.memberIds.size} members")
                                    Pill(text = "${community.groupIds.size} groups")
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(88.dp)) }
                }
            }
        }
    }
}
