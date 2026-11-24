package com.logit.app.coach

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logit.app.auth.AuthMessages
import com.logit.app.core.network.ApiResult
import com.logit.app.domain.EmailValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class InviteClientState(
    val firstName: String = "",
    val lastName: String = "",
    val email: String = "",
    val submitting: Boolean = false,
    val firstNameError: String? = null,
    val lastNameError: String? = null,
    val emailError: String? = null,
    val networkError: Boolean = false,
    val generalError: String? = null,
    /** The created invite; set once sending succeeded. */
    val sent: InvitedClient? = null,
)

/**
 * Invite form (UC01 1–2, FR-001 – FR-003). With [resendClientId] it resends an expired invite
 * with the values prefilled from the list (UC01 3a.4, FR-021). Values are kept on every error.
 */
class InviteClientViewModel(
    private val api: CoachApi,
    private val resendClientId: String? = null,
    prefill: InviteRequest? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(
        InviteClientState(firstName = prefill?.firstName.orEmpty(), lastName = prefill?.lastName.orEmpty(), email = prefill?.email.orEmpty()),
    )
    val state: StateFlow<InviteClientState> = _state.asStateFlow()

    val isResend: Boolean get() = resendClientId != null

    fun onFirstNameChange(value: String) = _state.update { it.copy(firstName = value, firstNameError = null) }
    fun onLastNameChange(value: String) = _state.update { it.copy(lastName = value, lastNameError = null) }
    fun onEmailChange(value: String) = _state.update { it.copy(email = value, emailError = null) }

    fun submit() {
        val s = _state.value
        if (s.submitting) return
        val validated = s.copy(
            firstNameError = nameError(s.firstName),
            lastNameError = nameError(s.lastName),
            emailError = if (EmailValidator.isValid(s.email)) null else AuthMessages.EMAIL_INVALID,
            networkError = false,
            generalError = null,
        )
        val hasErrors = listOf(validated.firstNameError, validated.lastNameError, validated.emailError).any { it != null }
        _state.value = validated.copy(submitting = !hasErrors)
        if (hasErrors) return

        viewModelScope.launch {
            val request = InviteRequest(s.firstName.trim(), s.lastName.trim(), EmailValidator.normalize(s.email))
            val result = if (resendClientId != null) api.resend(resendClientId, request) else api.invite(request)
            when (result) {
                is ApiResult.Success -> _state.update { it.copy(submitting = false, sent = result.value) }
                is ApiResult.Failure -> handleFailure(result)
                ApiResult.NetworkError -> _state.update { it.copy(submitting = false, networkError = true) }
            }
        }
    }

    private fun handleFailure(failure: ApiResult.Failure) {
        _state.update { s ->
            var next = s.copy(submitting = false)
            when (failure.code) {
                "EMAIL_TAKEN" -> next = next.copy(emailError = CoachMessages.EMAIL_TAKEN)
                "INVITE_STILL_PENDING" -> next = next.copy(generalError = CoachMessages.INVITE_STILL_PENDING)
                "NOT_FOUND" -> next = next.copy(generalError = CoachMessages.INVITE_GONE)
            }
            failure.fieldErrors.forEach { e ->
                next = when (e.field) {
                    "firstName" -> next.copy(firstNameError = nameMessage(e.code))
                    "lastName" -> next.copy(lastNameError = nameMessage(e.code))
                    "email" -> if (e.code == "EMAIL_TAKEN") next else next.copy(emailError = AuthMessages.EMAIL_INVALID)
                    else -> next
                }
            }
            val handled = next.firstNameError != null || next.lastNameError != null || next.emailError != null || next.generalError != null
            if (!handled) next = next.copy(generalError = AuthMessages.SOMETHING_WENT_WRONG)
            next
        }
    }

    private fun nameError(value: String): String? = when {
        value.isBlank() -> AuthMessages.NAME_REQUIRED
        value.trim().length > 100 -> AuthMessages.NAME_TOO_LONG
        else -> null
    }

    private fun nameMessage(code: String) = if (code == "NAME_TOO_LONG") AuthMessages.NAME_TOO_LONG else AuthMessages.NAME_REQUIRED
}
