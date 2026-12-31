package com.chatc.app.data.remote.firebase

import com.chatc.app.core.common.Validators
import com.chatc.app.core.network.ChatcApi
import com.chatc.app.core.network.UserSyncRequest
import com.chatc.app.domain.model.SignUpRequest
import com.chatc.app.domain.repository.AuthRepository
import com.chatc.app.domain.repository.SessionState
import com.chatc.app.domain.repository.StorageRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Hybrid Auth Repository: Authentication handled exclusively via Firebase Auth
 * (Email/Password, Password Reset, Email Verification),
 * while User profile state & sync are handled via PostgreSQL REST backend (POST /api/users/sync).
 */
@Singleton
class FirebaseAuthRepository @Inject constructor(
    private val api: ChatcApi,
    private val storageRepository: StorageRepository,
) : AuthRepository {

    private val auth: FirebaseAuth get() = FirebaseAuth.getInstance()

    private val _sessionState = MutableStateFlow<SessionState>(SessionState.Loading)
    override val sessionState: Flow<SessionState> = _sessionState

    init {
        runCatching {
            auth.addAuthStateListener { fa ->
                val user = fa.currentUser
                _sessionState.value = if (user != null) {
                    SessionState.Authenticated(user.uid)
                } else {
                    SessionState.Unauthenticated
                }
            }
        }.onFailure {
            _sessionState.value = SessionState.Unauthenticated
        }
    }

    override fun currentUserId(): String? = auth.currentUser?.uid

    override suspend fun signInWithEmail(email: String, password: String, rememberMe: Boolean): Result<String> =
        runCatching {
            val clean = email.trim().lowercase()
            if (!Validators.isValidEmail(clean)) error("Enter a valid email address")
            if (password.isEmpty()) error("Enter your password")
            val result = auth.signInWithEmailAndPassword(clean, password).await()
            val user = result.user ?: error("Sign in failed")
            val uid = user.uid

            // Sync user details with PostgreSQL backend after successful login
            runCatching {
                api.syncUser(
                    UserSyncRequest(
                        firebaseUid = uid,
                        email = clean,
                        fullName = user.displayName ?: "User",
                        username = "user_${uid.take(6).lowercase()}",
                        photoUrl = user.photoUrl?.toString(),
                    )
                )
            }
            uid
        }


    override suspend fun signUp(
        request: SignUpRequest,
        photoUri: String?,
        onProgress: (Int) -> Unit,
    ): Result<String> = runCatching {

        val fullName = request.fullName.trim()
        val username = request.username.trim().lowercase()
        val email = request.email.trim().lowercase()

        if (!Validators.isValidFullName(fullName)) {
            error("Enter your full name")
        }

        if (!Validators.isValidUsername(username)) {
            error("Username must be 3-24 lowercase letters, numbers or underscore")
        }

        if (!Validators.isValidEmail(email)) {
            error("Enter a valid email address")
        }

        if (!Validators.isValidPassword(request.password)) {
            error("Password must be at least 8 characters with a letter and a number")
        }

        // STEP 1: Create Firebase account
        val created = auth.createUserWithEmailAndPassword(
            email,
            request.password
        ).await()

        val firebaseUser = created.user
            ?: error("Could not create account")

        val uid = firebaseUser.uid

        onProgress(10)

        // STEP 2: Upload profile image (optional)
        val photo: String? = if (photoUri != null) {
            runCatching {
                storageRepository.upload(
                    path = "avatars/$uid.jpg",
                    localUri = photoUri,
                    onProgress = { p ->
                        onProgress(20 + (p * 60 / 100))
                    }
                ).getOrNull()
            }.getOrNull()
        } else {
            null
        }

        // STEP 3: Sync profile with PostgreSQL
        // Backend failure must NOT delete Firebase account.
        onProgress(85)

        runCatching {
            api.syncUser(
                UserSyncRequest(
                    firebaseUid = uid,
                    email = email,
                    fullName = fullName,
                    username = username,
                    photoUrl = photo,
                    about = "Hey there! I am using CHATC."
                )
            )
        }

        // STEP 4: Send verification email
        runCatching {
            firebaseUser.sendEmailVerification().await()
        }

        onProgress(100)

        // STEP 5: Return authenticated Firebase UID
        uid
    }


    override suspend fun sendPasswordReset(email: String): Result<Unit> = runCatching {
        if (!Validators.isValidEmail(email)) error("Enter a valid email address")
        auth.sendPasswordResetEmail(email.trim().lowercase()).await()
    }

    override suspend fun sendEmailVerification(): Result<Unit> = runCatching {
        val user = auth.currentUser ?: error("Not signed in")
        user.sendEmailVerification().await()
    }

    override suspend fun isEmailVerified(): Result<Boolean> = runCatching {
        val user = auth.currentUser ?: return@runCatching false
        user.reload().await()
        user.isEmailVerified
    }

    override suspend fun signOut() {
        auth.signOut()
    }

    override suspend fun deleteAccount(): Result<Unit> = runCatching {
        val user = auth.currentUser ?: error("Not signed in")
        try {
            user.delete().await()
        } catch (e: Exception) {
            error("Please sign in again before deleting your account.")
        }
    }
}
