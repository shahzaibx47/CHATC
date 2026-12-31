package com.chatc.app.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import com.chatc.app.domain.model.BubbleStyle
import com.chatc.app.domain.model.ThemeMode

/** Convenience accessor: `ChatcTheme.colors` */
object ChatcTheme {
    val colors: ChatcColors
        @Composable
        @ReadOnlyComposable
        get() = LocalChatcColors.current
}

@Composable
fun ChatcTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    bubbleStyle: BubbleStyle = BubbleStyle.DEFAULT,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = if (darkTheme) ChatcDarkColorScheme else ChatcLightColorScheme
    val base = if (darkTheme) ChatcDarkColors else ChatcLightColors
    val custom = when (bubbleStyle) {
        BubbleStyle.DEFAULT -> base
        BubbleStyle.OCEAN -> base.copy(bubbleOwn = Color(0xFF1D6FE0))
        BubbleStyle.FOREST -> base.copy(bubbleOwn = Color(0xFF0E8A63))
    }
    CompositionLocalProvider(LocalChatcColors provides custom) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ChatcTypography,
            shapes = ChatcShapes,
            content = content,
        )
    }
}
