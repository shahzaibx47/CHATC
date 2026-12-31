
package com.chatc.app.data.remote.api

import com.chatc.app.core.common.Validators
import com.chatc.app.core.database.UserDao
import com.chatc.app.core.network.ChatcApi
import com.chatc.app.core.network.FcmTokenRequest
import com.chatc.app.core.network.OnlineStatusRequest
import com.chatc.app.core.network.ProfileRequest
import com.chatc.app.core.network.UserBatchRequest
import com.chatc.app.data.mapper.toDomain
import com.chatc.app.data.mapper.toDto
import com.chatc.app.data.mapper.toEntity
import com.chatc.app.domain.model.PrivacySettings
import com.chatc.app.domain.model.User
import com.chatc.app.domain.repository.StorageRepository
import com.chatc.app.domain.repository.UserRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ApiUserRepository @Inject constructor(
    private val api: ChatcApi,
    private val userDao: UserDao,
    private val storageRepository: StorageRepository,
) : UserRepository {

    private val currentUid: String?
        get() = FirebaseAuth.getInstance().currentUser?.uid

    override fun observeUser(userId: String): Flow<User?> =
        userDao.observeUser(userId).map { it?.toDomain() }

    override fun observeCurrentUser(): Flow<User?> {
        val uid = currentUid
            ?: return userDao.observeUser("").map { it?.toDomain() }

        return userDao.observeUser(uid).map { it?.toDomain() }
    }

    override fun observeAllUsers(): Flow<List<User>> =
        userDao.observeAll().map { entities ->
            entities.map { it.toDomain() }
        }

    override suspend fun getUser(userId: String): User? {
        val local = userDao.getUser(userId)?.toDomain()

        return runCatching {
            val remote = api.getUser(userId).toDomain()
            userDao.upsert(remote.toEntity())
            remote
        }.getOrDefault(local)
    }

    override suspend fun getUsers(ids: List<String>): List<User> {
        if (ids.isEmpty()) return emptyList()

        val local = userDao.getUsers(ids).map { it.toDomain() }

        return runCatching {
            val remote = api.getUsersBatch(
                UserBatchRequest(ids)
            ).map { it.toDomain() }

            userDao.upsertAll(remote.map { it.toEntity() })
            remote
        }.getOrDefault(local)
    }

    override suspend fun searchUsers(query: String): List<User> {
        val clean = query.trim()

        // Backend requires at least 2 characters.
        if (clean.length < 2) return emptyList()

        val myId = currentUid ?: return emptyList()

        return runCatching {
            // Backend response: { success, count, users }
            val response = api.searchUsers(clean)

            // Convert response users into domain models.
            val remote = response.users.map { it.toDomain() }

            // Save search results in local database.
            userDao.upsertAll(
                remote.map { it.toEntity() }
            )

            // Never show the current user in search results.
            remote.filter { it.id != myId }

        }.getOrElse {
            // If API fails, use locally cached search results.
            userDao.searchExcluding(clean, myId)
                .map { it.toDomain() }
        }
    }

    override suspend fun getAllUsersExceptMe(): List<User> {
        val myId = currentUid ?: ""

        return runCatching {
            val remote = api.getAllUsers().map { it.toDomain() }

            userDao.upsertAll(remote.map { it.toEntity() })

            remote.filter { it.id != myId }
        }.getOrElse {
            userDao.getAllExcept(myId).map { it.toDomain() }
        }
    }

    // -------------------------------------------------------------------------
    // Create / Update User Profile + Profile Photo Upload
    // -------------------------------------------------------------------------

    override suspend fun updateProfile(
        fullName: String?,
        username: String?,
        about: String?,
        photoUri: String?,
        onPhotoProgress: (Int) -> Unit,
    ): Result<Unit> = runCatching {

        val uid = currentUid ?: error("Not authenticated")

        val existingUser = userDao.getUser(uid)?.toDomain()

        val finalName = fullName
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: existingUser?.fullName.orEmpty()

        val finalUsername = username
            ?.trim()
            ?.lowercase()
            ?.takeIf { it.isNotBlank() }
            ?: existingUser?.username.orEmpty()

        require(finalName.isNotBlank()) {
            "Full name is required."
        }

        require(finalUsername.isNotBlank()) {
            "Username is required."
        }

        require(Validators.isValidUsername(finalUsername)) {
            "Please enter a valid username."
        }

        // Create or update profile on backend.
        val response = api.createProfile(
            ProfileRequest(
                fullName = finalName,
                username = finalUsername
            )
        )

        require(response.success) {
            response.message ?: "Profile creation failed."
        }

        // Convert backend response to domain user.
        var savedUser = response.user.toDomain()

        // Save basic profile locally first.
        userDao.upsert(savedUser.toEntity())

        // Upload selected profile photo if provided.
        if (!photoUri.isNullOrBlank()) {

            onPhotoProgress(0)

            val uploadResult = storageRepository.upload(
                path = "profile/$uid",
                localUri = photoUri,
                onProgress = onPhotoProgress
            )

            val uploadedPhotoUrl = uploadResult.getOrThrow()

            require(uploadedPhotoUrl.isNotBlank()) {
                "Profile photo URL is empty."
            }

            // Update local user with ImageKit URL.
            savedUser = savedUser.copy(
                photoUrl = uploadedPhotoUrl
            )

            userDao.upsert(savedUser.toEntity())
        }
    }

    // -------------------------------------------------------------------------
    // Privacy
    // -------------------------------------------------------------------------

    override suspend fun updatePrivacy(
        privacy: PrivacySettings
    ): Result<Unit> = runCatching {

        val updatedUser = api.updatePrivacy(
            privacy.toDto()
        ).toDomain()

        userDao.upsert(updatedUser.toEntity())
    }

    // -------------------------------------------------------------------------
    // Username Availability
    // -------------------------------------------------------------------------

    override suspend fun isUsernameAvailable(
        username: String
    ): Boolean {

        val clean = username.trim().lowercase()

        if (!Validators.isValidUsername(clean)) {
            return false
        }

        val me = currentUid

        return runCatching {
            api.isUsernameAvailable(clean).available
        }.getOrElse {
            val local = userDao.findByUsername(clean) ?: return true
            local.id == me
        }
    }

    // -------------------------------------------------------------------------
    // Online Status
    // -------------------------------------------------------------------------

    override suspend fun setOnline(isOnline: Boolean) {
        runCatching {
            api.setOnline(
                OnlineStatusRequest(isOnline)
            )
        }
    }

    override suspend fun touchLastSeen() {
        runCatching {
            api.touchLastSeen()
        }
    }

    // -------------------------------------------------------------------------
    // FCM
    // -------------------------------------------------------------------------

    override suspend fun registerFcmToken(token: String) {
        runCatching {
            api.registerFcmToken(
                FcmTokenRequest(token)
            )
        }
    }

    // -------------------------------------------------------------------------
    // Email Verification
    // -------------------------------------------------------------------------

    override suspend fun verifyEmail(): Result<Unit> = runCatching {

        val firebaseUser = FirebaseAuth.getInstance().currentUser
            ?: error("Not signed in")

        firebaseUser.reload().await()

        if (!firebaseUser.isEmailVerified) {
            error(
                "Open the verification link sent to your email, then tap Verify again."
            )
        }
    }
}
