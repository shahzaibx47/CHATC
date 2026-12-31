package com.chatc.app.domain.model

enum class UpdateType { TEXT, IMAGE, VIDEO }

/** A 24h disappearing status update ("story"). */
data class Update(
    val id: String,
    val authorId: String,
    val authorName: String = "",
    val authorPhoto: String? = null,
    val type: UpdateType = UpdateType.TEXT,
    val text: String = "",
    val mediaUrl: String? = null,
    val backgroundColor: String? = null,
    val createdAt: Long = 0L,
    val expiresAt: Long = 0L,
    val viewerIds: List<String> = emptyList(),
    val reactions: Map<String, List<String>> = emptyMap(),
)
