package com.chatc.app.core.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// ---- CHATC brand palette ----
val BrandPrimary = Color(0xFF5145D9)
val BrandSecondary = Color(0xFF8B5CF6)
val BrandBackground = Color(0xFF0B1020)
val BrandSurface = Color(0xFF171E30)
val BrandTextPrimary = Color(0xFFF8FAFC)
val BrandTextSecondary = Color(0xFF94A3B8)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF8B85FA),
    onPrimary = Color(0xFF1A1450),
    primaryContainer = BrandPrimary,
    onPrimaryContainer = BrandTextPrimary,
    secondary = Color(0xFFB39CFB),
    onSecondary = Color(0xFF2A1A5E),
    secondaryContainer = Color(0xFF352B6B),
    onSecondaryContainer = Color(0xFFE9E2FF),
    tertiary = Color(0xFF7DD3FC),
    background = BrandBackground,
    onBackground = BrandTextPrimary,
    surface = BrandSurface,
    onSurface = BrandTextPrimary,
    surfaceVariant = Color(0xFF1F2740),
    onSurfaceVariant = BrandTextSecondary,
    surfaceContainerLowest = Color(0xFF0E1426),
    surfaceContainerLow = Color(0xFF131A2C),
    surfaceContainer = BrandSurface,
    surfaceContainerHigh = Color(0xFF1C2338),
    surfaceContainerHighest = Color(0xFF232B44),
    outline = Color(0xFF313B57),
    outlineVariant = Color(0xFF263050),
    error = Color(0xFFEF4444),
    onError = Color.White,
    errorContainer = Color(0xFF4A1D1D),
    onErrorContainer = Color(0xFFFECACA),
    inverseSurface = BrandTextPrimary,
    inverseOnSurface = BrandBackground,
)

private val LightColorScheme = lightColorScheme(
    primary = BrandPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE6E3FF),
    onPrimaryContainer = Color(0xFF1A1450),
    secondary = Color(0xFF7C3AED),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE5FF),
    onSecondaryContainer = Color(0xFF2A1A5E),
    tertiary = Color(0xFF0284C7),
    background = Color(0xFFF5F6FB),
    onBackground = Color(0xFF0F172A),
    surface = Color.White,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFEDF0F7),
    onSurfaceVariant = Color(0xFF64748B),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF9FAFD),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFF1F3F9),
    surfaceContainerHighest = Color(0xFFE9ECF5),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    inverseSurface = Color(0xFF1E293B),
    inverseOnSurface = Color(0xFFF8FAFC),
)

@Immutable
data class ChatcColors(
    val isDark: Boolean,
    val brandPrimary: Color,
    val brandSecondary: Color,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val outline: Color,
    val online: Color,
    val unreadBadge: Color,
    val danger: Color,
    val success: Color,
    val warning: Color,
    val bubbleOwn: Color,
    val bubbleOwnText: Color,
    val bubbleOther: Color,
    val bubbleOtherText: Color,
    val bubbleReply: Color,
    val bubbleMeta: Color,
    val wallpaperBg: Color,
    val wallpaperAccent: Color,
    val inputBar: Color,
    val overlay: Color,
)

private val DarkChatcColors = ChatcColors(
    isDark = true,
    brandPrimary = BrandPrimary,
    brandSecondary = BrandSecondary,
    background = BrandBackground,
    surface = BrandSurface,
    surfaceElevated = Color(0xFF1E263C),
    textPrimary = BrandTextPrimary,
    textSecondary = BrandTextSecondary,
    outline = Color(0xFF2B3552),
    online = Color(0xFF34D399),
    unreadBadge = BrandPrimary,
    danger = Color(0xFFEF4444),
    success = Color(0xFF22C55E),
    warning = Color(0xFFF59E0B),
    bubbleOwn = BrandPrimary,
    bubbleOwnText = Color(0xFFF8FAFC),
    bubbleOther = Color(0xFF1E263C),
    bubbleOtherText = BrandTextPrimary,
    bubbleReply = Color(0xFF232C46),
    bubbleMeta = Color(0xFF94A3B8),
    wallpaperBg = BrandBackground,
    wallpaperAccent = Color(0x14FFFFFF),
    inputBar = Color(0xFF141B2E),
    overlay = Color(0x99000000),
)

private val LightChatcColors = ChatcColors(
    isDark = false,
    brandPrimary = BrandPrimary,
    brandSecondary = BrandSecondary,
    background = Color(0xFFF5F6FB),
    surface = Color.White,
    surfaceElevated = Color.White,
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF64748B),
    outline = Color(0xFFE2E8F0),
    online = Color(0xFF16A34A),
    unreadBadge = BrandPrimary,
    danger = Color(0xFFDC2626),
    success = Color(0xFF16A34A),
    warning = Color(0xFFD97706),
    bubbleOwn = BrandPrimary,
    bubbleOwnText = Color.White,
    bubbleOther = Color(0xFFEEF1F8),
    bubbleOtherText = Color(0xFF0F172A),
    bubbleReply = Color(0xFFE3E8F4),
    bubbleMeta = Color(0xFF64748B),
    wallpaperBg = Color(0xFFF5F6FB),
    wallpaperAccent = Color(0x140B1020),
    inputBar = Color.White,
    overlay = Color(0x66000000),
)

val LocalChatcColors = staticCompositionLocalOf { DarkChatcColors }

val ChatcDarkColorScheme = DarkColorScheme
val ChatcLightColorScheme = LightColorScheme
val ChatcDarkColors = DarkChatcColors
val ChatcLightColors = LightChatcColors
