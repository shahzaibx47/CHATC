package com.chatc.app.data.mapper

import com.chatc.app.core.database.ChatEntity
import com.chatc.app.core.database.MessageEntity
import com.chatc.app.core.database.UserEntity
import com.chatc.app.domain.model.Chat
import com.chatc.app.domain.model.ChatType
import com.chatc.app.domain.model.Message
import com.chatc.app.domain.model.MessageStatus
import com.chatc.app.domain.model.MessageType
import com.chatc.app.domain.model.PrivacySettings
import com.chatc.app.domain.model.User
import com.chatc.app.domain.model.Visibility
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MappersTest {

    @Test
    fun directKeyIsOrderIndependent() {
        assertEquals(directKey("b", "a"), directKey("a", "b"))
        assertTrue(directKey("a", "b").contains("a"))
    }

    @Test
    fun jsonCodecRoundTripsListsReactionsPrivacy() {
        val list = listOf("u1", "u2")
        assertEquals(list, JsonCodec.stringList(JsonCodec.encodeStringList(list)))
        assertEquals(emptyList<String>(), JsonCodec.stringList("bad-json"))

        val reactions = mapOf("👍" to listOf("u1"), "🔥" to listOf("u2", "u3"))
        assertEquals(reactions, JsonCodec.reactions(JsonCodec.encodeReactions(reactions)))
        assertEquals(emptyMap<String, List<String>>(), JsonCodec.reactions(null))

        val privacy = PrivacySettings(lastSeen = Visibility.CONTACTS, readReceipts = false)
        assertEquals(privacy, JsonCodec.privacy(JsonCodec.encodePrivacy(privacy)))
        assertEquals(PrivacySettings(), JsonCodec.privacy("nope"))
    }

    @Test
    fun userRoundTripPreservesFields() {
        val user = User(
            id = "u1",
            fullName = "Aditi Sharma",
            username = "aditi",
            email = "aditi@chatc.app",
            about = "Hello",
            lastSeen = 1234L,
            isOnline = true,
            emailVerified = true,
            createdAt = 99L,
            privacy = PrivacySettings(online = Visibility.CONTACTS),
        )
        val entity: UserEntity = user.toEntity()
        val back = entity.toDomain()
        assertEquals(user, back)
        assertEquals("AS", user.initials)
    }

    @Test
    fun chatRoundTripPreservesFields() {
        val chat = Chat(
            id = "c1",
            type = ChatType.GROUP,
            title = "Team",
            participantIds = listOf("u1", "u2"),
            adminIds = listOf("u1"),
            inviteCode = "ABCDEFGH",
            lastMessagePreview = "Hi",
            lastMessageType = MessageType.TEXT,
            createdAt = 10L,
        )
        val entity = chat.toEntity()
        assertEquals(null, entity.directKey)
        val back = entity.toDomain()
        assertEquals(chat, back)

        val direct = Chat(id = "d1", type = ChatType.DIRECT, participantIds = listOf("u2", "u1"))
        assertEquals(directKey("u1", "u2"), direct.toEntity().directKey)
        assertEquals(direct, direct.toEntity().toDomain())
    }

    @Test
    fun messageRoundTripPreservesFields() {
        val message = Message(
            id = "m1",
            chatId = "c1",
            senderId = "u1",
            type = MessageType.IMAGE,
            text = "caption",
            mediaUrl = "https://example.com/a.jpg",
            isPinned = true,
            reactions = mapOf("❤️" to listOf("u2")),
            status = MessageStatus.SENT,
            readBy = listOf("u2"),
        )
        val entity: MessageEntity = message.toEntity()
        val back = entity.toDomain()
        assertEquals(message, back)
        assertFalse(back.isDeletedForEveryone)
    }
}
