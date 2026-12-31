package com.chatc.app.core.mock

import com.chatc.app.core.database.CallDao
import com.chatc.app.core.database.CallLogEntity
import com.chatc.app.core.database.ChatDao
import com.chatc.app.core.database.ChatEntity
import com.chatc.app.core.database.CommunityDao
import com.chatc.app.core.database.CommunityEntity
import com.chatc.app.core.database.ContactDao
import com.chatc.app.core.database.ContactEntity
import com.chatc.app.core.database.MessageDao
import com.chatc.app.core.database.MessageEntity
import com.chatc.app.core.database.UpdateDao
import com.chatc.app.core.database.UpdateEntity
import com.chatc.app.core.database.UserDao
import com.chatc.app.core.database.UserEntity
import com.chatc.app.di.ApplicationScope
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MockDataSeeder @Inject constructor(
    @ApplicationScope private val scope: CoroutineScope,
    private val userDao: UserDao,
    private val contactDao: ContactDao,
    private val chatDao: ChatDao,
    private val messageDao: MessageDao,
    private val communityDao: CommunityDao,
    private val callDao: CallDao,
    private val updateDao: UpdateDao,
) {

    fun seedIfEmpty() {
        scope.launch(Dispatchers.IO) {
            runCatching {
                val currentUid = FirebaseAuth.getInstance().currentUser?.uid ?: "user_default_me"

                // 1. Seed Users
                val mockUsers = getMockUsers()
                userDao.upsertAll(mockUsers)

                // 2. Seed Contacts
                val mockContacts = mockUsers.map { u ->
                    ContactEntity(
                        userId = u.id,
                        name = u.fullName,
                        username = u.username,
                        photoUrl = u.photoUrl,
                        addedAt = System.currentTimeMillis() - 86400000L * 10,
                    )
                }
                contactDao.upsertAll(mockContacts)

                // 3. Seed Chats & Initial Messages
                val now = System.currentTimeMillis()

                // Direct Chat 1: Sophia Chen
                val chatSophiaId = "chat_mock_sophia"
                val chatSophia = ChatEntity(
                    id = chatSophiaId,
                    type = "DIRECT",
                    directKey = "mock_user_sophia",
                    title = "Sophia Chen",
                    photoUrl = "https://images.unsplash.com/photo-1573496359142-b8d87734a5a2?w=400",
                    participantIdsJson = "[\"$currentUid\", \"mock_user_sophia\"]",
                    adminIdsJson = "[]",
                    createdBy = "mock_user_sophia",
                    description = "Principal AI Architect @ TechCorp",
                    announcement = null,
                    inviteCode = null,
                    lastMessageId = "msg_sophia_3",
                    lastMessagePreview = "Yes, definitely. Let's showcase it during tomorrow's engineering sync at 2 PM.",
                    lastMessageAt = now - 1200000L,
                    lastMessageSenderId = "mock_user_sophia",
                    lastMessageType = "TEXT",
                    unreadCount = 0,
                    isPinned = true,
                    isArchived = false,
                    isMuted = false,
                    typingUserIdsJson = "[]",
                    typingUpdatedAt = 0L,
                    createdAt = now - 864000000L,
                )

                val msgSophiaList = listOf(
                    MessageEntity(
                        id = "msg_sophia_1",
                        chatId = chatSophiaId,
                        senderId = "mock_user_sophia",
                        type = "TEXT",
                        text = "Hey! Just reviewed the latest architecture proposal. The streaming pipeline looks super clean! 🚀",
                        mediaUrl = null, localUri = null, fileName = null, fileSize = null, durationMs = null, mimeType = null,
                        replyToId = null, replyPreview = null, forwardedFrom = null, isEdited = false, isDeletedForEveryone = false,
                        reactionsJson = "{\"👍\":[\"$currentUid\"]}", isPinned = false, isStarred = true, timestamp = now - 3600000L,
                        editedAt = null, status = "READ", readByJson = "[\"$currentUid\"]", uploadProgress = 100,
                        latitude = null, longitude = null, contactName = null, contactPhone = null, isDeletedForMe = false,
                    ),
                    MessageEntity(
                        id = "msg_sophia_2",
                        chatId = chatSophiaId,
                        senderId = currentUid,
                        type = "TEXT",
                        text = "Thanks Sophia! Glad to hear that. Should we schedule a quick demo for the team?",
                        mediaUrl = null, localUri = null, fileName = null, fileSize = null, durationMs = null, mimeType = null,
                        replyToId = "msg_sophia_1", replyPreview = "Hey! Just reviewed the latest architecture proposal...", forwardedFrom = null,
                        isEdited = false, isDeletedForEveryone = false, reactionsJson = "{}", isPinned = false, isStarred = false,
                        timestamp = now - 2400000L, editedAt = null, status = "READ", readByJson = "[\"mock_user_sophia\"]", uploadProgress = 100,
                        latitude = null, longitude = null, contactName = null, contactPhone = null, isDeletedForMe = false,
                    ),
                    MessageEntity(
                        id = "msg_sophia_3",
                        chatId = chatSophiaId,
                        senderId = "mock_user_sophia",
                        type = "TEXT",
                        text = "Yes, definitely. Let's showcase it during tomorrow's engineering sync at 2 PM.",
                        mediaUrl = null, localUri = null, fileName = null, fileSize = null, durationMs = null, mimeType = null,
                        replyToId = null, replyPreview = null, forwardedFrom = null, isEdited = false, isDeletedForEveryone = false,
                        reactionsJson = "{}", isPinned = false, isStarred = false, timestamp = now - 1200000L,
                        editedAt = null, status = "READ", readByJson = "[\"$currentUid\"]", uploadProgress = 100,
                        latitude = null, longitude = null, contactName = null, contactPhone = null, isDeletedForMe = false,
                    )
                )

                // Direct Chat 2: Alexander Wright
                val chatAlexId = "chat_mock_alex"
                val chatAlex = ChatEntity(
                    id = chatAlexId,
                    type = "DIRECT",
                    directKey = "mock_user_alex",
                    title = "Alexander Wright",
                    photoUrl = "https://images.unsplash.com/photo-1560250097-0b93528c311a?w=400",
                    participantIdsJson = "[\"$currentUid\", \"mock_user_alex\"]",
                    adminIdsJson = "[]",
                    createdBy = "mock_user_alex",
                    description = "VP of Product & Strategy",
                    announcement = null,
                    inviteCode = null,
                    lastMessageId = "msg_alex_2",
                    lastMessagePreview = "Great! Let me know if you need any adjustments to the sprint allocation.",
                    lastMessageAt = now - 7200000L,
                    lastMessageSenderId = "mock_user_alex",
                    lastMessageType = "TEXT",
                    unreadCount = 0,
                    isPinned = false,
                    isArchived = false,
                    isMuted = false,
                    typingUserIdsJson = "[]",
                    typingUpdatedAt = 0L,
                    createdAt = now - 600000000L,
                )

                val msgAlexList = listOf(
                    MessageEntity(
                        id = "msg_alex_1",
                        chatId = chatAlexId,
                        senderId = "mock_user_alex",
                        type = "TEXT",
                        text = "Hi! Did you get a chance to look at the Q3 product roadmap draft?",
                        mediaUrl = null, localUri = null, fileName = null, fileSize = null, durationMs = null, mimeType = null,
                        replyToId = null, replyPreview = null, forwardedFrom = null, isEdited = false, isDeletedForEveryone = false,
                        reactionsJson = "{}", isPinned = false, isStarred = false, timestamp = now - 10800000L,
                        editedAt = null, status = "READ", readByJson = "[\"$currentUid\"]", uploadProgress = 100,
                        latitude = null, longitude = null, contactName = null, contactPhone = null, isDeletedForMe = false,
                    ),
                    MessageEntity(
                        id = "msg_alex_2",
                        chatId = chatAlexId,
                        senderId = "mock_user_alex",
                        type = "TEXT",
                        text = "Great! Let me know if you need any adjustments to the sprint allocation.",
                        mediaUrl = null, localUri = null, fileName = null, fileSize = null, durationMs = null, mimeType = null,
                        replyToId = null, replyPreview = null, forwardedFrom = null, isEdited = false, isDeletedForEveryone = false,
                        reactionsJson = "{}", isPinned = false, isStarred = false, timestamp = now - 7200000L,
                        editedAt = null, status = "READ", readByJson = "[\"$currentUid\"]", uploadProgress = 100,
                        latitude = null, longitude = null, contactName = null, contactPhone = null, isDeletedForMe = false,
                    )
                )

                // Direct Chat 3: Marcus Vance
                val chatMarcusId = "chat_mock_marcus"
                val chatMarcus = ChatEntity(
                    id = chatMarcusId,
                    type = "DIRECT",
                    directKey = "mock_user_marcus",
                    title = "Marcus Vance",
                    photoUrl = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=400",
                    participantIdsJson = "[\"$currentUid\", \"mock_user_marcus\"]",
                    adminIdsJson = "[]",
                    createdBy = "mock_user_marcus",
                    description = "Lead UI/UX Designer",
                    announcement = null,
                    inviteCode = null,
                    lastMessageId = "msg_marcus_1",
                    lastMessagePreview = "Hey! Updated the design system color tokens and typography scale in Figma 🎨",
                    lastMessageAt = now - 14400000L,
                    lastMessageSenderId = "mock_user_marcus",
                    lastMessageType = "TEXT",
                    unreadCount = 0,
                    isPinned = false,
                    isArchived = false,
                    isMuted = false,
                    typingUserIdsJson = "[]",
                    typingUpdatedAt = 0L,
                    createdAt = now - 500000000L,
                )

                val msgMarcusList = listOf(
                    MessageEntity(
                        id = "msg_marcus_1",
                        chatId = chatMarcusId,
                        senderId = "mock_user_marcus",
                        type = "TEXT",
                        text = "Hey! Updated the design system color tokens and typography scale in Figma 🎨",
                        mediaUrl = null, localUri = null, fileName = null, fileSize = null, durationMs = null, mimeType = null,
                        replyToId = null, replyPreview = null, forwardedFrom = null, isEdited = false, isDeletedForEveryone = false,
                        reactionsJson = "{\"🔥\":[\"$currentUid\"]}", isPinned = false, isStarred = true, timestamp = now - 14400000L,
                        editedAt = null, status = "READ", readByJson = "[\"$currentUid\"]", uploadProgress = 100,
                        latitude = null, longitude = null, contactName = null, contactPhone = null, isDeletedForMe = false,
                    )
                )

                // Group Chat 1: Mobile Engineering Guild
                val chatGroupId = "chat_group_mobile"
                val chatGroup = ChatEntity(
                    id = chatGroupId,
                    type = "GROUP",
                    directKey = null,
                    title = "Mobile Engineering Guild",
                    photoUrl = "https://images.unsplash.com/photo-1522071820081-009f0129c71c?w=400",
                    participantIdsJson = "[\"$currentUid\", \"mock_user_sophia\", \"mock_user_rachel\", \"mock_user_marcus\", \"mock_user_david\"]",
                    adminIdsJson = "[\"mock_user_rachel\"]",
                    createdBy = "mock_user_rachel",
                    description = "Engineering discussions, architecture reviews, and sprint coordination.",
                    announcement = "Sprint 14 Planning starts tomorrow at 10:00 AM UTC.",
                    inviteCode = "MOBILE2025",
                    lastMessageId = "msg_group_2",
                    lastMessagePreview = "Huge win! Thanks Rachel.",
                    lastMessageAt = now - 1800000L,
                    lastMessageSenderId = "mock_user_sophia",
                    lastMessageType = "TEXT",
                    unreadCount = 0,
                    isPinned = true,
                    isArchived = false,
                    isMuted = false,
                    typingUserIdsJson = "[]",
                    typingUpdatedAt = 0L,
                    createdAt = now - 1000000000L,
                )

                val msgGroupList = listOf(
                    MessageEntity(
                        id = "msg_group_1",
                        chatId = chatGroupId,
                        senderId = "mock_user_rachel",
                        type = "TEXT",
                        text = "Kotlin 2.0 compiler upgrade is live in the main branch! Build times decreased by 25% 🚀",
                        mediaUrl = null, localUri = null, fileName = null, fileSize = null, durationMs = null, mimeType = null,
                        replyToId = null, replyPreview = null, forwardedFrom = null, isEdited = false, isDeletedForEveryone = false,
                        reactionsJson = "{\"🎉\":[\"mock_user_sophia\", \"$currentUid\"]}", isPinned = true, isStarred = true, timestamp = now - 3600000L,
                        editedAt = null, status = "READ", readByJson = "[\"$currentUid\"]", uploadProgress = 100,
                        latitude = null, longitude = null, contactName = null, contactPhone = null, isDeletedForMe = false,
                    ),
                    MessageEntity(
                        id = "msg_group_2",
                        chatId = chatGroupId,
                        senderId = "mock_user_sophia",
                        type = "TEXT",
                        text = "Huge win! Thanks Rachel.",
                        mediaUrl = null, localUri = null, fileName = null, fileSize = null, durationMs = null, mimeType = null,
                        replyToId = null, replyPreview = null, forwardedFrom = null, isEdited = false, isDeletedForEveryone = false,
                        reactionsJson = "{}", isPinned = false, isStarred = false, timestamp = now - 1800000L,
                        editedAt = null, status = "READ", readByJson = "[\"$currentUid\"]", uploadProgress = 100,
                        latitude = null, longitude = null, contactName = null, contactPhone = null, isDeletedForMe = false,
                    )
                )

                chatDao.upsertAll(listOf(chatSophia, chatAlex, chatMarcus, chatGroup))
                messageDao.upsertAll(msgSophiaList + msgAlexList + msgMarcusList + msgGroupList)

                // 4. Seed Communities
                val mockCommunities = listOf(
                    CommunityEntity(
                        id = "community_tech_ai",
                        name = "Tech & AI Innovation Lab",
                        description = "A hub for discussing generative AI, distributed systems, and cutting-edge mobile architecture.",
                        photoUrl = "https://images.unsplash.com/photo-1522071820081-009f0129c71c?w=400",
                        adminIdsJson = "[\"mock_user_sophia\"]",
                        memberIdsJson = "[\"$currentUid\", \"mock_user_sophia\", \"mock_user_alex\", \"mock_user_marcus\", \"mock_user_emily\"]",
                        groupIdsJson = "[\"$chatGroupId\"]",
                        announcementGroupId = chatGroupId,
                        inviteCode = "TECHAI2025",
                        createdAt = now - 2592000000L,
                    ),
                    CommunityEntity(
                        id = "community_android_dev",
                        name = "Android Developers Guild",
                        description = "Community for Jetpack Compose, Kotlin Multiplatform, and Android performance optimization.",
                        photoUrl = "https://images.unsplash.com/photo-1555066931-4365d14bab8c?w=400",
                        adminIdsJson = "[\"mock_user_rachel\"]",
                        memberIdsJson = "[\"$currentUid\", \"mock_user_rachel\", \"mock_user_david\"]",
                        groupIdsJson = "[]",
                        announcementGroupId = null,
                        inviteCode = "ANDROID2025",
                        createdAt = now - 1592000000L,
                    ),
                    CommunityEntity(
                        id = "community_design",
                        name = "Design & UX Collective",
                        description = "Sharing design systems, UI components, accessibility, and modern UX patterns.",
                        photoUrl = "https://images.unsplash.com/photo-1507238691740-187a5b1d37b8?w=400",
                        adminIdsJson = "[\"mock_user_marcus\"]",
                        memberIdsJson = "[\"$currentUid\", \"mock_user_marcus\", \"mock_user_alex\"]",
                        groupIdsJson = "[]",
                        announcementGroupId = null,
                        inviteCode = "DESIGN2025",
                        createdAt = now - 1000000000L,
                    )
                )
                communityDao.upsertAll(mockCommunities)

                // 5. Seed Call Logs
                val mockCalls = listOf(
                    CallLogEntity(
                        id = "call_1",
                        peerId = "mock_user_sophia",
                        peerName = "Sophia Chen",
                        peerPhoto = "https://images.unsplash.com/photo-1573496359142-b8d87734a5a2?w=400",
                        type = "VIDEO",
                        direction = "INCOMING",
                        timestamp = now - 3600000L,
                        durationSec = 750L,
                    ),
                    CallLogEntity(
                        id = "call_2",
                        peerId = "mock_user_alex",
                        peerName = "Alexander Wright",
                        peerPhoto = "https://images.unsplash.com/photo-1560250097-0b93528c311a?w=400",
                        type = "AUDIO",
                        direction = "OUTGOING",
                        timestamp = now - 14400000L,
                        durationSec = 315L,
                    ),
                    CallLogEntity(
                        id = "call_3",
                        peerId = "mock_user_emily",
                        peerName = "Dr. Emily Watson",
                        peerPhoto = "https://images.unsplash.com/photo-1580489944761-15a19d654956?w=400",
                        type = "AUDIO",
                        direction = "MISSED",
                        timestamp = now - 86400000L,
                        durationSec = 0L,
                    ),
                    CallLogEntity(
                        id = "call_4",
                        peerId = "mock_user_marcus",
                        peerName = "Marcus Vance",
                        peerPhoto = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=400",
                        type = "VIDEO",
                        direction = "INCOMING",
                        timestamp = now - 172800000L,
                        durationSec = 520L,
                    )
                )
                callDao.upsertAll(mockCalls)

                // 6. Seed Updates (Stories)
                val mockUpdates = listOf(
                    UpdateEntity(
                        id = "update_sophia",
                        authorId = "mock_user_sophia",
                        authorName = "Sophia Chen",
                        authorPhoto = "https://images.unsplash.com/photo-1573496359142-b8d87734a5a2?w=400",
                        type = "TEXT",
                        text = "Attending TechSummit 2025! 🚀 Exciting AI keynote ahead.",
                        mediaUrl = null,
                        backgroundColor = "#5145D9",
                        createdAt = now - 7200000L,
                        expiresAt = now + 79200000L,
                        viewerIdsJson = "[\"$currentUid\"]",
                        reactionsJson = "{\"❤️\":[\"$currentUid\"]}",
                    ),
                    UpdateEntity(
                        id = "update_marcus",
                        authorId = "mock_user_marcus",
                        authorName = "Marcus Vance",
                        authorPhoto = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=400",
                        type = "TEXT",
                        text = "New design system guidelines dropped! Check out the Figma file. 🎨",
                        mediaUrl = null,
                        backgroundColor = "#10B981",
                        createdAt = now - 14400000L,
                        expiresAt = now + 72000000L,
                        viewerIdsJson = "[]",
                        reactionsJson = "{}",
                    ),
                    UpdateEntity(
                        id = "update_rachel",
                        authorId = "mock_user_rachel",
                        authorName = "Rachel Kim",
                        authorPhoto = "https://images.unsplash.com/photo-1517841905240-472988babdf9?w=400",
                        type = "TEXT",
                        text = "Kotlin 2.0 compiler performance improvements are insane 🔥",
                        mediaUrl = null,
                        backgroundColor = "#8B5CF6",
                        createdAt = now - 21600000L,
                        expiresAt = now + 64800000L,
                        viewerIdsJson = "[]",
                        reactionsJson = "{}",
                    ),
                    UpdateEntity(
                        id = "update_alex",
                        authorId = "mock_user_alex",
                        authorName = "Alexander Wright",
                        authorPhoto = "https://images.unsplash.com/photo-1560250097-0b93528c311a?w=400",
                        type = "TEXT",
                        text = "Product Launch Day! 📦 Big thanks to the engineering team.",
                        mediaUrl = null,
                        backgroundColor = "#F59E0B",
                        createdAt = now - 28800000L,
                        expiresAt = now + 57600000L,
                        viewerIdsJson = "[]",
                        reactionsJson = "{}",
                    )
                )
                updateDao.upsertAll(mockUpdates)
            }
        }
    }

    companion object {
        fun getMockUsers(): List<UserEntity> {
            val now = System.currentTimeMillis()
            return listOf(
                UserEntity(
                    id = "mock_user_sophia",
                    fullName = "Sophia Chen",
                    username = "sophiachen",
                    email = "sophia.chen@techcorp.io",
                    photoUrl = "https://images.unsplash.com/photo-1573496359142-b8d87734a5a2?w=400",
                    about = "Principal AI Architect @ TechCorp | Speaker & Writer 🤖",
                    lastSeen = now - 120000L,
                    isOnline = true,
                    emailVerified = true,
                    createdAt = now - 864000000L,
                    privacyJson = "{}",
                ),
                UserEntity(
                    id = "mock_user_alex",
                    fullName = "Alexander Wright",
                    username = "alexwright",
                    email = "alex.wright@productlabs.com",
                    photoUrl = "https://images.unsplash.com/photo-1560250097-0b93528c311a?w=400",
                    about = "VP of Product & Strategy | Building scalable platforms 🚀",
                    lastSeen = now - 300000L,
                    isOnline = true,
                    emailVerified = true,
                    createdAt = now - 600000000L,
                    privacyJson = "{}",
                ),
                UserEntity(
                    id = "mock_user_emily",
                    fullName = "Dr. Emily Watson",
                    username = "emilywatson",
                    email = "emily.watson@cloudscale.net",
                    photoUrl = "https://images.unsplash.com/photo-1580489944761-15a19d654956?w=400",
                    about = "Senior Engineering Director | Distributed Systems 💻",
                    lastSeen = now - 3600000L,
                    isOnline = false,
                    emailVerified = true,
                    createdAt = now - 900000000L,
                    privacyJson = "{}",
                ),
                UserEntity(
                    id = "mock_user_marcus",
                    fullName = "Marcus Vance",
                    username = "marcusvance",
                    email = "marcus.vance@designhub.io",
                    photoUrl = "https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=400",
                    about = "Lead UI/UX Designer & Design Systems Advocate 🎨",
                    lastSeen = now - 60000L,
                    isOnline = true,
                    emailVerified = true,
                    createdAt = now - 500000000L,
                    privacyJson = "{}",
                ),
                UserEntity(
                    id = "mock_user_rachel",
                    fullName = "Rachel Kim",
                    username = "rachelkim",
                    email = "rachel.kim@mobileguild.dev",
                    photoUrl = "https://images.unsplash.com/photo-1517841905240-472988babdf9?w=400",
                    about = "Head of Mobile Engineering | Android & Kotlin 📱",
                    lastSeen = now - 900000L,
                    isOnline = true,
                    emailVerified = true,
                    createdAt = now - 1000000000L,
                    privacyJson = "{}",
                ),
                UserEntity(
                    id = "mock_user_david",
                    fullName = "David Miller",
                    username = "davidmiller",
                    email = "david.miller@opsguard.io",
                    photoUrl = "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=400",
                    about = "DevOps & Cloud Security Architect | AWS Certified ☁️",
                    lastSeen = now - 7200000L,
                    isOnline = false,
                    emailVerified = true,
                    createdAt = now - 700000000L,
                    privacyJson = "{}",
                )
            )
        }
    }
}
