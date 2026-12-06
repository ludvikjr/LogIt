package com.logit.app.invite

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logit.app.auth.AuthApi
import com.logit.app.auth.AuthMessages
import com.logit.app.auth.LegalInfo
import com.logit.app.core.network.ApiResult
import com.logit.app.core.session.SessionManager
import com.logit.app.domain.PasswordAssessment
import com.logit.app.domain.PasswordPolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

data class ActivationState(
    val verifying: Boolean = true,
    val verifyFailed: Boolean = false,
    /** Link state from `/invites/verify` (see [LinkState]); null until known. */
    val link: String? = null,
    val coachFirstName: String = "",
    val email: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val password: String = "",
    val passwordError: String? = null,
    val dateOfBirth: LocalDate? = null,
    val heightCm: String = "",
    val weightKg: String = "",
    val phone: String = "",
    val firstNameError: String? = null,
    val lastNameError: String? = null,
    val dateOfBirthError: String? = null,
    val heightError: String? = null,
    val weightError: String? = null,
    val phoneError: String? = null,
    /** The explicit consent to the processing of health data (002 FR-013a). */
    val healthDataConsent: Boolean = false,
    val healthDataConsentError: String? = null,
    val submitting: Boolean = false,
    val networkError: Boolean = false,
    val generalError: String? = null,
    /** The server rejected the password; the app returns to the password step (research R3). */
    val returnToPassword: Boolean = false,
    /** Set once the account is active and the client is logged in. */
    val activated: Boolean = false,
    val requestingNew: Boolean = false,
    val newInviteRequested: Boolean = false,
) {
    val passwordAssessment: PasswordAssessment get() = PasswordPolicy.assess(password)

    override fun toString() = "ActivationState(link=$link, step values=***)"
}

/**
 * Client onboarding from an invite link (UC01 3–6, 3a; FR-008 – FR-019). One instance is shared by
 * the accept, password and details steps; values are kept across the steps and on every error and
 * are sent in a single activation request (research R3).
 */
class ActivationViewModel(
    private val token: String,
    private val inviteApi: InviteApi,
    private val authApi: AuthApi,
    private val sessions: SessionManager,
    private val today: () -> LocalDate = { Clock.System.todayIn(TimeZone.currentSystemDefault()) },
) : ViewModel() {
    private val _state = MutableStateFlow(ActivationState())
    val state: StateFlow<ActivationState> = _state.asStateFlow()

    private var legal: LegalInfo? = null

    val privacyUrl: String? get() = legal?.privacyUrl

    init {
        verify()
        viewModelScope.launch { (authApi.legal() as? ApiResult.Success)?.let { legal = it.value } }
    }

    fun verify() {
        _state.update { it.copy(verifying = true, verifyFailed = false) }
        viewModelScope.launch {
            when (val result = inviteApi.verify(token)) {
                is ApiResult.Success -> applyVerify(result.value)
                else -> _state.update { it.copy(verifying = false, verifyFailed = true) }
            }
        }
    }

    private fun applyVerify(response: VerifyResponse) {
        val invite = response.invite
        _state.update { s ->
            s.copy(
                verifying = false,
                link = response.status,
                coachFirstName = invite?.coachFirstName ?: response.coachFirstName.orEmpty(),
                email = invite?.email ?: s.email,
                // Names from the invite are only a starting point; the client may correct them.
                firstName = s.firstName.ifEmpty { invite?.firstName.orEmpty() },
                lastName = s.lastName.ifEmpty { invite?.lastName.orEmpty() },
            )
        }
    }

    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, passwordError = null, returnToPassword = false) }
    fun onFirstNameChange(value: String) = _state.update { it.copy(firstName = value, firstNameError = null) }
    fun onLastNameChange(value: String) = _state.update { it.copy(lastName = value, lastNameError = null) }
    fun onDateOfBirthChange(value: LocalDate) = _state.update { it.copy(dateOfBirth = value, dateOfBirthError = null) }
    fun onHeightChange(value: String) = _state.update { it.copy(heightCm = value.filter(Char::isDigit).take(3), heightError = null) }
    fun onWeightChange(value: String) =
        _state.update { it.copy(weightKg = value.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(5), weightError = null) }
    fun onPhoneChange(value: String) = _state.update { it.copy(phone = value.take(20), phoneError = null) }
    fun onHealthDataConsentChange(value: Boolean) = _state.update { it.copy(healthDataConsent = value, healthDataConsentError = null) }

    /** Validates the password locally before the details step (UC01 4); true when the client may continue. */
    fun continueFromPassword(): Boolean {
        val error = _state.value.passwordAssessment.violation?.let(AuthMessages::passwordError)
        _state.update { it.copy(passwordError = error, returnToPassword = false) }
        return error == null
    }

    fun returnedToPassword() = _state.update { it.copy(returnToPassword = false) }

    /** Validates the details and activates the account in one request (UC01 5–6, FR-016). */
    fun activate() {
        val s = _state.value
        if (s.submitting) return
        val height = ClientDetailsRules.parseHeight(s.heightCm)
        val weight = ClientDetailsRules.parseWeight(s.weightKg)
        val phone = ClientDetailsRules.normalizePhone(s.phone)
        val validated = s.copy(
            firstNameError = nameError(s.firstName),
            lastNameError = nameError(s.lastName),
            dateOfBirthError = ClientDetailsRules.dateOfBirthError(s.dateOfBirth, today()),
            heightError = if (height == null) InviteMessages.HEIGHT_INVALID else null,
            weightError = if (weight == null) InviteMessages.WEIGHT_INVALID else null,
            phoneError = if (phone is ClientDetailsRules.PhoneResult.Invalid) InviteMessages.PHONE_INVALID else null,
            healthDataConsentError = if (s.healthDataConsent) null else AuthMessages.HEALTH_DATA_CONSENT_REQUIRED,
            networkError = false,
            generalError = null,
        )
        val hasErrors = listOf(
            validated.firstNameError, validated.lastNameError, validated.dateOfBirthError,
            validated.heightError, validated.weightError, validated.phoneError, validated.healthDataConsentError,
        ).any { it != null }
        _state.value = validated.copy(submitting = !hasErrors)
        if (hasErrors) return

        viewModelScope.launch {
            val legalInfo = legal ?: when (val result = authApi.legal()) {
                is ApiResult.Success -> result.value.also { legal = it }
                else -> {
                    _state.update { it.copy(submitting = false, networkError = true) }
                    return@launch
                }
            }
            val request = ActivationRequest(
                token = token,
                password = s.password,
                firstName = s.firstName.trim(),
                lastName = s.lastName.trim(),
                dateOfBirth = s.dateOfBirth.toString(),
                heightCm = height!!,
                weightKg = weight!!,
                phone = (phone as? ClientDetailsRules.PhoneResult.Valid)?.phone,
                consentVersion = legalInfo.version,
                healthDataConsent = s.healthDataConsent,
            )
            when (val result = inviteApi.activate(request)) {
                is ApiResult.Success -> {
                    sessions.signIn(result.value)
                    _state.update { it.copy(submitting = false, activated = true, firstName = result.value.user.firstName) }
                }
                is ApiResult.Failure -> handleFailure(result)
                ApiResult.NetworkError -> _state.update { it.copy(submitting = false, networkError = true) }
            }
        }
    }

    /** Asks the coach for a new invite from an expired link (UC01 3a.2, FR-018). */
    fun requestNewInvite() {
        if (_state.value.requestingNew) return
        _state.update { it.copy(requestingNew = true, networkError = false) }
        viewModelScope.launch {
            when (inviteApi.requestNew(token)) {
                is ApiResult.Success -> _state.update { it.copy(requestingNew = false, newInviteRequested = true) }
                is ApiResult.Failure -> _state.update { it.copy(requestingNew = false, generalError = AuthMessages.SOMETHING_WENT_WRONG) }
                ApiResult.NetworkError -> _state.update { it.copy(requestingNew = false, networkError = true) }
            }
        }
    }

    private fun handleFailure(failure: ApiResult.Failure) {
        if (failure.status == 410) {
            // The link stopped working meanwhile (used, replaced or expired); show its current state.
            _state.update { it.copy(submitting = false) }
            verify()
            return
        }
        if (failure.fieldErrors.any { it.code == "CONSENT_VERSION_OUTDATED" }) {
            legal = null
            viewModelScope.launch { (authApi.legal() as? ApiResult.Success)?.let { legal = it.value } }
        }
        _state.update { s ->
            var next = s.copy(submitting = false)
            failure.fieldErrors.forEach { e ->
                next = when (e.field) {
                    "password" -> next.copy(passwordError = AuthMessages.passwordError(e.code), returnToPassword = true)
                    "firstName" -> next.copy(firstNameError = nameMessage(e.code))
                    "lastName" -> next.copy(lastNameError = nameMessage(e.code))
                    "dateOfBirth" -> next.copy(
                        dateOfBirthError = if (e.code == "TOO_YOUNG") InviteMessages.TOO_YOUNG else InviteMessages.DATE_OF_BIRTH_INVALID,
                    )
                    "heightCm" -> next.copy(heightError = InviteMessages.HEIGHT_INVALID)
                    "weightKg" -> next.copy(weightError = InviteMessages.WEIGHT_INVALID)
                    "phone" -> next.copy(phoneError = InviteMessages.PHONE_INVALID)
                    "consentVersion" -> next.copy(generalError = AuthMessages.CONSENT_OUTDATED)
                    "healthDataConsent" -> next.copy(healthDataConsent = false, healthDataConsentError = AuthMessages.HEALTH_DATA_CONSENT_REQUIRED)
                    else -> next
                }
            }
            if (failure.fieldErrors.isEmpty()) next = next.copy(generalError = AuthMessages.SOMETHING_WENT_WRONG)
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
