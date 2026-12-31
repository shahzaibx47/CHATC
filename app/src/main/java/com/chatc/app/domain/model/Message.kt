package com.chatc.app.domain.model

enum class MessageType { TEXT, IMAGE, VIDEO, VOICE, AUDIO, DOCUMENT, LOCATION, CONTACT }

enum class MessageStatus { PENDING, UPLOADING, SENT, DELIVERED, READ, FAILED }

data class Message(
    val id: String,
    val chatId: String,
    val senderId: String,
    val type: MessageType = MessageType.TEXT,
    val text: String = "",
    val mediaUrl: String? = null,
    val localUri: String? = null,
    val fileName: String? = null,
    val fileSize: Long? = null,
    val durationMs: Long? = null,
    val mimeType: String? = null,
    val replyToId: String? = null,
    val replyPreview: String? = null,
    val forwardedFrom: String? = null,
    val isEdited: Boolean = false,
    val isDeletedForEveryone: Boolean = false,
    val reactions: Map<String, List<String>> = emptyMap(),
    val isPinned: Boolean = false,
    val isStarred: Boolean = false,
    val timestamp: Long = 0L,
    val editedAt: Long? = null,
    val status: MessageStatus = MessageStatus.PENDING,
    val readBy: List<String> = emptyList(),
    val uploadProgress: Int = 0,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val contactName: String? = null,
    val contactPhone: String? = null,
    val isDeletedForMe: Boolean = false,
) {
    fun preview(): String = when {
        isDeletedForEveryone -> "This message was deleted"
        type == MessageType.TEXT -> text
        type == MessageType.IMAGE -> if (text.isNotBlank()) "\uD83D\uDCF7 $text" else "\uD83D\uDCF7 Photo"
        type == MessageType.VIDEO -> "\uD83C\uDFA5 Video"
        type == MessageType.VOICE -> "\uD83C\uDFA4 Voice message"
        type == MessageType.AUDIO -> "\uD83C\uDFB5 Audio"
        type == MessageType.DOCUMENT -> "\uD83D\uDCC4 ${fileName ?: "Document"}"
        type == MessageType.LOCATION -> "\uD83D\uDCCD Location"
        type == MessageType.CONTACT -> "\uD83D\uDC64 Contact"
        else -> text
    }

    fun isWithinDeleteWindow(now: Long = System.currentTimeMillis()): Boolean =
        now - timestamp <= 60 * 60 * 1000L
}
