package com.chatc.app.core.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Person
import androidx.compose.ui.graphics.vector.ImageVector
import com.chatc.app.R

enum class MainTab(
    @StringRes val labelRes: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
) {
    CHATS(R.string.nav_chats, Icons.Outlined.ChatBubbleOutline, Icons.Filled.ChatBubble),
    CALLS(R.string.nav_calls, Icons.Outlined.Call, Icons.Filled.Call),
    COMMUNITIES(R.string.nav_communities, Icons.Outlined.Groups, Icons.Filled.Groups),
    UPDATES(R.string.nav_updates, Icons.Outlined.DonutLarge, Icons.Filled.DonutLarge),
    PROFILE(R.string.nav_profile, Icons.Outlined.Person, Icons.Filled.Person),
}
