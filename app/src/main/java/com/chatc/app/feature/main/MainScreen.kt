package com.chatc.app.feature.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chatc.app.core.designsystem.theme.ChatcTheme
import com.chatc.app.core.navigation.ChatcBottomBar
import com.chatc.app.core.navigation.MainTab
import com.chatc.app.feature.calls.CallsScreen
import com.chatc.app.feature.chats.ChatsScreen
import com.chatc.app.feature.communities.CommunitiesScreen
import com.chatc.app.feature.profile.ProfileScreen
import com.chatc.app.feature.updates.UpdatesScreen

@Composable
fun MainScreen(
    onOpenChat: (String) -> Unit,
    onSearch: () -> Unit,
    onNewChat: () -> Unit,
    onOpenArchived: () -> Unit,
    onStartCall: (peerId: String, video: Boolean) -> Unit,
    onOpenCommunity: (String) -> Unit,
    onNewCommunity: () -> Unit,
    onOpenUpdate: (String) -> Unit,
    onNewUpdate: () -> Unit,
    onEditProfile: () -> Unit,
    onPrivacySecurity: () -> Unit,
    onSettings: () -> Unit,
    onBlockedUsers: () -> Unit,
    viewModel: MainViewModel = hiltViewModel(),
) {
    var selectedTab by rememberSaveable { mutableStateOf(MainTab.CHATS) }
    val unread by viewModel.unreadChats.collectAsStateWithLifecycle()
    val colors = ChatcTheme.colors

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            ChatcBottomBar(
                selected = selectedTab,
                onSelect = { selectedTab = it },
                chatsBadge = unread,
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when (selectedTab) {
                MainTab.CHATS -> ChatsScreen(
                    onOpenChat = onOpenChat,
                    onSearch = onSearch,
                    onNewChat = onNewChat,
                    onOpenArchived = onOpenArchived,
                )
                MainTab.CALLS -> CallsScreen(
                    onCall = onStartCall,
                )
                MainTab.COMMUNITIES -> CommunitiesScreen(
                    onOpenCommunity = onOpenCommunity,
                    onNewCommunity = onNewCommunity,
                )
                MainTab.UPDATES -> UpdatesScreen(
                    onOpenUpdate = onOpenUpdate,
                    onNewUpdate = onNewUpdate,
                )
                MainTab.PROFILE -> ProfileScreen(
                    onEditProfile = onEditProfile,
                    onPrivacySecurity = onPrivacySecurity,
                    onSettings = onSettings,
                    onBlockedUsers = onBlockedUsers,
                )
            }
        }
    }
}
