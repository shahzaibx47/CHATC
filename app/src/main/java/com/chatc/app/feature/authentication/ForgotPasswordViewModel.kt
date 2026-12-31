package com.chatc.app.feature.authentication

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chatc.app.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ForgotPasswordUiState(
    val email: String = "",
    val loading: Boolean = false,
    val sent: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class ForgotPasswordViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ForgotPasswordUiState())
    val uiState = _uiState.asStateFlow()

    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value, error = null) }

    fun submit() {
        val s = _uiState.value
        if (s.loading) return
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, error = null) }
            authRepository.sendPasswordReset(s.email.trim())
                .onSuccess { _uiState.update { it.copy(loading = false, sent = true) } }
                .onFailure { t -> _uiState.update { it.copy(loading = false, error = t.message ?: "Could not send reset email") } }
        }
    }
}
