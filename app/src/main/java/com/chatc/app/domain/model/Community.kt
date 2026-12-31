package com.chatc.app.domain.model

data class Community(
    val id: String,
    val name: String,
    val description: String = "",
    val photoUrl: String? = null,
    val adminIds: List<String> = emptyList(),
    val memberIds: List<String> = emptyList(),
    val groupIds: List<String> = emptyList(),
    val announcementGroupId: String? = null,
    val inviteCode: String? = null,
    val createdAt: Long = 0L,
) {
    fun isAdmin(userId: String): Boolean = adminIds.contains(userId)
}
