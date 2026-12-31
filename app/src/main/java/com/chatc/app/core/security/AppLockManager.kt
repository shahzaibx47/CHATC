package com.chatc.app.core.security

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** In-memory app-lock state: resets (locks again) on every cold start. */
@Singleton
class AppLockManager @Inject constructor() {
    private val _unlocked = MutableStateFlow(false)
    val unlocked: StateFlow<Boolean> = _unlocked.asStateFlow()

    fun markUnlocked() {
        _unlocked.value = true
    }

    fun lock() {
        _unlocked.value = false
    }
}
