package com.chatc.app.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BubbleChart
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.chatc.app.core.designsystem.components.ChatcTopBar
import com.chatc.app.core.designsystem.components.OptionSheet
import com.chatc.app.core.designsystem.components.SettingRow
import com.chatc.app.core.designsystem.components.SheetOption
import com.chatc.app.core.designsystem.theme.ChatcTheme
import com.chatc.app.domain.model.AppSettings
import com.chatc.app.domain.model.BubbleStyle
import com.chatc.app.domain.model.ChatWallpaper
import com.chatc.app.domain.model.ThemeMode
import com.chatc.app.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppearanceViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.update { it.copy(themeMode = mode) } }
    }

    fun setWallpaper(wallpaper: ChatWallpaper) {
        viewModelScope.launch { settingsRepository.update { it.copy(wallpaper = wallpaper) } }
    }

    fun setBubbleStyle(style: BubbleStyle) {
        viewModelScope.launch { settingsRepository.update { it.copy(bubbleStyle = style) } }
    }
}

private fun themeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> "System default"
    ThemeMode.LIGHT -> "Light"
    ThemeMode.DARK -> "Dark"
}

private fun wallpaperLabel(w: ChatWallpaper): String = when (w) {
    ChatWallpaper.DEFAULT -> "Default"
    ChatWallpaper.DOTS -> "Dots"
    ChatWallpaper.GRADIENT -> "Gradient"
    ChatWallpaper.SOLID -> "Solid"
}

private fun bubbleLabel(b: BubbleStyle): String = when (b) {
    BubbleStyle.DEFAULT -> "Brand purple"
    BubbleStyle.OCEAN -> "Ocean"
    BubbleStyle.FOREST -> "Forest"
}

@Composable
fun AppearanceScreen(
    onBack: () -> Unit,
    viewModel: AppearanceViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val colors = ChatcTheme.colors
    var sheet by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ChatcTopBar(
                title = "Appearance",
                subtitle = "Make CHATC look how you like",
                onBack = onBack,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
            ) {
                Column {
                    SettingRow(
                        icon = Icons.Outlined.DarkMode,
                        title = "Theme",
                        subtitle = "Dark, light or follow system",
                        trailingText = themeLabel(settings.themeMode),
                        onClick = { sheet = "theme" },
                    )
                    SettingRow(
                        icon = Icons.Outlined.Wallpaper,
                        title = "Chat wallpaper",
                        subtitle = "Background behind your messages",
                        trailingText = wallpaperLabel(settings.wallpaper),
                        onClick = { sheet = "wallpaper" },
                    )
                    SettingRow(
                        icon = Icons.Outlined.BubbleChart,
                        title = "Bubble style",
                        subtitle = "Colour of your sent messages",
                        trailingText = bubbleLabel(settings.bubbleStyle),
                        onClick = { sheet = "bubble" },
                        showDivider = false,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "Changes apply instantly across the app.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    when (sheet) {
        "theme" -> {
            val options = ThemeMode.entries
            OptionSheet(
                options = options.map { SheetOption(label = themeLabel(it)) },
                onDismiss = { sheet = null },
                onSelect = { index ->
                    sheet = null
                    viewModel.setTheme(options[index])
                },
                title = "Theme",
            )
        }
        "wallpaper" -> {
            val options = ChatWallpaper.entries
            OptionSheet(
                options = options.map { SheetOption(label = wallpaperLabel(it)) },
                onDismiss = { sheet = null },
                onSelect = { index ->
                    sheet = null
                    viewModel.setWallpaper(options[index])
                },
                title = "Chat wallpaper",
            )
        }
        "bubble" -> {
            val options = BubbleStyle.entries
            OptionSheet(
                options = options.map { SheetOption(label = bubbleLabel(it)) },
                onDismiss = { sheet = null },
                onSelect = { index ->
                    sheet = null
                    viewModel.setBubbleStyle(options[index])
                },
                title = "Bubble style",
            )
        }
    }
}
