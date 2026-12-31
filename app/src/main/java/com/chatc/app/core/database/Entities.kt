package com.chatc.app.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val fullName: String,
    val username: String,
    val email: String?,
    val photoUrl: String?,
    val about: String,
    val lastSeen: Long?,
    val isOnline: Boolean,
    val emailVerified: Boolean,
    val createdAt: Long,
    val privacyJson: String,
)

@Entity(tableName = "chats", indices = [Index("directKey"), Index("lastMessageAt")])
data class ChatEntity(
    @PrimaryKey val id: String,
    val type: String,
    val directKey: String?,
    val title: String?,
    val photoUrl: String?,
    val participantIdsJson: String,
    val adminIdsJson: String,
    val createdBy: String?,
    val description: String?,
    val announcement: String?,
    val inviteCode: String?,
    val lastMessageId: String?,
    val lastMessagePreview: String?,
    val lastMessageAt: Long,
    val lastMessageSenderId: String?,
    val lastMessageType: String?,
    val unreadCount: Int,
    val isPinned: Boolean,
    val isArchived: Boolean,
    val isMuted: Boolean,
    val typingUserIdsJson: String,
    val typingUpdatedAt: Long,
    val createdAt: Long,
)

@Entity(
    tableName = "messages",
    indices = [Index("chatId"), Index(value = ["chatId", "timestamp"]), Index("status")],
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val chatId: String,
    val senderId: String,
    val type: String,
    val text: String,
    val mediaUrl: String?,
    val localUri: String?,
    val fileName: String?,
    val fileSize: Long?,
    val durationMs: Long?,
    val mimeType: String?,
    val replyToId: String?,
    val replyPreview: String?,
    val forwardedFrom: String?,
    val isEdited: Boolean,
    val isDeletedForEveryone: Boolean,
    val reactionsJson: String,
    val isPinned: Boolean,
    val isStarred: Boolean,
    val timestamp: Long,
    val editedAt: Long?,
    val status: String,
    val readByJson: String,
    val uploadProgress: Int,
    val latitude: Double?,
    val longitude: Double?,
    val contactName: String?,
    val contactPhone: String?,
    val isDeletedForMe: Boolean,
)

@Entity(tableName = "call_logs", indices = [Index("timestamp")])
data class CallLogEntity(
    @PrimaryKey val id: String,
    val peerId: String,
    val peerName: String,
    val peerPhoto: String?,
    val type: String,
    val direction: String,
    val timestamp: Long,
    val durationSec: Long,
)

@Entity(tableName = "communities")
data class CommunityEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val photoUrl: String?,
    val adminIdsJson: String,
    val memberIdsJson: String,
    val groupIdsJson: String,
    val announcementGroupId: String?,
    val inviteCode: String?,
    val createdAt: Long,
)

@Entity(tableName = "updates", indices = [Index("expiresAt"), Index("authorId")])
data class UpdateEntity(
    @PrimaryKey val id: String,
    val authorId: String,
    val authorName: String,
    val authorPhoto: String?,
    val type: String,
    val text: String,
    val mediaUrl: String?,
    val backgroundColor: String?,
    val createdAt: Long,
    val expiresAt: Long,
    val viewerIdsJson: String,
    val reactionsJson: String,
)

@Entity(tableName = "contacts")
data class ContactEntity(
    @PrimaryKey val userId: String,
    val name: String,
    val username: String,
    val photoUrl: String?,
    val addedAt: Long,
)

@Entity(tableName = "blocked_users")
data class BlockedUserEntity(
    @PrimaryKey val userId: String,
    val blockedAt: Long,
)
