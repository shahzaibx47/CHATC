package com.chatc.app.core.notifications

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/** Carries "open this chat" events coming from notifications / intents to the NavHost. */
@Singleton
class NavigationBus @Inject constructor() {
    private val _openChat = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val openChat = _openChat.asSharedFlow()

    fun requestOpenChat(chatId: String) {
        _openChat.tryEmit(chatId)
    }
}
