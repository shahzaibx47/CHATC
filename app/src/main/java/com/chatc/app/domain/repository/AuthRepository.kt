package com.chatc.app.domain.repository

import com.chatc.app.domain.model.SignUpRequest
import kotlinx.coroutines.flow.Flow

sealed interface SessionState {
    data object Loading : SessionState
    data object Unauthenticated : SessionState
    data class Authenticated(val userId: String) : SessionState
}

interface AuthRepository {
    val sessionState: Flow<SessionState>

    fun currentUserId(): String?

    suspend fun signInWithEmail(email: String, password: String, rememberMe: Boolean = true): Result<String>

    suspend fun signUp(request: SignUpRequest, photoUri: String?, onProgress: (Int) -> Unit = {}): Result<String>

    suspend fun sendPasswordReset(email: String): Result<Unit>

    suspend fun sendEmailVerification(): Result<Unit>

    suspend fun isEmailVerified(): Result<Boolean>

    suspend fun signOut()

    suspend fun deleteAccount(): Result<Unit>
}
