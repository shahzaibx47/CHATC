package com.chatc.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class Visibility { EVERYONE, CONTACTS, NOBODY }

/** Per-user privacy controls. Synced with Firebase (users/{uid}.privacy) and used to filter what others see. */
@Serializable
data class PrivacySettings(
    val lastSeen: Visibility = Visibility.EVERYONE,
    val online: Visibility = Visibility.EVERYONE,
    val profilePhoto: Visibility = Visibility.EVERYONE,
    val about: Visibility = Visibility.EVERYONE,
    val readReceipts: Boolean = true,
    val allowGroupInvites: Visibility = Visibility.EVERYONE,
    val updatesVisibility: Visibility = Visibility.CONTACTS,
)

data class User(
    val id: String,
    val fullName: String,
    val username: String,
    val email: String? = null,
    val photoUrl: String? = null,
    val about: String = "Hey there! I am using CHATC.",
    val lastSeen: Long? = null,
    val isOnline: Boolean = false,
    val emailVerified: Boolean = false,
    val createdAt: Long = 0L,
    val privacy: PrivacySettings = PrivacySettings(),
) {
    val initials: String
        get() {
            val parts = fullName.trim().split(" ").filter { it.isNotBlank() }
            return when {
                parts.isEmpty() -> "?"
                parts.size == 1 -> parts.first().take(2).uppercase()
                else -> (parts[0].first().toString() + parts[1].first().toString()).uppercase()
            }
        }

    /** Applies another user's privacy settings before showing their profile to the current user. */
    fun visibleTo(viewerIsContact: Boolean): User = copy(
        lastSeen = if (privacy.lastSeen == Visibility.EVERYONE || (privacy.lastSeen == Visibility.CONTACTS && viewerIsContact)) lastSeen else null,
        isOnline = privacy.online == Visibility.EVERYONE || (privacy.online == Visibility.CONTACTS && viewerIsContact),
        photoUrl = if (privacy.profilePhoto == Visibility.EVERYONE || (privacy.profilePhoto == Visibility.CONTACTS && viewerIsContact)) photoUrl else null,
        about = if (privacy.about == Visibility.EVERYONE || (privacy.about == Visibility.CONTACTS && viewerIsContact)) about else "",
    )
}

data class SignUpRequest(
    val fullName: String,
    val username: String,
    val email: String,
    val password: String,
)
