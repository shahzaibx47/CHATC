package com.chatc.app.domain.repository

import com.chatc.app.domain.model.PrivacySettings
import com.chatc.app.domain.model.User
import kotlinx.coroutines.flow.Flow

interface UserRepository {
    fun observeUser(userId: String): Flow<User?>
    fun observeCurrentUser(): Flow<User?>
    fun observeAllUsers(): Flow<List<User>>
    suspend fun getUser(userId: String): User?
    suspend fun getUsers(ids: List<String>): List<User>
    suspend fun searchUsers(query: String): List<User>
    suspend fun getAllUsersExceptMe(): List<User>

    suspend fun updateProfile(
        fullName: String? = null,
        username: String? = null,
        about: String? = null,
        photoUri: String? = null,
        onPhotoProgress: (Int) -> Unit = {},
    ): Result<Unit>

    suspend fun updatePrivacy(privacy: PrivacySettings): Result<Unit>
    suspend fun isUsernameAvailable(username: String): Boolean
    suspend fun setOnline(isOnline: Boolean)
    suspend fun touchLastSeen()
    suspend fun registerFcmToken(token: String)
    suspend fun verifyEmail(): Result<Unit>
}
