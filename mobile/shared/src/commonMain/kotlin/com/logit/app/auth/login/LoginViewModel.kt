package com.logit.app.auth.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logit.app.auth.AuthApi
import com.logit.app.auth.AuthMessages
import com.logit.app.auth.CurrentUser
import com.logit.app.core.network.ApiResult
import com.logit.app.core.session.SessionManager
import com.logit.app.domain.EmailValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginState(
    val email: String = "",
    val password: String = "",
    val submitting: Boolean = false,
    /** Message below the password field (invalid credentials, lockout, network), research R12. */
    val error: String? = null,
    val networkError: Boolean = false,
    /** The logged-in user; set once login succeeded. */
    val loggedIn: CurrentUser? = null,
)

/** Login with email and password (US2, UC10 main flow, 4a; FR-001 – FR-008). */
class LoginViewModel(
    private val api: AuthApi,
    private val sessions: SessionManager,
    initialEmail: String? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(LoginState(email = initialEmail.orEmpty()))
    val state: StateFlow<LoginState> = _state.asStateFlow()

    fun onEmailChange(value: String) = _state.update { it.copy(email = value, error = null, networkError = false) }
    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, error = null, networkError = false) }

    fun submit() {
        val s = _state.value
        if (s.submitting) return
        if (s.email.isBlank() || s.password.isEmpty()) {
            _state.update { it.copy(error = AuthMessages.INVALID_CREDENTIALS) }
            return
        }
        _state.update { it.copy(submitting = true, error = null, networkError = false) }
        viewModelScope.launch {
            when (val result = api.login(EmailValidator.normalize(s.email), s.password)) {
                is ApiResult.Success -> {
                    sessions.signIn(result.value)
                    _state.update { it.copy(submitting = false, loggedIn = result.value.user) }
                }
                // The email stays filled in after every failure (UC10 4a.2).
                is ApiResult.Failure -> _state.update {
                    it.copy(
                        submitting = false,
                        error = when (result.code) {
                            "TOO_MANY_ATTEMPTS" -> AuthMessages.tooManyAttempts(result.retryAfterSeconds)
                            "INVALID_CREDENTIALS" -> AuthMessages.INVALID_CREDENTIALS
                            else -> AuthMessages.SOMETHING_WENT_WRONG
                        },
                    )
                }
                ApiResult.NetworkError -> _state.update {
                    it.copy(submitting = false, error = AuthMessages.NETWORK_ERROR, networkError = true)
                }
            }
        }
    }
}
