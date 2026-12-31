package com.chatc.app.feature.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chatc.app.core.security.AppLockManager
import com.chatc.app.domain.model.AppSettings
import com.chatc.app.domain.repository.AuthRepository
import com.chatc.app.domain.repository.ChatRepository
import com.chatc.app.domain.repository.SettingsRepository
import com.chatc.app.domain.repository.SessionState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    authRepository: AuthRepository,
    settingsRepository: SettingsRepository,
    private val appLockManager: AppLockManager,
    chatRepository: ChatRepository,
) : ViewModel() {

    val sessionState: StateFlow<SessionState> = authRepository.sessionState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SessionState.Loading)

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    val appLocked: StateFlow<Boolean> = combine(
        settingsRepository.settings.map { it.appLockEnabled }.distinctUntilChanged(),
        appLockManager.unlocked,
    ) { enabled, unlocked -> enabled && !unlocked }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val unreadChats: StateFlow<Int> = chatRepository.observeChats(false)
        .map { chats -> chats.sumOf { it.unreadCount } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun unlock() {
        appLockManager.markUnlocked()
    }
}
