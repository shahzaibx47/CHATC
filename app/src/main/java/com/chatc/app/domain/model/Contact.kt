package com.chatc.app.domain.model

data class Contact(
    val userId: String,
    val name: String,
    val username: String,
    val photoUrl: String? = null,
    val addedAt: Long = 0L,
)

data class SearchResults(
    val chats: List<Chat> = emptyList(),
    val messages: List<Message> = emptyList(),
    val users: List<User> = emptyList(),
    val groups: List<Chat> = emptyList(),
    val communities: List<Community> = emptyList(),
) {
    val isEmpty: Boolean
        get() = chats.isEmpty() && messages.isEmpty() && users.isEmpty() && groups.isEmpty() && communities.isEmpty()
}
