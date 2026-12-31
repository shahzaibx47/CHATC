package com.chatc.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.chatc.app.core.designsystem.theme.ChatcTheme
import com.chatc.app.core.navigation.ChatcRoot
import com.chatc.app.core.notifications.NavigationBus
import com.chatc.app.core.notifications.NotificationHelper
import com.chatc.app.domain.repository.UserRepository
import com.chatc.app.feature.main.MainViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject lateinit var navigationBus: NavigationBus
    @Inject lateinit var userRepository: UserRepository

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* Result is respected by Android; notification settings screen shows guidance. */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        requestNotificationPermissionIfNeeded()

        setContent {
            val viewModel: MainViewModel = hiltViewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            ChatcTheme(
                themeMode = settings.themeMode,
                bubbleStyle = settings.bubbleStyle,
            ) {
                ChatcRoot(viewModel = viewModel)
            }
        }
    }


    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch {
            runCatching {
                userRepository.setOnline(true)
                userRepository.touchLastSeen()
            }
        }
    }

    override fun onStop() {
        super.onStop()
        lifecycleScope.launch {
            runCatching {
                userRepository.setOnline(false)
                userRepository.touchLastSeen()
            }
        }
    }

    private fun handleIntent(intent: Intent?) {
        val chatId = intent?.getStringExtra(NotificationHelper.EXTRA_OPEN_CHAT)
        if (!chatId.isNullOrBlank()) {
            navigationBus.requestOpenChat(chatId)
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
