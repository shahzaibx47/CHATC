package com.chatc.app.core.datastore

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.chatc.app.domain.model.AppSettings
import com.chatc.app.domain.model.BubbleStyle
import com.chatc.app.domain.model.ChatWallpaper
import com.chatc.app.domain.model.ThemeMode
import com.chatc.app.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore by preferencesDataStore(name = "chatc_settings")

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : SettingsRepository {

    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val WALLPAPER = stringPreferencesKey("chat_wallpaper")
        val BUBBLE = stringPreferencesKey("bubble_style")
        val MESSAGE_SOUND = booleanPreferencesKey("message_sound")
        val CALL_SOUND = booleanPreferencesKey("call_sound")
        val GROUP_NOTIFICATIONS = booleanPreferencesKey("group_notifications")
        val NOTIFICATION_PREVIEW = booleanPreferencesKey("notification_preview")
        val LOCK_SCREEN_PRIVACY = booleanPreferencesKey("lock_screen_privacy")
        val AUTO_DOWNLOAD_WIFI = booleanPreferencesKey("auto_download_wifi")
        val AUTO_DOWNLOAD_CELLULAR = booleanPreferencesKey("auto_download_cellular")
        val APP_LOCK = booleanPreferencesKey("app_lock_enabled")
        val ANALYTICS_OPT_IN = booleanPreferencesKey("analytics_opt_in")
        val REMEMBER_SESSION = booleanPreferencesKey("remember_session")
    }

    override val settings: Flow<AppSettings> = context.settingsDataStore.data.map { it.toSettings() }

    override suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.settingsDataStore.edit { prefs ->
            val updated = transform(prefs.toSettings())
            prefs[Keys.THEME] = updated.themeMode.name
            prefs[Keys.WALLPAPER] = updated.wallpaper.name
            prefs[Keys.BUBBLE] = updated.bubbleStyle.name
            prefs[Keys.MESSAGE_SOUND] = updated.messageSound
            prefs[Keys.CALL_SOUND] = updated.callSound
            prefs[Keys.GROUP_NOTIFICATIONS] = updated.groupNotifications
            prefs[Keys.NOTIFICATION_PREVIEW] = updated.notificationPreview
            prefs[Keys.LOCK_SCREEN_PRIVACY] = updated.lockScreenPrivacy
            prefs[Keys.AUTO_DOWNLOAD_WIFI] = updated.autoDownloadWifi
            prefs[Keys.AUTO_DOWNLOAD_CELLULAR] = updated.autoDownloadCellular
            prefs[Keys.APP_LOCK] = updated.appLockEnabled
            prefs[Keys.ANALYTICS_OPT_IN] = updated.analyticsOptIn
            prefs[Keys.REMEMBER_SESSION] = updated.rememberSession
        }
    }

    private fun Preferences.toSettings(): AppSettings = AppSettings(
        themeMode = enumOrDefault(this[Keys.THEME], ThemeMode.SYSTEM),
        wallpaper = enumOrDefault(this[Keys.WALLPAPER], ChatWallpaper.DEFAULT),
        bubbleStyle = enumOrDefault(this[Keys.BUBBLE], BubbleStyle.DEFAULT),
        messageSound = this[Keys.MESSAGE_SOUND] ?: true,
        callSound = this[Keys.CALL_SOUND] ?: true,
        groupNotifications = this[Keys.GROUP_NOTIFICATIONS] ?: true,
        notificationPreview = this[Keys.NOTIFICATION_PREVIEW] ?: true,
        lockScreenPrivacy = this[Keys.LOCK_SCREEN_PRIVACY] ?: false,
        autoDownloadWifi = this[Keys.AUTO_DOWNLOAD_WIFI] ?: true,
        autoDownloadCellular = this[Keys.AUTO_DOWNLOAD_CELLULAR] ?: false,
        appLockEnabled = this[Keys.APP_LOCK] ?: false,
        analyticsOptIn = this[Keys.ANALYTICS_OPT_IN] ?: false,
        rememberSession = this[Keys.REMEMBER_SESSION] ?: true,
    )

    private inline fun <reified T : Enum<T>> enumOrDefault(value: String?, default: T): T =
        value?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: default
}
