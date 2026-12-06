package com.logit.app.auth.signup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logit.app.auth.AuthApi
import com.logit.app.auth.AuthMessages
import com.logit.app.auth.LegalInfo
import com.logit.app.auth.SignupRequest
import com.logit.app.core.network.ApiResult
import com.logit.app.core.session.SessionManager
import com.logit.app.domain.EmailValidator
import com.logit.app.domain.PasswordAssessment
import com.logit.app.domain.PasswordPolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SignupState(
    val firstName: String = "",
    val lastName: String = "",
    val email: String = "",
    val password: String = "",
    val ownTraining: Boolean = false,
    val consent: Boolean = false,
    val healthDataConsent: Boolean = false,
    val submitting: Boolean = false,
    val firstNameError: String? = null,
    val lastNameError: String? = null,
    val emailError: String? = null,
    /** The email belongs to an existing account; the screen offers login (spec edge case). */
    val emailTaken: Boolean = false,
    val passwordError: String? = null,
    val consentError: String? = null,
    val healthDataConsentError: String? = null,
    val networkError: Boolean = false,
    val generalError: String? = null,
    /** First name of the created account; set once signup succeeded. */
    val createdFirstName: String? = null,
) {
    val passwordAssessment: PasswordAssessment get() = PasswordPolicy.assess(password)

    /** "Create account" is enabled only for a form that passes the local rules (FR-011b, UC11 5b). */
    val canSubmit: Boolean
        get() = nameError(firstName) == null && nameError(lastName) == null && EmailValidator.isValid(email) &&
            passwordAssessment.violation == null && consent && healthDataConsent
}

/** Local rule for the first and last name (FR-010); the backend checks the same. */
internal fun nameError(value: String): String? = when {
    value.isBlank() -> AuthMessages.NAME_REQUIRED
    value.trim().length > 100 -> AuthMessages.NAME_TOO_LONG
    else -> null
}

/** Coach signup (US1, UC11, FR-010 – FR-018). */
class SignupViewModel(private val api: AuthApi, private val sessions: SessionManager) : ViewModel() {
    private val _state = MutableStateFlow(SignupState())
    val state: StateFlow<SignupState> = _state.asStateFlow()

    private var legal: LegalInfo? = null

    init {
        viewModelScope.launch { (api.legal() as? ApiResult.Success)?.let { legal = it.value } }
    }

    val privacyUrl: String? get() = legal?.privacyUrl

    fun onFirstNameChange(value: String) = _state.update { it.copy(firstName = value, firstNameError = null) }
    fun onLastNameChange(value: String) = _state.update { it.copy(lastName = value, lastNameError = null) }
    fun onEmailChange(value: String) = _state.update { it.copy(email = value, emailError = null, emailTaken = false) }
    /** A filled-in email with an invalid format is pointed out as soon as the user leaves the field (FR-011b). */
    fun onEmailFocusLost() = _state.update {
        if (it.email.isNotBlank() && !EmailValidator.isValid(it.email)) it.copy(emailError = AuthMessages.EMAIL_INVALID) else it
    }
    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, passwordError = null) }
    fun onOwnTrainingChange(value: Boolean) = _state.update { it.copy(ownTraining = value) }
    fun onConsentChange(value: Boolean) = _state.update { it.copy(consent = value, consentError = null) }
    fun onHealthDataConsentChange(value: Boolean) = _state.update { it.copy(healthDataConsent = value, healthDataConsentError = null) }

    /**
     * The button is disabled for an invalid form ([SignupState.canSubmit]); the local validation
     * stays as a safeguard and shows every missing condition at once (UC11 5b).
     */
    fun submit() {
        val s = _state.value
        if (s.submitting) return
        val validated = s.copy(
            firstNameError = nameError(s.firstName),
            lastNameError = nameError(s.lastName),
            emailError = if (EmailValidator.isValid(s.email)) null else AuthMessages.EMAIL_INVALID,
            passwordError = s.passwordAssessment.violation?.let(AuthMessages::passwordError),
            consentError = if (s.consent) null else AuthMessages.CONSENT_REQUIRED,
            healthDataConsentError = if (s.healthDataConsent) null else AuthMessages.HEALTH_DATA_CONSENT_REQUIRED,
            networkError = false,
            generalError = null,
        )
        val hasErrors = listOf(
            validated.firstNameError, validated.lastNameError, validated.emailError,
            validated.passwordError, validated.consentError, validated.healthDataConsentError,
        ).any { it != null }
        _state.value = validated.copy(submitting = !hasErrors)
        if (hasErrors) return

        viewModelScope.launch {
            val legalInfo = legal ?: when (val result = api.legal()) {
                is ApiResult.Success -> result.value.also { legal = it }
                else -> {
                    _state.update { it.copy(submitting = false, networkError = true) }
                    return@launch
                }
            }
            val request = SignupRequest(
                firstName = s.firstName.trim(),
                lastName = s.lastName.trim(),
                email = EmailValidator.normalize(s.email),
                password = s.password,
                ownTrainingEnabled = s.ownTraining,
                consentVersion = legalInfo.version,
                healthDataConsent = s.healthDataConsent,
            )
            when (val result = api.signup(request)) {
                is ApiResult.Success -> {
                    sessions.signIn(result.value)
                    _state.update { it.copy(submitting = false, createdFirstName = result.value.user.firstName) }
                }
                is ApiResult.Failure -> handleFailure(result)
                ApiResult.NetworkError -> _state.update { it.copy(submitting = false, networkError = true) }
            }
        }
    }

    /** Server-side errors keep every value except the password (UC11 5a, FR-014). */
    private fun handleFailure(failure: ApiResult.Failure) {
        if (failure.fieldErrors.any { it.code == "CONSENT_VERSION_OUTDATED" }) {
            legal = null
            viewModelScope.launch { (api.legal() as? ApiResult.Success)?.let { legal = it.value } }
        }
        _state.update { s ->
            var next = s.copy(submitting = false, password = "")
            if (failure.code == "EMAIL_TAKEN") next = next.copy(emailError = AuthMessages.EMAIL_TAKEN, emailTaken = true)
            failure.fieldErrors.forEach { e ->
                next = when (e.field) {
                    "firstName" -> next.copy(firstNameError = nameMessage(e.code))
                    "lastName" -> next.copy(lastNameError = nameMessage(e.code))
                    "email" -> if (e.code == "EMAIL_TAKEN") next else next.copy(emailError = AuthMessages.EMAIL_INVALID)
                    "password" -> next.copy(passwordError = AuthMessages.passwordError(e.code))
                    "consentVersion" -> next.copy(
                        consent = false,
                        consentError = if (e.code == "CONSENT_VERSION_OUTDATED") AuthMessages.CONSENT_OUTDATED else AuthMessages.CONSENT_REQUIRED,
                    )
                    "healthDataConsent" -> next.copy(healthDataConsent = false, healthDataConsentError = AuthMessages.HEALTH_DATA_CONSENT_REQUIRED)
                    else -> next
                }
            }
            if (failure.fieldErrors.isEmpty() && failure.code != "EMAIL_TAKEN") next = next.copy(generalError = AuthMessages.SOMETHING_WENT_WRONG)
            next
        }
    }

    private fun nameMessage(code: String) = if (code == "NAME_TOO_LONG") AuthMessages.NAME_TOO_LONG else AuthMessages.NAME_REQUIRED
}
