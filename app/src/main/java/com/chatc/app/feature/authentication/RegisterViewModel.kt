
package com.chatc.app.feature.authentication

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chatc.app.core.common.Validators
import com.chatc.app.domain.model.SignUpRequest
import com.chatc.app.domain.repository.AuthRepository
import com.chatc.app.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RegisterUiState(
    val photoUri: String? = null,
    val fullName: String = "",
    val username: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val acceptedTerms: Boolean = false,
    val loading: Boolean = false,
    val progress: Int = 0,
    val usernameChecking: Boolean = false,
    val usernameAvailable: Boolean? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
    val error: String? = null,
)

@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState = _uiState.asStateFlow()

    private var usernameJob: Job? = null

    fun onPhotoPicked(uri: String?) {
        _uiState.update { it.copy(photoUri = uri) }
    }

    fun onFullNameChange(value: String) {
        _uiState.update {
            it.copy(
                fullName = value,
                fieldErrors = it.fieldErrors - "fullName"
            )
        }
    }

    fun onEmailChange(value: String) {
        _uiState.update {
            it.copy(
                email = value,
                fieldErrors = it.fieldErrors - "email"
            )
        }
    }

    fun onPasswordChange(value: String) {
        _uiState.update {
            it.copy(
                password = value,
                fieldErrors = it.fieldErrors - "password" - "confirmPassword"
            )
        }
    }

    fun onConfirmPasswordChange(value: String) {
        _uiState.update {
            it.copy(
                confirmPassword = value,
                fieldErrors = it.fieldErrors - "confirmPassword"
            )
        }
    }

    fun onTermsChange(value: Boolean) {
        _uiState.update {
            it.copy(
                acceptedTerms = value,
                fieldErrors = it.fieldErrors - "terms"
            )
        }
    }

    fun onUsernameChange(value: String) {
        val clean = value.lowercase()
            .filter { it.isLetterOrDigit() || it == '_' }
            .take(24)

        _uiState.update {
            it.copy(
                username = clean,
                fieldErrors = it.fieldErrors - "username"
            )
        }

        usernameJob?.cancel()

        if (!Validators.isValidUsername(clean)) {
            _uiState.update {
                it.copy(
                    usernameChecking = false,
                    usernameAvailable = null
                )
            }
            return
        }

        usernameJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    usernameChecking = true,
                    usernameAvailable = null
                )
            }

            delay(450)

            val available = runCatching {
                userRepository.isUsernameAvailable(clean)
            }.getOrDefault(true)

            _uiState.update {
                it.copy(
                    usernameChecking = false,
                    usernameAvailable = available
                )
            }
        }
    }

    fun register() {
        val s = _uiState.value

        if (s.loading) return

        val errors = mutableMapOf<String, String>()

        if (!Validators.isValidFullName(s.fullName)) {
            errors["fullName"] = "Enter your full name"
        }

        if (!Validators.isValidUsername(s.username)) {
            errors["username"] = "Invalid username"
        }

        if (!Validators.isValidEmail(s.email)) {
            errors["email"] = "Enter a valid email address"
        }

        if (!Validators.isValidPassword(s.password)) {
            errors["password"] = "Min 8 characters with a letter and a number"
        }

        if (s.password != s.confirmPassword) {
            errors["confirmPassword"] = "Passwords do not match"
        }

        if (!s.acceptedTerms) {
            errors["terms"] = "Please accept Terms and Privacy Policy"
        }

        if (s.usernameAvailable == false) {
            errors["username"] = "Username is already taken"
        }

        if (errors.isNotEmpty()) {
            _uiState.update {
                it.copy(fieldErrors = errors)
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    loading = true,
                    error = null,
                    fieldErrors = emptyMap(),
                    progress = 0
                )
            }

            try {
                val result = authRepository.signUp(
                    request = SignUpRequest(
                        fullName = s.fullName.trim(),
                        username = s.username.trim().lowercase(),
                        email = s.email.trim().lowercase(),
                        password = s.password
                    ),
                    photoUri = s.photoUri,
                    onProgress = { progress ->
                        _uiState.update {
                            it.copy(progress = progress)
                        }
                    }
                )

                result.onSuccess {
                    _uiState.update {
                        it.copy(
                            loading = false,
                            progress = 100,
                            error = null
                        )
                    }
                }.onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            loading = false,
                            error = throwable.message
                                ?: "Registration failed"
                        )
                    }
                }

            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        loading = false,
                        error = e.message ?: "Registration failed"
                    )
                }
            }
        }
    }
}
