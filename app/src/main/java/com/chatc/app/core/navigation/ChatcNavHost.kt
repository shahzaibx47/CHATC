package com.chatc.app.core.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.chatc.app.core.designsystem.components.LoadingState
import com.chatc.app.core.notifications.NavigationBus
import com.chatc.app.domain.model.CallSession
import com.chatc.app.domain.model.CallType
import com.chatc.app.domain.repository.SessionState
import com.chatc.app.domain.repository.AuthRepository
import com.chatc.app.domain.repository.CallRepository
import com.chatc.app.feature.authentication.ForgotPasswordScreen
import com.chatc.app.feature.authentication.LoginScreen
import com.chatc.app.feature.authentication.RegisterScreen
import com.chatc.app.feature.calls.CallScreen
import com.chatc.app.feature.chats.ArchivedChatsScreen
import com.chatc.app.feature.communities.CommunityDetailScreen
import com.chatc.app.feature.communities.NewCommunityScreen
import com.chatc.app.feature.contacts.NewChatScreen
import com.chatc.app.feature.contacts.UserProfileScreen
import com.chatc.app.feature.groups.GroupInfoScreen
import com.chatc.app.feature.groups.NewGroupScreen
import com.chatc.app.feature.main.AppLockScreen
import com.chatc.app.feature.main.MainScreen
import com.chatc.app.feature.main.MainViewModel
import com.chatc.app.feature.messages.ChatScreen
import com.chatc.app.feature.privacy.PrivacySecurityScreen
import com.chatc.app.feature.profile.EditProfileScreen
import com.chatc.app.feature.search.SearchScreen
import com.chatc.app.feature.settings.AboutScreen
import com.chatc.app.feature.settings.ActiveSessionsScreen
import com.chatc.app.feature.settings.AppearanceScreen
import com.chatc.app.feature.settings.BlockedUsersScreen
import com.chatc.app.feature.settings.NotificationSettingsScreen
import com.chatc.app.feature.settings.SettingsScreen
import com.chatc.app.feature.settings.StorageScreen
import com.chatc.app.feature.updates.NewUpdateScreen
import com.chatc.app.feature.updates.UpdateViewerScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class NavEventsViewModel @Inject constructor(
    navigationBus: NavigationBus,
    private val callRepository: CallRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {
    val openChat = navigationBus.openChat
    fun observeIncomingCall() = callRepository.observeIncomingCall()
    fun currentUserId(): String? = authRepository.currentUserId()
}

@Composable
fun ChatcRoot(
    viewModel: MainViewModel = hiltViewModel(),
) {
    val session by viewModel.sessionState.collectAsStateWithLifecycle()
    val locked by viewModel.appLocked.collectAsStateWithLifecycle()

    when (session) {
        is SessionState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                LoadingState()
            }
        }
        is SessionState.Unauthenticated -> AuthNavHost()
        is SessionState.Authenticated -> {
            if (locked) {
                AppLockScreen()
            } else {
                MainNavHost()
            }
        }
    }
}

@Composable
fun AuthNavHost() {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = Routes.LOGIN,
    ) {
        composable(Routes.LOGIN) {
            LoginScreen(
                onNavigateRegister = { navController.navigate(Routes.REGISTER) },
                onNavigateForgot = { navController.navigate(Routes.FORGOT_PASSWORD) },
            )
        }
        composable(Routes.REGISTER) {
            RegisterScreen(
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.FORGOT_PASSWORD) {
            ForgotPasswordScreen(
                onBack = { navController.popBackStack() },
            )
        }
    }
}

@Composable
fun MainNavHost(
    navEventsViewModel: NavEventsViewModel = hiltViewModel(),
) {
    val navController = rememberNavController()

    LaunchedEffect(Unit) {
        navEventsViewModel.openChat.collect { chatId ->
            if (chatId.isNotBlank()) {
                navController.navigate(Routes.chat(chatId)) { launchSingleTop = true }
            }
        }
    }

    LaunchedEffect(Unit) {
        navEventsViewModel.observeIncomingCall().collect { session: CallSession? ->
            if (session == null) return@collect
            val myId = navEventsViewModel.currentUserId()
            val peerId = if (session.callerId == myId) session.calleeId else session.callerId
            val route = Routes.call(
                peerId = peerId,
                video = session.type == CallType.VIDEO,
                callId = session.id,
                incoming = true,
            )
            navController.navigate(route) { launchSingleTop = true }
        }
    }

    NavHost(
        navController = navController,
        startDestination = Routes.MAIN,
    ) {
        composable(Routes.MAIN) {
            MainScreen(
                onOpenChat = { navController.navigate(Routes.chat(it)) },
                onSearch = { navController.navigate(Routes.SEARCH) },
                onNewChat = { navController.navigate(Routes.NEW_CHAT) },
                onOpenArchived = { navController.navigate(Routes.ARCHIVED) },
                onStartCall = { peerId, video ->
                    navController.navigate(Routes.call(peerId, video))
                },
                onOpenCommunity = { navController.navigate(Routes.community(it)) },
                onNewCommunity = { navController.navigate(Routes.NEW_COMMUNITY) },
                onOpenUpdate = { navController.navigate(Routes.updateViewer(it)) },
                onNewUpdate = { navController.navigate(Routes.NEW_UPDATE) },
                onEditProfile = { navController.navigate(Routes.EDIT_PROFILE) },
                onPrivacySecurity = { navController.navigate(Routes.PRIVACY_SECURITY) },
                onSettings = { navController.navigate(Routes.SETTINGS) },
                onBlockedUsers = { navController.navigate(Routes.BLOCKED_USERS) },
            )
        }

        composable(
            route = Routes.CHAT,
            arguments = listOf(navArgument("chatId") { type = NavType.StringType }),
        ) {
            ChatScreen(
                onBack = { navController.popBackStack() },
                onOpenGroupInfo = { navController.navigate(Routes.groupInfo(it)) },
                onOpenUser = { navController.navigate(Routes.user(it)) },
                onCall = { peerId, video ->
                    navController.navigate(Routes.call(peerId, video))
                },
            )
        }

        composable(Routes.ARCHIVED) {
            ArchivedChatsScreen(
                onBack = { navController.popBackStack() },
                onOpenChat = { navController.navigate(Routes.chat(it)) },
            )
        }

        composable(Routes.SEARCH) {
            SearchScreen(
                onBack = { navController.popBackStack() },
                onOpenChat = { navController.navigate(Routes.chat(it)) },
                onOpenUser = { navController.navigate(Routes.user(it)) },
                onOpenCommunity = { navController.navigate(Routes.community(it)) },
            )
        }

        composable(Routes.NEW_CHAT) {
            NewChatScreen(
                onBack = { navController.popBackStack() },
                onOpenChat = { navController.navigate(Routes.chat(it)) },
                onOpenUser = { navController.navigate(Routes.user(it)) },
            )
        }

        composable(Routes.NEW_GROUP) {
            NewGroupScreen(
                onBack = { navController.popBackStack() },
                onCreated = { chatId ->
                    navController.navigate(Routes.chat(chatId)) {
                        popUpTo(Routes.NEW_GROUP) { inclusive = true }
                    }
                },
            )
        }

        composable(
            route = Routes.GROUP_INFO,
            arguments = listOf(navArgument("chatId") { type = NavType.StringType }),
        ) {
            GroupInfoScreen(
                onBack = { navController.popBackStack() },
                onOpenUser = { navController.navigate(Routes.user(it)) },
            )
        }

        composable(
            route = Routes.CALL,
            arguments = listOf(
                navArgument("peerId") { type = NavType.StringType },
                navArgument("video") {
                    type = NavType.BoolType
                    defaultValue = false
                },
                navArgument("callId") {
                    type = NavType.StringType
                    defaultValue = ""
                },
                navArgument("incoming") {
                    type = NavType.BoolType
                    defaultValue = false
                },
            ),
        ) {
            CallScreen(
                onBack = { navController.popBackStack() },
            )
        }

        composable(
            route = Routes.USER_PROFILE,
            arguments = listOf(navArgument("userId") { type = NavType.StringType }),
        ) {
            UserProfileScreen(
                onBack = { navController.popBackStack() },
                onOpenChat = { navController.navigate(Routes.chat(it)) },
                onCall = { peerId, video -> navController.navigate(Routes.call(peerId, video)) },
            )
        }

        composable(Routes.EDIT_PROFILE) {
            EditProfileScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onAppearance = { navController.navigate(Routes.APPEARANCE) },
                onNotifications = { navController.navigate(Routes.NOTIFICATION_SETTINGS) },
                onPrivacySecurity = { navController.navigate(Routes.PRIVACY_SECURITY) },
                onStorage = { navController.navigate(Routes.STORAGE_SETTINGS) },
                onSessions = { navController.navigate(Routes.ACTIVE_SESSIONS) },
                onBlockedUsers = { navController.navigate(Routes.BLOCKED_USERS) },
                onAbout = { navController.navigate(Routes.ABOUT_SETTINGS) },
            )
        }

        composable(Routes.APPEARANCE) {
            AppearanceScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.NOTIFICATION_SETTINGS) {
            NotificationSettingsScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.PRIVACY_SECURITY) {
            PrivacySecurityScreen(
                onBack = { navController.popBackStack() },
                onBlockedUsers = { navController.navigate(Routes.BLOCKED_USERS) },
            )
        }

        composable(Routes.STORAGE_SETTINGS) {
            StorageScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.ABOUT_SETTINGS) {
            AboutScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.BLOCKED_USERS) {
            BlockedUsersScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.ACTIVE_SESSIONS) {
            ActiveSessionsScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.NEW_COMMUNITY) {
            NewCommunityScreen(
                onBack = { navController.popBackStack() },
                onCreated = { id ->
                    navController.navigate(Routes.community(id)) {
                        popUpTo(Routes.NEW_COMMUNITY) { inclusive = true }
                    }
                },
            )
        }

        composable(
            route = Routes.COMMUNITY_DETAIL,
            arguments = listOf(navArgument("communityId") { type = NavType.StringType }),
        ) {
            CommunityDetailScreen(
                onBack = { navController.popBackStack() },
                onOpenChat = { navController.navigate(Routes.chat(it)) },
                onOpenUser = { navController.navigate(Routes.user(it)) },
            )
        }

        composable(Routes.NEW_UPDATE) {
            NewUpdateScreen(
                onBack = { navController.popBackStack() },
                onPosted = { navController.popBackStack() },
            )
        }

        composable(
            route = Routes.UPDATE_VIEWER,
            arguments = listOf(navArgument("updateId") { type = NavType.StringType }),
        ) {
            UpdateViewerScreen(
                onBack = { navController.popBackStack() },
                onOpenChat = { navController.navigate(Routes.chat(it)) },
            )
        }
    }
}
