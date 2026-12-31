package com.chatc.app.core.common

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateTimeUtils {
    private val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
    private val dateFmt = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.getDefault())
    private val dayFmt = DateTimeFormatter.ofPattern("dd MMM", Locale.getDefault())
    private val fullFmt = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.getDefault())

    private fun local(ts: Long): LocalDateTime =
        Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault()).toLocalDateTime()

    /** "14:05" for today, "Yesterday", "12 Mar" this year, else "12 Mar 2024". */
    fun formatChatTime(ts: Long, now: Long = System.currentTimeMillis()): String {
        val dt = local(ts)
        val today = local(now).toLocalDate()
        return when {
            dt.toLocalDate() == today -> dt.format(timeFmt)
            dt.toLocalDate() == today.minusDays(1) -> "Yesterday"
            dt.year == today.year -> dt.format(dayFmt)
            else -> dt.format(dateFmt)
        }
    }

    /** Date separator label: Today / Yesterday / 12 March 2025. */
    fun dateSeparator(ts: Long, now: Long = System.currentTimeMillis()): String {
        val date: LocalDate = local(ts).toLocalDate()
        val today = local(now).toLocalDate()
        return when (date) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            else -> date.format(dateFmt)
        }
    }

    fun formatLastSeen(ts: Long?, now: Long = System.currentTimeMillis()): String {
        if (ts == null || ts <= 0) return "last seen recently"
        val dt = local(ts)
        val today = local(now).toLocalDate()
        return when (dt.toLocalDate()) {
            today -> "last seen today at ${dt.format(timeFmt)}"
            today.minusDays(1) -> "last seen yesterday at ${dt.format(timeFmt)}"
            else -> "last seen ${dt.format(dateFmt)}"
        }
    }

    fun formatFull(ts: Long): String = local(ts).format(fullFmt)

    /** 125 -> "2:05" */
    fun formatDuration(totalSeconds: Long): String {
        val s = totalSeconds.coerceAtLeast(0)
        val m = s / 60
        val sec = s % 60
        return "%d:%02d".format(m, sec)
    }

    fun formatMillisDuration(ms: Long): String = formatDuration(ms / 1000)

    fun formatFileSize(bytes: Long?): String {
        if (bytes == null || bytes <= 0) return ""
        val kb = bytes / 1024.0
        return when {
            kb < 1024 -> "%.0f KB".format(kb)
            kb < 1024 * 1024 -> "%.1f MB".format(kb / 1024)
            else -> "%.1f GB".format(kb / (1024 * 1024))
        }
    }
}
