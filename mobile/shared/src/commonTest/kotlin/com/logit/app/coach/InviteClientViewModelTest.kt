package com.logit.app.coach

import com.logit.app.auth.AuthMessages
import com.logit.app.core.network.ApiResult
import com.logit.app.core.network.FieldError
import com.logit.app.testing.FakeCoachApi
import com.logit.app.testing.MainDispatcherTest
import com.logit.app.testing.pendingInvite
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** US1 (UC01 1–2, FR-001 – FR-003) – invite form state. */
class InviteClientViewModelTest : MainDispatcherTest() {
    private val api = FakeCoachApi()
    private val vm by lazy { InviteClientViewModel(api) }

    private fun fill() {
        vm.onFirstNameChange(" Jana ")
        vm.onLastNameChange("Nova")
        vm.onEmailChange("  Jana@Example.com ")
    }

    @Test
    fun invalidValuesAreAllShownAndNothingIsSent() {
        vm.onEmailChange("nope")
        vm.submit()
        val s = vm.state.value
        assertEquals(AuthMessages.NAME_REQUIRED, s.firstNameError)
        assertEquals(AuthMessages.NAME_REQUIRED, s.lastNameError)
        assertEquals(AuthMessages.EMAIL_INVALID, s.emailError)
        assertTrue(api.calls.isEmpty())
    }

    @Test
    fun validInviteSendsNormalizedValues() {
        fill()
        vm.submit()
        assertEquals(InviteRequest("Jana", "Nova", "jana@example.com"), api.lastRequest)
        assertEquals(pendingInvite, vm.state.value.sent)
    }

    @Test
    fun takenEmailIsShownAtTheEmailFieldAndValuesAreKept() {
        api.inviteResult = ApiResult.Failure(409, "EMAIL_TAKEN", listOf(FieldError("email", "EMAIL_TAKEN")))
        fill()
        vm.submit()
        val s = vm.state.value
        assertEquals(CoachMessages.EMAIL_TAKEN, s.emailError)
        assertNull(s.generalError)
        assertEquals(" Jana ", s.firstName)
        assertNull(s.sent)
        vm.onEmailChange("other@example.com")
        assertNull(vm.state.value.emailError)
    }

    @Test
    fun networkErrorKeepsValues() {
        api.inviteResult = ApiResult.NetworkError
        fill()
        vm.submit()
        val s = vm.state.value
        assertTrue(s.networkError)
        assertFalse(s.submitting)
        assertEquals("Nova", s.lastName)
        assertEquals("  Jana@Example.com ", s.email)
    }

    @Test
    fun serverValidationErrorsMapToFields() {
        api.inviteResult = ApiResult.Failure(422, "VALIDATION_FAILED", listOf(FieldError("lastName", "NAME_TOO_LONG")))
        fill()
        vm.submit()
        assertEquals(AuthMessages.NAME_TOO_LONG, vm.state.value.lastNameError)
        assertNotNull(vm.state.value.lastNameError)
    }

    @Test
    fun resendIsPrefilledAndSentForTheClient() {
        val resend = InviteClientViewModel(api, "i1", InviteRequest("Karel", "Svoboda", "karel@example.com"))
        assertTrue(resend.isResend)
        assertEquals("Karel", resend.state.value.firstName)
        resend.onEmailChange("karel.svoboda@example.com")
        resend.submit()
        assertEquals(listOf("resend:i1"), api.calls)
        assertEquals("karel.svoboda@example.com", api.lastRequest?.email)
        assertEquals(pendingInvite, resend.state.value.sent)
    }

    @Test
    fun resendConflictsAreShown() {
        val resend = InviteClientViewModel(api, "i1", InviteRequest("Karel", "Svoboda", "karel@example.com"))
        api.resendResult = ApiResult.Failure(409, "INVITE_STILL_PENDING")
        resend.submit()
        assertEquals(CoachMessages.INVITE_STILL_PENDING, resend.state.value.generalError)
        api.resendResult = ApiResult.Failure(404, "NOT_FOUND")
        resend.submit()
        assertEquals(CoachMessages.INVITE_GONE, resend.state.value.generalError)
    }

    @Test
    fun resendIntroDependsOnTheRequest() {
        assertTrue(CoachMessages.resendIntro("Karel", "2026-11-10T10:00:00Z", requested = true).contains("a new link was requested"))
        assertFalse(CoachMessages.resendIntro("Karel", "2026-11-10T10:00:00Z", requested = false).contains("requested"))
    }
}
