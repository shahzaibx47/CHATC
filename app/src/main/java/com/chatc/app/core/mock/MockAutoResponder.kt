package com.chatc.app.core.mock

import com.chatc.app.core.database.ChatDao
import com.chatc.app.core.database.MessageDao
import com.chatc.app.core.database.MessageEntity
import com.chatc.app.core.database.UserDao
import com.chatc.app.core.notifications.NotificationHelper
import com.chatc.app.di.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MockAutoResponder @Inject constructor(
    @ApplicationScope private val scope: CoroutineScope,
    private val chatDao: ChatDao,
    private val messageDao: MessageDao,
    private val userDao: UserDao,
    private val notificationHelper: NotificationHelper,
) {

    fun triggerReplyIfNeeded(chatId: String, text: String, myId: String) {
        scope.launch(Dispatchers.IO) {
            runCatching {
                val chat = chatDao.getChat(chatId) ?: return@launch

                // Determine peer to reply
                val peerId = if (chat.type == "DIRECT") {
                    chat.directKey ?: return@launch
                } else {
                    // In a group, pick a respondent other than current user
                    val participants = chat.participantIdsJson
                        .replace("[", "").replace("]", "").replace("\"", "")
                        .split(",").map { it.trim() }
                        .filter { it.isNotBlank() && it != myId }
                    if (participants.isEmpty()) "mock_user_sophia" else participants.random()
                }

                val peerUser = userDao.getUser(peerId)
                val peerName = peerUser?.fullName ?: "Teammate"

                // 1. Delivery Phase (~400ms): SENT (single tick) -> DELIVERED (double tick)
                delay(400L)
                messageDao.updateStatusForSender(chatId, myId, "DELIVERED")

                // 2. Read & Typing Phase (~400ms): DELIVERED (double tick) -> READ (double blue tick) + typing indicator
                delay(400L)
                chatDao.updateTyping(chatId, "[\"$peerId\"]", System.currentTimeMillis())
                messageDao.updateStatusForSender(chatId, myId, "READ")

                // 3. Typing duration (~1.0s)
                delay(1000L)

                // Clear typing status
                chatDao.updateTyping(chatId, "[]", System.currentTimeMillis())

                // 4. Generate professional response
                val responseText = generateProfessionalResponse(text, peerName, peerId)
                val now = System.currentTimeMillis()
                val replyMsgId = UUID.randomUUID().toString()

                val replyEntity = MessageEntity(
                    id = replyMsgId,
                    chatId = chatId,
                    senderId = peerId,
                    type = "TEXT",
                    text = responseText,
                    mediaUrl = null,
                    localUri = null,
                    fileName = null,
                    fileSize = null,
                    durationMs = null,
                    mimeType = null,
                    replyToId = null,
                    replyPreview = null,
                    forwardedFrom = null,
                    isEdited = false,
                    isDeletedForEveryone = false,
                    reactionsJson = "{}",
                    isPinned = false,
                    isStarred = false,
                    timestamp = now,
                    editedAt = null,
                    status = "READ",
                    readByJson = "[\"$peerId\", \"$myId\"]",
                    uploadProgress = 100,
                    latitude = null,
                    longitude = null,
                    contactName = null,
                    contactPhone = null,
                    isDeletedForMe = false,
                )

                // Save message and update chat
                messageDao.upsert(replyEntity)
                chatDao.updateLastMessage(
                    chatId = chatId,
                    messageId = replyMsgId,
                    preview = responseText,
                    timestamp = now,
                    senderId = peerId,
                    type = "TEXT",
                )

                // Show notification if applicable
                runCatching {
                    notificationHelper.showMessageNotification(
                        chatId = chatId,
                        title = peerName,
                        body = responseText,
                        isGroup = chat.type == "GROUP",
                    )
                }
            }
        }
    }

    private fun generateProfessionalResponse(input: String, peerName: String, peerId: String): String {
        val lower = input.lowercase().trim()
        return when {
            lower.contains("hi") || lower.contains("hello") || lower.contains("hey") || lower.contains("assalam") || lower.contains("greetings") -> {
                when (peerId) {
                    "mock_user_sophia" -> "Hey! Hope you're having a productive day. How is the architecture coming along?"
                    "mock_user_alex" -> "Hi there! Good to connect. How can I help with the product roadmap?"
                    "mock_user_marcus" -> "Hey! Hope you're doing great. Did you have a chance to check the latest Figma components?"
                    else -> "Hi $peerName! Hope you're having a great day. How can I assist you?"
                }
            }
            lower.contains("code") || lower.contains("pr") || lower.contains("repo") || lower.contains("git") || lower.contains("api") || lower.contains("bug") || lower.contains("fix") || lower.contains("build") -> {
                "Thanks for the update! I reviewed the PR and everything looks clean. All CI tests passed, so it's ready to merge. 🚀"
            }
            lower.contains("call") || lower.contains("meeting") || lower.contains("zoom") || lower.contains("time") || lower.contains("sync") || lower.contains("today") || lower.contains("tomorrow") || lower.contains("schedule") -> {
                "Sure thing! I'm free for a quick sync at 2:00 PM today. Let me know if that time works for you."
            }
            lower.contains("ui") || lower.contains("design") || lower.contains("figma") || lower.contains("screen") || lower.contains("theme") || lower.contains("color") || lower.contains("layout") -> {
                "The UI layout looks very sleek and modern! Spacing, contrast, and component hierarchy look spot on. ✨"
            }
            lower.contains("thanks") || lower.contains("thank you") || lower.contains("thx") || lower.contains("shukriya") -> {
                "You're very welcome! Always happy to help. Let me know if you need anything else."
            }
            lower.contains("?") -> {
                "Great question! I'm reviewing the specifications right now and will send over detailed notes shortly."
            }
            else -> {
                "Got it! Thanks for sending this over. I've noted down the details and will follow up with you shortly."
            }
        }
    }
}
