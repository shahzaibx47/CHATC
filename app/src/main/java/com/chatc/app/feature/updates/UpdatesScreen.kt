package com.chatc.app.feature.updates

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.chatc.app.core.common.DateTimeUtils
import com.chatc.app.core.designsystem.components.ChatcAvatar
import com.chatc.app.core.designsystem.components.ChatcFab
import com.chatc.app.core.designsystem.components.ChatcTopBar
import com.chatc.app.core.designsystem.components.EmptyState
import com.chatc.app.core.designsystem.components.SectionHeader
import com.chatc.app.core.designsystem.theme.ChatcTheme
import com.chatc.app.domain.model.Update
import com.chatc.app.domain.model.User
import com.chatc.app.domain.repository.UpdateRepository
import com.chatc.app.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class UpdateAuthorGroup(
    val authorId: String,
    val authorName: String,
    val authorPhoto: String?,
    val updates: List<Update>,
    val latestId: String,
) {
    val latestAt: Long get() = updates.maxOfOrNull { it.createdAt } ?: 0L
    val allViewedByMe: Boolean = true
}

data class UpdatesUiState(
    val loading: Boolean = true,
    val myUpdates: List<Update> = emptyList(),
    val otherGroups: List<UpdateAuthorGroup> = emptyList(),
    val myName: String = "Me",
    val myPhoto: String? = null,
)

@HiltViewModel
class UpdatesViewModel @Inject constructor(
    updateRepository: UpdateRepository,
    userRepository: UserRepository,
) : ViewModel() {
    val uiState: StateFlow<UpdatesUiState> = combine(
        updateRepository.observeActiveUpdates(),
        userRepository.observeAllUsers(),
        userRepository.observeCurrentUser(),
    ) { active, users, me ->
        val userMap: Map<String, User> = users.associateBy { it.id }
        val myId = me?.id
        val mine = active.filter { it.authorId == myId }.sortedByDescending { it.createdAt }
        val others = active.filter { it.authorId != myId }
            .groupBy { it.authorId }
            .map { (authorId, list) ->
                val sorted = list.sortedByDescending { it.createdAt }
                val u = userMap[authorId]
                UpdateAuthorGroup(
                    authorId = authorId,
                    authorName = u?.fullName ?: sorted.first().authorName.ifBlank { "CHATC user" },
                    authorPhoto = u?.photoUrl ?: sorted.first().authorPhoto,
                    updates = sorted,
                    latestId = sorted.first().id,
                )
            }
            .sortedByDescending { it.latestAt }
        UpdatesUiState(
            loading = false,
            myUpdates = mine,
            otherGroups = others,
            myName = me?.fullName ?: "Me",
            myPhoto = me?.photoUrl,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UpdatesUiState())
}

@Composable
fun UpdatesScreen(
    onOpenUpdate: (String) -> Unit,
    onNewUpdate: () -> Unit,
    viewModel: UpdatesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = ChatcTheme.colors

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ChatcTopBar(
                title = "Updates",
                subtitle = "Share status that disappears after 24 hours",
            )
        },
        floatingActionButton = {
            ChatcFab(
                icon = Icons.Filled.Add,
                contentDescription = "New update",
                onClick = onNewUpdate,
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!state.loading && state.myUpdates.isEmpty() && state.otherGroups.isEmpty()) {
                EmptyState(
                    icon = Icons.Outlined.DonutLarge,
                    title = "No updates yet",
                    message = "Share a text status or photo that disappears after 24 hours.",
                    actionLabel = "Create update",
                    onAction = onNewUpdate,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 100.dp),
                ) {
                    item {
                        SectionHeader(title = "My status")
                    }
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val latest = state.myUpdates.firstOrNull()
                                    if (latest != null) onOpenUpdate(latest.id) else onNewUpdate()
                                }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = 2.dp,
                                        color = if (state.myUpdates.isNotEmpty()) colors.brandPrimary else colors.outline,
                                        shape = CircleShape,
                                    )
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (state.myUpdates.isNotEmpty()) {
                                    ChatcAvatar(
                                        name = state.myName,
                                        photoUrl = state.myPhoto,
                                        size = 50.dp,
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Add status",
                                        tint = colors.brandPrimary,
                                    )
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "My status",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = if (state.myUpdates.isEmpty()) {
                                        "Tap to add a status update"
                                    } else {
                                        "${state.myUpdates.size} active · expires in 24h"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    }

                    item {
                        SectionHeader(title = "Recent updates")
                    }
                    if (state.otherGroups.isEmpty()) {
                        item {
                            Text(
                                text = "Updates from your contacts will appear here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            )
                        }
                    } else {
                        items(state.otherGroups, key = { it.authorId }) { group ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenUpdate(group.latestId) }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Start,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, colors.brandPrimary, CircleShape)
                                        .padding(4.dp),
                                ) {
                                    ChatcAvatar(
                                        name = group.authorName,
                                        photoUrl = group.authorPhoto,
                                        size = 50.dp,
                                    )
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = group.authorName,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = colors.textPrimary,
                                    )
                                    Text(
                                        text = "${group.updates.size} update${if (group.updates.size == 1) "" else "s"} · ${DateTimeUtils.formatChatTime(group.latestAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(colors.brandPrimary, CircleShape),
                                )
                            }
                        }
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }
}
