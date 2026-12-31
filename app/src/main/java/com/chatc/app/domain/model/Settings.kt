package com.chatc.app.domain.model

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class ChatWallpaper { DEFAULT, DOTS, GRADIENT, SOLID }

enum class BubbleStyle { DEFAULT, OCEAN, FOREST }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val wallpaper: ChatWallpaper = ChatWallpaper.DEFAULT,
    val bubbleStyle: BubbleStyle = BubbleStyle.DEFAULT,
    val messageSound: Boolean = true,
    val callSound: Boolean = true,
    val groupNotifications: Boolean = true,
    val notificationPreview: Boolean = true,
    val lockScreenPrivacy: Boolean = false,
    val autoDownloadWifi: Boolean = true,
    val autoDownloadCellular: Boolean = false,
    val appLockEnabled: Boolean = false,
    val analyticsOptIn: Boolean = false,
    val rememberSession: Boolean = true,
)
