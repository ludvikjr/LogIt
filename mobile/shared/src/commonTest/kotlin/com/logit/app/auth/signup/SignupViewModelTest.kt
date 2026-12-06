package com.logit.app.auth.signup

import com.logit.app.auth.AuthMessages
import com.logit.app.core.network.ApiResult
import com.logit.app.core.network.FieldError
import com.logit.app.core.session.SessionManager
import com.logit.app.domain.PasswordStrength
import com.logit.app.testing.FakeAuthApi
import com.logit.app.testing.InMemorySessionStore
import com.logit.app.testing.MainDispatcherTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** US1 (UC11, FR-010 – FR-018) – signup screen state. */
class SignupViewModelTest : MainDispatcherTest() {
    private val api = FakeAuthApi()
    private val store = InMemorySessionStore()
    private val vm by lazy { SignupViewModel(api, SessionManager(store, api)) }

    private fun fillValidForm() {
        vm.onFirstNameChange("David")
        vm.onLastNameChange("Cerny")
        vm.onEmailChange("  David@Example.com ")
        vm.onPasswordChange("correct horse battery")
        vm.onConsentChange(true)
        vm.onHealthDataConsentChange(true)
    }

    @Test
    fun strengthIsShownLiveWhileTyping() {
        vm.onPasswordChange("abc")
        assertEquals(PasswordStrength.WEAK, vm.state.value.passwordAssessment.strength)
        vm.onPasswordChange("a 12 char pwd")
        assertEquals(PasswordStrength.GOOD, vm.state.value.passwordAssessment.strength)
    }

    @Test
    fun createAccountIsEnabledOnlyForAValidForm() {
        assertFalse(vm.state.value.canSubmit)
        fillValidForm()
        assertTrue(vm.state.value.canSubmit)

        vm.onConsentChange(false)
        assertFalse(vm.state.value.canSubmit, "consent missing")
        vm.onConsentChange(true)
        vm.onHealthDataConsentChange(false)
        assertFalse(vm.state.value.canSubmit, "health data consent missing")
        vm.onHealthDataConsentChange(true)
        vm.onPasswordChange("password1")
        assertFalse(vm.state.value.canSubmit, "common password")
        vm.onPasswordChange("correct horse battery")
        vm.onEmailChange("david@")
        assertFalse(vm.state.value.canSubmit, "invalid email")
        vm.onEmailChange("david@example.com")
        vm.onFirstNameChange("   ")
        assertFalse(vm.state.value.canSubmit, "blank first name")
        vm.onFirstNameChange("David")
        vm.onLastNameChange("x".repeat(101))
        assertFalse(vm.state.value.canSubmit, "last name too long")
    }

    @Test
    fun invalidEmailIsShownWhenTheFieldIsLeft() {
        vm.onEmailFocusLost()
        assertNull(vm.state.value.emailError, "an empty field is not an error yet")
        vm.onEmailChange("david@")
        vm.onEmailFocusLost()
        assertEquals(AuthMessages.EMAIL_INVALID, vm.state.value.emailError)
        vm.onEmailChange("david@example.com")
        assertNull(vm.state.value.emailError, "editing clears the error")
        vm.onEmailFocusLost()
        assertNull(vm.state.value.emailError)
    }

    @Test
    fun missingConditionsAreAllShownAndNothingIsSent() {
        vm.onPasswordChange("password1")
        vm.submit()
        val s = vm.state.value
        assertNotNull(s.firstNameError)
        assertNotNull(s.lastNameError)
        assertEquals(AuthMessages.EMAIL_INVALID, s.emailError)
        assertEquals(AuthMessages.passwordError("PASSWORD_TOO_COMMON"), s.passwordError)
        assertEquals(AuthMessages.CONSENT_REQUIRED, s.consentError)
        assertEquals(AuthMessages.HEALTH_DATA_CONSENT_REQUIRED, s.healthDataConsentError)
        assertFalse("signup" in api.calls)
    }

    @Test
    fun successfulSignupStoresTheSessionAndSendsNormalizedData() {
        fillValidForm()
        vm.onOwnTrainingChange(true)
        vm.submit()
        assertEquals("David", vm.state.value.createdFirstName)
        assertEquals("token-1", store.stored?.token)
        val request = api.lastSignup!!
        assertEquals("david@example.com", request.email)
        assertEquals("2026-11-v1", request.consentVersion)
        assertTrue(request.healthDataConsent)
        assertTrue(request.ownTrainingEnabled)
    }

    @Test
    fun emailTakenKeepsEverythingButThePassword() {
        api.signupResult = ApiResult.Failure(409, "EMAIL_TAKEN", listOf(FieldError("email", "EMAIL_TAKEN")))
        fillValidForm()
        vm.submit()
        val s = vm.state.value
        assertEquals(AuthMessages.EMAIL_TAKEN, s.emailError)
        assertTrue(s.emailTaken)
        assertEquals("", s.password)
        assertEquals("David", s.firstName)
        assertEquals("  David@Example.com ", s.email)
        assertTrue(s.consent)
        assertNull(store.stored)
    }

    @Test
    fun networkErrorKeepsAllValuesIncludingThePassword() {
        api.signupResult = ApiResult.NetworkError
        fillValidForm()
        vm.submit()
        val s = vm.state.value
        assertTrue(s.networkError)
        assertFalse(s.submitting)
        assertEquals("correct horse battery", s.password)
        assertEquals("Cerny", s.lastName)
    }

    @Test
    fun outdatedConsentAsksToAgreeAgain() {
        api.signupResult = ApiResult.Failure(422, "VALIDATION_FAILED", listOf(FieldError("consentVersion", "CONSENT_VERSION_OUTDATED")))
        fillValidForm()
        vm.submit()
        assertFalse(vm.state.value.consent)
        assertEquals(AuthMessages.CONSENT_OUTDATED, vm.state.value.consentError)
    }
}
