package com.chatc.app.core.navigation

import android.net.Uri

object Routes {
    // Auth
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT_PASSWORD = "forgot_password"

    // Main
    const val MAIN = "main"

    // Chats / messages
    const val CHAT = "chat/{chatId}"
    const val ARCHIVED = "archived"
    const val SEARCH = "search"
    const val NEW_CHAT = "new_chat"

    // Groups
    const val NEW_GROUP = "new_group"
    const val GROUP_INFO = "group_info/{chatId}"

    // Calls
    const val CALL = "call/{peerId}?video={video}&callId={callId}&incoming={incoming}"

    // Users / profile
    const val USER_PROFILE = "user/{userId}"
    const val EDIT_PROFILE = "edit_profile"

    // Settings
    const val SETTINGS = "settings"
    const val APPEARANCE = "settings/appearance"
    const val NOTIFICATION_SETTINGS = "settings/notifications"
    const val PRIVACY_SECURITY = "settings/privacy"
    const val STORAGE_SETTINGS = "settings/storage"
    const val ABOUT_SETTINGS = "settings/about"
    const val BLOCKED_USERS = "settings/blocked"
    const val ACTIVE_SESSIONS = "settings/sessions"

    // Communities
    const val NEW_COMMUNITY = "new_community"
    const val COMMUNITY_DETAIL = "community/{communityId}"

    // Updates
    const val NEW_UPDATE = "new_update"
    const val UPDATE_VIEWER = "update/{updateId}"

    fun chat(chatId: String): String = "chat/${Uri.encode(chatId)}"
    fun chatPattern(chatId: String): String = chatId
    fun groupInfo(chatId: String): String = "group_info/${Uri.encode(chatId)}"
    fun user(userId: String): String = "user/${Uri.encode(userId)}"
    fun community(communityId: String): String = "community/${Uri.encode(communityId)}"
    fun updateViewer(updateId: String): String = "update/${Uri.encode(updateId)}"

    fun call(peerId: String, video: Boolean, callId: String = "", incoming: Boolean = false): String =
        "call/${Uri.encode(peerId)}?video=$video&callId=${Uri.encode(callId)}&incoming=$incoming"
}
