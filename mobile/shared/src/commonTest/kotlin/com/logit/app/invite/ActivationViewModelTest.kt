package com.logit.app.invite

import com.logit.app.auth.AuthMessages
import com.logit.app.core.network.ApiResult
import com.logit.app.core.network.FieldError
import com.logit.app.core.session.SessionManager
import com.logit.app.testing.FakeAuthApi
import com.logit.app.testing.FakeInviteApi
import com.logit.app.testing.InMemorySessionStore
import com.logit.app.testing.MainDispatcherTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** US2 (UC01 3–6, FR-008 – FR-017) – activation steps. */
class ActivationViewModelTest : MainDispatcherTest() {
    private val inviteApi = FakeInviteApi()
    private val authApi = FakeAuthApi()
    private val store = InMemorySessionStore()
    private val today = LocalDate(2026, 11, 24)
    private val vm by lazy { ActivationViewModel("t".repeat(43), inviteApi, authApi, SessionManager(store, authApi), today = { today }) }

    private fun fillDetails() {
        vm.onPasswordChange("a brand new passphrase")
        vm.onDateOfBirthChange(LocalDate(1996, 3, 4))
        vm.onHeightChange("170")
        vm.onWeightChange("64,5")
        vm.onPhoneChange("+420 601 234 567")
        vm.onHealthDataConsentChange(true)
    }

    @Test
    fun linkStatesSelectTheScreen() {
        assertEquals(LinkState.VALID, vm.state.value.link)
        assertEquals("David", vm.state.value.coachFirstName)
        assertEquals("Jana", vm.state.value.firstName)
        assertEquals("jana@example.com", vm.state.value.email)

        inviteApi.verifyResult = ApiResult.Success(VerifyResponse(LinkState.EXPIRED, coachFirstName = "David"))
        val expired = ActivationViewModel("x".repeat(43), inviteApi, authApi, SessionManager(store, authApi), today = { today })
        assertEquals(LinkState.EXPIRED, expired.state.value.link)
        assertEquals("David", expired.state.value.coachFirstName)
        assertEquals("", expired.state.value.email)
    }

    @Test
    fun noConnectionWhileVerifyingCanBeRetried() {
        inviteApi.verifyResult = ApiResult.NetworkError
        assertTrue(vm.state.value.verifyFailed)
        inviteApi.verifyResult = ApiResult.Success(validInviteResponse())
        vm.verify()
        assertFalse(vm.state.value.verifyFailed)
        assertEquals(LinkState.VALID, vm.state.value.link)
    }

    @Test
    fun weakPasswordBlocksTheDetailsStep() {
        vm.onPasswordChange("password1")
        assertFalse(vm.continueFromPassword())
        assertEquals(AuthMessages.passwordError("PASSWORD_TOO_COMMON"), vm.state.value.passwordError)
        vm.onPasswordChange("a brand new passphrase")
        assertTrue(vm.continueFromPassword())
        assertNull(vm.state.value.passwordError)
    }

    @Test
    fun detailsAreValidatedLocallyAndNothingIsSent() {
        vm.onPasswordChange("a brand new passphrase")
        vm.onDateOfBirthChange(LocalDate(2012, 1, 1))
        vm.onHeightChange("99")
        vm.onWeightChange("301")
        vm.onPhoneChange("601234567")
        vm.activate()
        val s = vm.state.value
        assertEquals(InviteMessages.TOO_YOUNG, s.dateOfBirthError)
        assertEquals(InviteMessages.HEIGHT_INVALID, s.heightError)
        assertEquals(InviteMessages.WEIGHT_INVALID, s.weightError)
        assertEquals(InviteMessages.PHONE_INVALID, s.phoneError)
        assertEquals(AuthMessages.HEALTH_DATA_CONSENT_REQUIRED, s.healthDataConsentError)
        assertFalse("activate" in inviteApi.calls)
        assertEquals("601234567", s.phone)
    }

    @Test
    fun activationSendsAllStepsOnceAndLogsIn() {
        fillDetails()
        vm.activate()
        val request = assertNotNull(inviteApi.lastActivation)
        assertEquals("a brand new passphrase", request.password)
        assertEquals("1996-03-04", request.dateOfBirth)
        assertEquals(170, request.heightCm)
        assertEquals(64.5, request.weightKg)
        assertEquals("+420601234567", request.phone)
        assertEquals("2026-11-v1", request.consentVersion)
        assertTrue(request.healthDataConsent)
        assertTrue(vm.state.value.activated)
        assertEquals("token-2", store.stored?.token)
    }

    @Test
    fun networkErrorKeepsEveryValue() {
        inviteApi.activateResult = ApiResult.NetworkError
        fillDetails()
        vm.activate()
        val s = vm.state.value
        assertTrue(s.networkError)
        assertFalse(s.activated)
        assertEquals("a brand new passphrase", s.password)
        assertEquals("64,5", s.weightKg)
        assertNull(store.stored)
    }

    @Test
    fun serverPasswordErrorReturnsToThePasswordStep() {
        inviteApi.activateResult = ApiResult.Failure(422, "VALIDATION_FAILED", listOf(FieldError("password", "PASSWORD_TOO_COMMON")))
        fillDetails()
        vm.activate()
        assertTrue(vm.state.value.returnToPassword)
        assertNotNull(vm.state.value.passwordError)
        assertEquals("170", vm.state.value.heightCm)
    }

    @Test
    fun goneLinkIsCheckedAgain() {
        inviteApi.activateResult = ApiResult.Failure(410, "INVITE_LINK_INVALID")
        fillDetails()
        inviteApi.verifyResult = ApiResult.Success(VerifyResponse(LinkState.REPLACED))
        vm.activate()
        assertEquals(LinkState.REPLACED, vm.state.value.link)
        assertFalse(vm.state.value.submitting)
    }

    @Test
    fun logoutPromptWhenASessionExists() {
        val gate = InviteLinkGate()
        assertEquals("abc", gate.open("abc", hasSession = false))
        assertNull(gate.prompt.value)

        assertNull(gate.open("def", hasSession = true))
        assertEquals("def", gate.prompt.value)
        assertEquals("def", gate.confirm())
        assertNull(gate.prompt.value)

        gate.open("ghi", hasSession = true)
        gate.cancel()
        assertNull(gate.prompt.value)
        assertNull(gate.confirm())
    }

    private fun validInviteResponse() = com.logit.app.testing.validInvite
}
