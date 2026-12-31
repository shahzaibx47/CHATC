package com.chatc.app.core.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.chatc.app.MainActivity
import com.chatc.app.R
import com.chatc.app.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
) {
    fun createChannels() {
        val manager = context.getSystemService(NotificationManager::class.java)

        val messages = NotificationChannel(
            CHANNEL_MESSAGES,
            "Messages",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "New direct and group messages"
            enableVibration(true)
        }

        val calls = NotificationChannel(
            CHANNEL_CALLS,
            "Calls",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Incoming and missed calls"
            enableVibration(true)
        }

        val updates = NotificationChannel(
            CHANNEL_UPDATES,
            "Updates",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Status updates and community announcements"
        }

        manager.createNotificationChannels(listOf(messages, calls, updates))
    }

    suspend fun showMessageNotification(
        chatId: String,
        title: String,
        body: String,
        isGroup: Boolean = false,
    ) {
        val settings = settingsRepository.settings.first()
        if (isGroup && !settings.groupNotifications) return
        if (chatId in mutedChatIds) return

        val content = when {
            settings.lockScreenPrivacy -> "New message"
            settings.notificationPreview -> body
            else -> "You have a new message"
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_MESSAGES)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(content)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setSilent(!settings.messageSound)
            .setContentIntent(chatPendingIntent(chatId))
            .build()
        post(chatId.hashCode(), notification)
    }

    suspend fun showIncomingCallNotification(callerName: String, callId: String, isVideo: Boolean) {
        val settings = settingsRepository.settings.first()
        val notification = NotificationCompat.Builder(context, CHANNEL_CALLS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(if (isVideo) "Incoming video call" else "Incoming audio call")
            .setContentText(if (settings.lockScreenPrivacy) "CHATC call" else callerName)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setOngoing(true)
            .setAutoCancel(true)
            .setSilent(!settings.callSound)
            .setContentIntent(chatPendingIntent(null))
            .build()
        post(callId.hashCode(), notification)
    }

    suspend fun showMissedCallNotification(callerName: String, callId: String) {
        val settings = settingsRepository.settings.first()
        val notification = NotificationCompat.Builder(context, CHANNEL_CALLS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Missed call")
            .setContentText(if (settings.lockScreenPrivacy) "Tap to open CHATC" else "Missed call from $callerName")
            .setAutoCancel(true)
            .setContentIntent(chatPendingIntent(null))
            .build()
        post(callId.hashCode(), notification)
    }

    suspend fun showUpdateNotification(title: String, body: String) {
        val settings = settingsRepository.settings.first()
        val notification = NotificationCompat.Builder(context, CHANNEL_UPDATES)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(if (settings.notificationPreview) body else "You have a new update")
            .setAutoCancel(true)
            .setContentIntent(chatPendingIntent(null))
            .build()
        post(title.hashCode(), notification)
    }

    fun cancelMessageNotification(chatId: String) {
        NotificationManagerCompat.from(context).cancel(chatId.hashCode())
    }

    /** Chats muted by the user (kept in sync by ChatRepository). */
    val mutedChatIds: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()

    private fun chatPendingIntent(chatId: String?): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (chatId != null) putExtra(EXTRA_OPEN_CHAT, chatId)
        }
        return PendingIntent.getActivity(
            context,
            chatId?.hashCode() ?: 0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun post(id: Int, notification: Notification) {
        runCatching {
            NotificationManagerCompat.from(context).notify(id, notification)
        }
    }

    companion object {
        const val CHANNEL_MESSAGES = "chatc_messages"
        const val CHANNEL_CALLS = "chatc_calls"
        const val CHANNEL_UPDATES = "chatc_updates"
        const val EXTRA_OPEN_CHAT = "extra_open_chat"
    }
}
