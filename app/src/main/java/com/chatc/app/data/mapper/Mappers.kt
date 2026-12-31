
package com.chatc.app.data.mapper

import com.chatc.app.core.database.CallLogEntity
import com.chatc.app.core.database.ChatEntity
import com.chatc.app.core.database.CommunityEntity
import com.chatc.app.core.database.ContactEntity
import com.chatc.app.core.database.MessageEntity
import com.chatc.app.core.database.UpdateEntity
import com.chatc.app.core.database.UserEntity
import com.chatc.app.domain.model.CallDirection
import com.chatc.app.domain.model.CallLog
import com.chatc.app.domain.model.CallType
import com.chatc.app.domain.model.Chat
import com.chatc.app.domain.model.ChatType
import com.chatc.app.domain.model.Community
import com.chatc.app.domain.model.Contact
import com.chatc.app.domain.model.Message
import com.chatc.app.domain.model.MessageStatus
import com.chatc.app.domain.model.MessageType
import com.chatc.app.domain.model.PrivacySettings
import com.chatc.app.domain.model.Update
import com.chatc.app.domain.model.UpdateType
import com.chatc.app.domain.model.User
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

// -----------------------------------------------------------------------------
// Timestamp Helper
// -----------------------------------------------------------------------------

private fun String?.toEpochMillisOrNull(): Long? {
    if (this.isNullOrBlank()) return null

    return runCatching {
        java.time.Instant.parse(this).toEpochMilli()
    }.getOrNull()
}

// -----------------------------------------------------------------------------
// JSON Codec
// -----------------------------------------------------------------------------

object JsonCodec {

    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun stringList(raw: String?): List<String> =
        runCatching {
            json.decodeFromString<List<String>>(raw ?: "[]")
        }.getOrDefault(emptyList())

    fun encodeStringList(list: List<String>): String =
        json.encodeToString(list)

    fun reactions(raw: String?): Map<String, List<String>> =
        runCatching {
            json.decodeFromString<Map<String, List<String>>>(raw ?: "{}")
        }.getOrDefault(emptyMap())

    fun encodeReactions(map: Map<String, List<String>>): String =
        json.encodeToString(map)

    fun privacy(raw: String?): PrivacySettings =
        runCatching {
            json.decodeFromString<PrivacySettings>(raw ?: "{}")
        }.getOrDefault(PrivacySettings())

    fun encodePrivacy(value: PrivacySettings): String =
        json.encodeToString(value)
}

// -----------------------------------------------------------------------------
// Direct Chat Key
// -----------------------------------------------------------------------------

fun directKey(a: String, b: String): String =
    listOf(a, b).sorted().joinToString("__")

// -----------------------------------------------------------------------------
// User Entity Mappers
// -----------------------------------------------------------------------------

fun UserEntity.toDomain(): User = User(
    id = id,
    fullName = fullName,
    username = username,
    email = email,
    photoUrl = photoUrl,
    about = about,
    lastSeen = lastSeen,
    isOnline = isOnline,
    emailVerified = emailVerified,
    createdAt = createdAt,
    privacy = JsonCodec.privacy(privacyJson)
)

fun User.toEntity(): UserEntity = UserEntity(
    id = id,
    fullName = fullName,
    username = username,
    email = email,
    photoUrl = photoUrl,
    about = about,
    lastSeen = lastSeen,
    isOnline = isOnline,
    emailVerified = emailVerified,
    createdAt = createdAt,
    privacyJson = JsonCodec.encodePrivacy(privacy)
)

// -----------------------------------------------------------------------------
// Chat Entity Mappers
// -----------------------------------------------------------------------------

fun ChatEntity.toDomain(): Chat = Chat(
    id = id,
    type = runCatching {
        ChatType.valueOf(type)
    }.getOrDefault(ChatType.DIRECT),
    title = title,
    photoUrl = photoUrl,
    participantIds = JsonCodec.stringList(participantIdsJson),
    adminIds = JsonCodec.stringList(adminIdsJson),
    createdBy = createdBy,
    description = description,
    announcement = announcement,
    inviteCode = inviteCode,
    lastMessageId = lastMessageId,
    lastMessagePreview = lastMessagePreview,
    lastMessageAt = lastMessageAt,
    lastMessageSenderId = lastMessageSenderId,
    lastMessageType = lastMessageType?.let {
        runCatching {
            MessageType.valueOf(it)
        }.getOrNull()
    },
    unreadCount = unreadCount,
    isPinned = isPinned,
    isArchived = isArchived,
    isMuted = isMuted,
    typingUserIds = JsonCodec.stringList(typingUserIdsJson),
    createdAt = createdAt
)

fun Chat.toEntity(): ChatEntity = ChatEntity(
    id = id,
    type = type.name,
    directKey = if (
        type == ChatType.DIRECT && participantIds.size == 2
    ) {
        directKey(participantIds[0], participantIds[1])
    } else {
        null
    },
    title = title,
    photoUrl = photoUrl,
    participantIdsJson = JsonCodec.encodeStringList(participantIds),
    adminIdsJson = JsonCodec.encodeStringList(adminIds),
    createdBy = createdBy,
    description = description,
    announcement = announcement,
    inviteCode = inviteCode,
    lastMessageId = lastMessageId,
    lastMessagePreview = lastMessagePreview,
    lastMessageAt = lastMessageAt,
    lastMessageSenderId = lastMessageSenderId,
    lastMessageType = lastMessageType?.name,
    unreadCount = unreadCount,
    isPinned = isPinned,
    isArchived = isArchived,
    isMuted = isMuted,
    typingUserIdsJson = JsonCodec.encodeStringList(typingUserIds),
    typingUpdatedAt = 0L,
    createdAt = createdAt
)

// -----------------------------------------------------------------------------
// Message Entity Mappers
// -----------------------------------------------------------------------------

fun MessageEntity.toDomain(): Message = Message(
    id = id,
    chatId = chatId,
    senderId = senderId,
    type = runCatching {
        MessageType.valueOf(type)
    }.getOrDefault(MessageType.TEXT),
    text = text,
    mediaUrl = mediaUrl,
    localUri = localUri,
    fileName = fileName,
    fileSize = fileSize,
    durationMs = durationMs,
    mimeType = mimeType,
    replyToId = replyToId,
    replyPreview = replyPreview,
    forwardedFrom = forwardedFrom,
    isEdited = isEdited,
    isDeletedForEveryone = isDeletedForEveryone,
    reactions = JsonCodec.reactions(reactionsJson),
    isPinned = isPinned,
    isStarred = isStarred,
    timestamp = timestamp,
    editedAt = editedAt,
    status = runCatching {
        MessageStatus.valueOf(status)
    }.getOrDefault(MessageStatus.PENDING),
    readBy = JsonCodec.stringList(readByJson),
    uploadProgress = uploadProgress,
    latitude = latitude,
    longitude = longitude,
    contactName = contactName,
    contactPhone = contactPhone,
    isDeletedForMe = isDeletedForMe
)

fun Message.toEntity(): MessageEntity = MessageEntity(
    id = id,
    chatId = chatId,
    senderId = senderId,
    type = type.name,
    text = text,
    mediaUrl = mediaUrl,
    localUri = localUri,
    fileName = fileName,
    fileSize = fileSize,
    durationMs = durationMs,
    mimeType = mimeType,
    replyToId = replyToId,
    replyPreview = replyPreview,
    forwardedFrom = forwardedFrom,
    isEdited = isEdited,
    isDeletedForEveryone = isDeletedForEveryone,
    reactionsJson = JsonCodec.encodeReactions(reactions),
    isPinned = isPinned,
    isStarred = isStarred,
    timestamp = timestamp,
    editedAt = editedAt,
    status = status.name,
    readByJson = JsonCodec.encodeStringList(readBy),
    uploadProgress = uploadProgress,
    latitude = latitude,
    longitude = longitude,
    contactName = contactName,
    contactPhone = contactPhone,
    isDeletedForMe = isDeletedForMe
)

// -----------------------------------------------------------------------------
// Call Log Entity Mappers
// -----------------------------------------------------------------------------

fun CallLogEntity.toDomain(): CallLog = CallLog(
    id = id,
    peerId = peerId,
    peerName = peerName,
    peerPhoto = peerPhoto,
    type = runCatching {
        CallType.valueOf(type)
    }.getOrDefault(CallType.AUDIO),
    direction = runCatching {
        CallDirection.valueOf(direction)
    }.getOrDefault(CallDirection.OUTGOING),
    timestamp = timestamp,
    durationSec = durationSec
)

fun CallLog.toEntity(): CallLogEntity = CallLogEntity(
    id = id,
    peerId = peerId,
    peerName = peerName,
    peerPhoto = peerPhoto,
    type = type.name,
    direction = direction.name,
    timestamp = timestamp,
    durationSec = durationSec
)

// -----------------------------------------------------------------------------
// Community Entity Mappers
// -----------------------------------------------------------------------------

fun CommunityEntity.toDomain(): Community = Community(
    id = id,
    name = name,
    description = description,
    photoUrl = photoUrl,
    adminIds = JsonCodec.stringList(adminIdsJson),
    memberIds = JsonCodec.stringList(memberIdsJson),
    groupIds = JsonCodec.stringList(groupIdsJson),
    announcementGroupId = announcementGroupId,
    inviteCode = inviteCode,
    createdAt = createdAt
)

fun Community.toEntity(): CommunityEntity = CommunityEntity(
    id = id,
    name = name,
    description = description,
    photoUrl = photoUrl,
    adminIdsJson = JsonCodec.encodeStringList(adminIds),
    memberIdsJson = JsonCodec.encodeStringList(memberIds),
    groupIdsJson = JsonCodec.encodeStringList(groupIds),
    announcementGroupId = announcementGroupId,
    inviteCode = inviteCode,
    createdAt = createdAt
)

// -----------------------------------------------------------------------------
// Update Entity Mappers
// -----------------------------------------------------------------------------

fun UpdateEntity.toDomain(): Update = Update(
    id = id,
    authorId = authorId,
    authorName = authorName,
    authorPhoto = authorPhoto,
    type = runCatching {
        UpdateType.valueOf(type)
    }.getOrDefault(UpdateType.TEXT),
    text = text,
    mediaUrl = mediaUrl,
    backgroundColor = backgroundColor,
    createdAt = createdAt,
    expiresAt = expiresAt,
    viewerIds = JsonCodec.stringList(viewerIdsJson),
    reactions = JsonCodec.reactions(reactionsJson)
)

fun Update.toEntity(): UpdateEntity = UpdateEntity(
    id = id,
    authorId = authorId,
    authorName = authorName,
    authorPhoto = authorPhoto,
    type = type.name,
    text = text,
    mediaUrl = mediaUrl,
    backgroundColor = backgroundColor,
    createdAt = createdAt,
    expiresAt = expiresAt,
    viewerIdsJson = JsonCodec.encodeStringList(viewerIds),
    reactionsJson = JsonCodec.encodeReactions(reactions)
)

// -----------------------------------------------------------------------------
// Contact Entity Mapper
// -----------------------------------------------------------------------------

fun ContactEntity.toDomain(): Contact = Contact(
    userId = userId,
    name = name,
    username = username,
    photoUrl = photoUrl,
    addedAt = addedAt
)

// -----------------------------------------------------------------------------
// Privacy DTO Mappers
// -----------------------------------------------------------------------------

fun com.chatc.app.core.network.PrivacySettingsDto.toDomain(): PrivacySettings =
    PrivacySettings(
        lastSeen = runCatching {
            com.chatc.app.domain.model.Visibility.valueOf(lastSeen)
        }.getOrDefault(com.chatc.app.domain.model.Visibility.EVERYONE),

        online = runCatching {
            com.chatc.app.domain.model.Visibility.valueOf(online)
        }.getOrDefault(com.chatc.app.domain.model.Visibility.EVERYONE),

        profilePhoto = runCatching {
            com.chatc.app.domain.model.Visibility.valueOf(profilePhoto)
        }.getOrDefault(com.chatc.app.domain.model.Visibility.EVERYONE),

        about = runCatching {
            com.chatc.app.domain.model.Visibility.valueOf(about)
        }.getOrDefault(com.chatc.app.domain.model.Visibility.EVERYONE),

        readReceipts = readReceipts,

        allowGroupInvites = runCatching {
            com.chatc.app.domain.model.Visibility.valueOf(allowGroupInvites)
        }.getOrDefault(com.chatc.app.domain.model.Visibility.EVERYONE),

        updatesVisibility = runCatching {
            com.chatc.app.domain.model.Visibility.valueOf(updatesVisibility)
        }.getOrDefault(com.chatc.app.domain.model.Visibility.CONTACTS)
    )

fun PrivacySettings.toDto(): com.chatc.app.core.network.PrivacySettingsDto =
    com.chatc.app.core.network.PrivacySettingsDto(
        lastSeen = lastSeen.name,
        online = online.name,
        profilePhoto = profilePhoto.name,
        about = about.name,
        readReceipts = readReceipts,
        allowGroupInvites = allowGroupInvites.name,
        updatesVisibility = updatesVisibility.name
    )

// -----------------------------------------------------------------------------
// User DTO Mappers
// -----------------------------------------------------------------------------

fun com.chatc.app.core.network.UserDto.toDomain(): User = User(
    id = id,
    fullName = fullName,
    username = username,
    email = email,
    photoUrl = photoUrl,
    about = about,
    lastSeen = lastSeen.toEpochMillisOrNull(),
    isOnline = isOnline,
    emailVerified = emailVerified,
    createdAt = createdAt.toEpochMillisOrNull() ?: 0L,
    privacy = privacy.toDomain()
)

fun com.chatc.app.core.network.UserDto.toEntity(): UserEntity =
    toDomain().toEntity()

// -----------------------------------------------------------------------------
// Chat DTO Mappers
// -----------------------------------------------------------------------------


// -----------------------------------------------------------------------------
// Chat DTO Mappers
// -----------------------------------------------------------------------------

fun com.chatc.app.core.network.ChatDto.toDomain(): Chat = Chat(
    id = id,
    type = runCatching {
        ChatType.valueOf(type)
    }.getOrDefault(ChatType.DIRECT),
    title = title,
    photoUrl = photoUrl,
    participantIds = participantIds,
    adminIds = adminIds,
    createdBy = createdBy,
    description = description,
    announcement = announcement,
    inviteCode = inviteCode,
    lastMessageId = lastMessageId,
    lastMessagePreview = lastMessagePreview,
    lastMessageAt = lastMessageAt.toEpochMillisOrNull() ?: 0L,
    lastMessageSenderId = lastMessageSenderId,
    lastMessageType = lastMessageType?.let {
        runCatching {
            MessageType.valueOf(it)
        }.getOrNull()
    },
    unreadCount = unreadCount,
    isPinned = isPinned,
    isArchived = isArchived,
    isMuted = isMuted,
    typingUserIds = typingUserIds,
    createdAt = createdAt.toEpochMillisOrNull() ?: 0L
)

fun com.chatc.app.core.network.ChatDto.toEntity(): ChatEntity =
    toDomain().toEntity()


// -----------------------------------------------------------------------------
// Message DTO Mappers
// -----------------------------------------------------------------------------

fun com.chatc.app.core.network.MessageDto.toDomain(): Message = Message(
    id = id,
    chatId = chatId,
    senderId = senderId,
    type = runCatching {
        MessageType.valueOf(type)
    }.getOrDefault(MessageType.TEXT),
    text = text,
    mediaUrl = mediaUrl,
    localUri = localUri,
    fileName = fileName,
    fileSize = fileSize,
    durationMs = durationMs,
    mimeType = mimeType,
    replyToId = replyToId,
    replyPreview = replyPreview,
    forwardedFrom = forwardedFrom,
    isEdited = isEdited,
    isDeletedForEveryone = isDeletedForEveryone,
    reactions = reactions,
    isPinned = isPinned,
    isStarred = isStarred,
    timestamp = timestamp,
    editedAt = editedAt,
    status = runCatching {
        MessageStatus.valueOf(status)
    }.getOrDefault(MessageStatus.SENT),
    readBy = readBy,
    uploadProgress = uploadProgress,
    latitude = latitude,
    longitude = longitude,
    contactName = contactName,
    contactPhone = contactPhone,
    isDeletedForMe = isDeletedForMe
)

fun com.chatc.app.core.network.MessageDto.toEntity(): MessageEntity =
    toDomain().toEntity()

// -----------------------------------------------------------------------------
// Community DTO Mappers
// -----------------------------------------------------------------------------

fun com.chatc.app.core.network.CommunityDto.toDomain(): Community = Community(
    id = id,
    name = name,
    description = description,
    photoUrl = photoUrl,
    adminIds = adminIds,
    memberIds = memberIds,
    groupIds = groupIds,
    announcementGroupId = announcementGroupId,
    inviteCode = inviteCode,
    createdAt = createdAt
)

fun com.chatc.app.core.network.CommunityDto.toEntity(): CommunityEntity =
    toDomain().toEntity()

// -----------------------------------------------------------------------------
// Call DTO Mappers
// -----------------------------------------------------------------------------

fun com.chatc.app.core.network.CallLogDto.toDomain(): CallLog = CallLog(
    id = id,
    peerId = peerId,
    peerName = peerName,
    peerPhoto = peerPhoto,
    type = runCatching {
        CallType.valueOf(type)
    }.getOrDefault(CallType.AUDIO),
    direction = runCatching {
        CallDirection.valueOf(direction)
    }.getOrDefault(CallDirection.OUTGOING),
    timestamp = timestamp,
    durationSec = durationSec
)

fun com.chatc.app.core.network.CallLogDto.toEntity(): CallLogEntity =
    toDomain().toEntity()

fun com.chatc.app.core.network.CallSessionDto.toDomain():
        com.chatc.app.domain.model.CallSession =
    com.chatc.app.domain.model.CallSession(
        id = id,
        callerId = callerId,
        calleeId = calleeId,
        type = runCatching {
            CallType.valueOf(type)
        }.getOrDefault(CallType.AUDIO),
        status = runCatching {
            com.chatc.app.domain.model.CallStatus.valueOf(status)
        }.getOrDefault(com.chatc.app.domain.model.CallStatus.RINGING),
        offer = offer,
        answer = answer,
        createdAt = createdAt
    )

fun com.chatc.app.core.network.CallSignalDto.toDomain():
        com.chatc.app.domain.model.CallSignal =
    com.chatc.app.domain.model.CallSignal(
        id = id,
        from = from,
        type = runCatching {
            com.chatc.app.domain.model.CallSignalType.valueOf(type)
        }.getOrDefault(
            com.chatc.app.domain.model.CallSignalType.ICE_CANDIDATE
        ),
        payload = payload
    )

// -----------------------------------------------------------------------------
// Update DTO Mappers
// -----------------------------------------------------------------------------

fun com.chatc.app.core.network.UpdateDto.toDomain(): Update = Update(
    id = id,
    authorId = authorId,
    authorName = authorName,
    authorPhoto = authorPhoto,
    type = runCatching {
        UpdateType.valueOf(type)
    }.getOrDefault(UpdateType.TEXT),
    text = text,
    mediaUrl = mediaUrl,
    backgroundColor = backgroundColor,
    createdAt = createdAt,
    expiresAt = expiresAt,
    viewerIds = viewerIds,
    reactions = reactions
)

fun com.chatc.app.core.network.UpdateDto.toEntity(): UpdateEntity =
    toDomain().toEntity()

// -----------------------------------------------------------------------------
// Contact DTO Mappers
// -----------------------------------------------------------------------------

fun com.chatc.app.core.network.ContactDto.toDomain(): Contact = Contact(
    userId = userId,
    name = name,
    username = username,
    photoUrl = photoUrl,
    addedAt = addedAt
)

fun com.chatc.app.core.network.ContactDto.toEntity(): ContactEntity =
    ContactEntity(
        userId = userId,
        name = name,
        username = username,
        photoUrl = photoUrl,
        addedAt = addedAt
    )
