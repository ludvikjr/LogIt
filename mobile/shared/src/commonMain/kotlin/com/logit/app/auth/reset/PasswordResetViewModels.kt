package com.logit.app.auth.reset

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logit.app.auth.AuthApi
import com.logit.app.auth.AuthMessages
import com.logit.app.core.network.ApiResult
import com.logit.app.domain.EmailValidator
import com.logit.app.domain.PasswordAssessment
import com.logit.app.domain.PasswordPolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ForgotPasswordState(
    val email: String = "",
    val submitting: Boolean = false,
    val emailError: String? = null,
    val networkError: Boolean = false,
    /** Normalized email the request was sent for; set once the request succeeded. */
    val sentTo: String? = null,
)

/** Password reset request (US3, UC10 3a.1 – 3a.3, FR-020, FR-021). */
class ForgotPasswordViewModel(private val api: AuthApi, initialEmail: String?) : ViewModel() {
    private val _state = MutableStateFlow(ForgotPasswordState(email = initialEmail.orEmpty()))
    val state: StateFlow<ForgotPasswordState> = _state.asStateFlow()

    fun onEmailChange(value: String) = _state.update { it.copy(email = value, emailError = null, networkError = false) }

    fun submit() {
        val s = _state.value
        if (s.submitting) return
        if (!EmailValidator.isValid(s.email)) {
            _state.update { it.copy(emailError = AuthMessages.EMAIL_INVALID) }
            return
        }
        val email = EmailValidator.normalize(s.email)
        _state.update { it.copy(submitting = true, networkError = false) }
        viewModelScope.launch {
            when (val result = api.requestPasswordReset(email)) {
                is ApiResult.Success -> _state.update { it.copy(submitting = false, sentTo = email) }
                is ApiResult.Failure -> _state.update {
                    it.copy(submitting = false, emailError = if (result.code == "VALIDATION_FAILED") AuthMessages.EMAIL_INVALID else AuthMessages.SOMETHING_WENT_WRONG)
                }
                ApiResult.NetworkError -> _state.update { it.copy(submitting = false, networkError = true) }
            }
        }
    }
}

sealed interface ResetLinkStatus {
    data object Checking : ResetLinkStatus
    data class Valid(val email: String) : ResetLinkStatus
    data object Invalid : ResetLinkStatus
    data object Offline : ResetLinkStatus
}

data class SetNewPasswordState(
    val link: ResetLinkStatus = ResetLinkStatus.Checking,
    val password: String = "",
    val submitting: Boolean = false,
    val passwordError: String? = null,
    val networkError: Boolean = false,
    /** Email of the account; set once the new password was saved. */
    val completedEmail: String? = null,
) {
    val passwordAssessment: PasswordAssessment get() = PasswordPolicy.assess(password)
}

/** Setting a new password from the emailed link (US3, UC10 3a.4 – 3a.6, 3a.4a, 3a.5a). */
class SetNewPasswordViewModel(private val api: AuthApi, private val token: String) : ViewModel() {
    private val _state = MutableStateFlow(SetNewPasswordState())
    val state: StateFlow<SetNewPasswordState> = _state.asStateFlow()

    init {
        verify()
    }

    fun verify() {
        _state.update { it.copy(link = ResetLinkStatus.Checking) }
        viewModelScope.launch {
            val status = when (val result = api.verifyResetToken(token)) {
                is ApiResult.Success -> ResetLinkStatus.Valid(result.value.email)
                is ApiResult.Failure -> ResetLinkStatus.Invalid
                ApiResult.NetworkError -> ResetLinkStatus.Offline
            }
            _state.update { it.copy(link = status) }
        }
    }

    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, passwordError = null, networkError = false) }

    fun submit() {
        val s = _state.value
        if (s.submitting || s.link !is ResetLinkStatus.Valid) return
        s.passwordAssessment.violation?.let { violation ->
            _state.update { it.copy(passwordError = AuthMessages.passwordError(violation)) }
            return
        }
        _state.update { it.copy(submitting = true, networkError = false) }
        viewModelScope.launch {
            when (val result = api.completePasswordReset(token, s.password)) {
                is ApiResult.Success -> _state.update { it.copy(submitting = false, completedEmail = result.value.email) }
                is ApiResult.Failure -> _state.update {
                    when {
                        result.status == 410 -> it.copy(submitting = false, link = ResetLinkStatus.Invalid)
                        result.fieldErrors.isNotEmpty() -> it.copy(
                            submitting = false,
                            passwordError = AuthMessages.passwordError(result.fieldErrors.first().code),
                        )
                        else -> it.copy(submitting = false, passwordError = AuthMessages.SOMETHING_WENT_WRONG)
                    }
                }
                ApiResult.NetworkError -> _state.update { it.copy(submitting = false, networkError = true) }
            }
        }
    }
}

data class ResendLinkState(val submitting: Boolean = false, val networkError: Boolean = false, val sent: Boolean = false)

/** "Request new link" for an expired or used link (US3, UC10 3a.4a, FR-022a). */
class ResendLinkViewModel(private val api: AuthApi, private val token: String) : ViewModel() {
    private val _state = MutableStateFlow(ResendLinkState())
    val state: StateFlow<ResendLinkState> = _state.asStateFlow()

    fun resend() {
        if (_state.value.submitting) return
        _state.update { it.copy(submitting = true, networkError = false) }
        viewModelScope.launch {
            when (api.resendResetLink(token)) {
                is ApiResult.Success, is ApiResult.Failure -> _state.update { it.copy(submitting = false, sent = true) }
                ApiResult.NetworkError -> _state.update { it.copy(submitting = false, networkError = true) }
            }
        }
    }
}
