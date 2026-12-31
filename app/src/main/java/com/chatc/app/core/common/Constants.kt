package com.chatc.app.core.common

object Constants {
    const val APP_NAME = "CHATC"
    const val TAGLINE = "Connect. Chat. Communicate."

    /** Delete-for-everyone is allowed within this window (mirrors common messenger limits). */
    const val DELETE_FOR_EVERYONE_WINDOW_MS = 60 * 60 * 1000L // 60 minutes

    /** Messages are paginated in the local DB, page size for Paging 3. */
    const val MESSAGE_PAGE_SIZE = 30

    /** How long a story/update stays visible. */
    const val UPDATE_TTL_MS = 24 * 60 * 60 * 1000L

    /** Max voice note duration (seconds) and max attachment size (bytes). */
    const val MAX_VOICE_NOTE_SECONDS = 300
    const val MAX_UPLOAD_SIZE_BYTES = 100L * 1024 * 1024

    /** Brand deep-link scheme, e.g. chatc://user/alice */
    const val DEEP_LINK_SCHEME = "chatc"
    const val QR_PREFIX = "chatc://user/"
}
