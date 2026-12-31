package com.chatc.app.domain.model

enum class ChatType { DIRECT, GROUP }

data class Chat(
    val id: String,
    val type: ChatType,
    val title: String? = null,
    val photoUrl: String? = null,
    val participantIds: List<String> = emptyList(),
    val adminIds: List<String> = emptyList(),
    val createdBy: String? = null,
    val description: String? = null,
    val announcement: String? = null,
    val inviteCode: String? = null,
    val lastMessageId: String? = null,
    val lastMessagePreview: String? = null,
    val lastMessageAt: Long = 0L,
    val lastMessageSenderId: String? = null,
    val lastMessageType: MessageType? = null,
    val unreadCount: Int = 0,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isMuted: Boolean = false,
    val typingUserIds: List<String> = emptyList(),
    val createdAt: Long = 0L,
) {
    /** For DIRECT chats the peer is the other participant. */
    fun peerId(currentUserId: String): String? =
        participantIds.firstOrNull { it != currentUserId } ?: participantIds.firstOrNull()

    fun isAdmin(userId: String): Boolean = adminIds.contains(userId)
}
