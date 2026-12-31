package com.chatc.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MessageTest {

    @Test
    fun previewReflectsContentType() {
        val base = Message(id = "m", chatId = "c", senderId = "u")
        assertEquals("hello", base.copy(text = "hello").preview())
        assertEquals("📷 Photo", base.copy(type = MessageType.IMAGE).preview())
        assertEquals("📷 Sunset", base.copy(type = MessageType.IMAGE, text = "Sunset").preview())
        assertEquals("🎥 Video", base.copy(type = MessageType.VIDEO).preview())
        assertEquals("🎤 Voice message", base.copy(type = MessageType.VOICE).preview())
        assertEquals("📄 doc.pdf", base.copy(type = MessageType.DOCUMENT, fileName = "doc.pdf").preview())
        assertEquals("This message was deleted", base.copy(isDeletedForEveryone = true).preview())
    }

    @Test
    fun deleteWindowIsSixtyMinutes() {
        val now = 10_000_000L
        val fresh = Message(id = "m", chatId = "c", senderId = "u", timestamp = now - 60 * 60 * 1000L)
        val old = Message(id = "m", chatId = "c", senderId = "u", timestamp = now - 60 * 60 * 1000L - 1)
        assertTrue(fresh.isWithinDeleteWindow(now))
        assertFalse(old.isWithinDeleteWindow(now))
    }
}
