package com.chatc.app.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DateTimeUtilsTest {

    @Test
    fun durationFormatting() {
        assertEquals("0:00", DateTimeUtils.formatDuration(0))
        assertEquals("2:05", DateTimeUtils.formatDuration(125))
        assertEquals("1:05", DateTimeUtils.formatMillisDuration(65_000))
        assertEquals("0:00", DateTimeUtils.formatDuration(-5))
    }

    @Test
    fun fileSizeFormatting() {
        assertEquals("", DateTimeUtils.formatFileSize(null))
        assertEquals("", DateTimeUtils.formatFileSize(0))
        assertEquals("1 KB", DateTimeUtils.formatFileSize(1024))
        assertEquals("1.5 MB", DateTimeUtils.formatFileSize((1024 * 1024 * 1.5).toLong()))
    }

    @Test
    fun lastSeenHandlesZero() {
        assertTrue(DateTimeUtils.formatLastSeen(null).contains("last seen"))
        assertTrue(DateTimeUtils.formatLastSeen(0).contains("last seen"))
        assertTrue(DateTimeUtils.formatLastSeen(System.currentTimeMillis()).contains("today"))
    }
}
