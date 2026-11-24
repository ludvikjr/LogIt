package com.logit.app.auth.reset

import com.logit.app.auth.AuthMessages
import com.logit.app.core.network.ApiResult
import com.logit.app.core.network.FieldError
import com.logit.app.navigation.DeepLinkParser
import com.logit.app.navigation.DeepLinks
import com.logit.app.navigation.PendingLink
import com.logit.app.testing.FakeAuthApi
import com.logit.app.testing.MainDispatcherTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** US3 (UC10 3a, 3a.4a, 3a.5a; FR-020 – FR-023). */
class PasswordResetTest : MainDispatcherTest() {
    private val api = FakeAuthApi()
    private val token = "AbCdEfGhIjKlMnOpQrStUvWxYz0123456789_-abcd"

    @Test
    fun tokenIsReadFromAppLinksAndTheCustomScheme() {
        assertEquals(token, DeepLinkParser.resetToken("https://api.logit.app/r/reset-password#token=$token"))
        assertEquals(token, DeepLinkParser.resetToken("logit://reset-password#token=$token"))
        assertNull(DeepLinkParser.resetToken("https://api.logit.app/r/reset-password?token=$token"))
        assertNull(DeepLinkParser.resetToken("https://evil.example/other#token=$token"))
        assertNull(DeepLinkParser.resetToken("logit://reset-password#token=short"))
        assertTrue(DeepLinks.handle("logit://reset-password#token=$token"))
        assertEquals(PendingLink.ResetPassword(token), DeepLinks.pending.value)
        DeepLinks.consume()
        assertNull(DeepLinks.pending.value)
    }

    @Test
    fun requestIsSentForTheNormalizedEmail() {
        val vm = ForgotPasswordViewModel(api, " David@Example.com")
        vm.submit()
        assertEquals("david@example.com", vm.state.value.sentTo)
        assertTrue("reset:david@example.com" in api.calls)
    }

    @Test
    fun invalidEmailIsNotSent() {
        val vm = ForgotPasswordViewModel(api, "nope")
        vm.submit()
        assertEquals(AuthMessages.EMAIL_INVALID, vm.state.value.emailError)
        assertFalse(api.calls.any { it.startsWith("reset") })
    }

    @Test
    fun validLinkShowsTheAccountEmail() {
        val vm = SetNewPasswordViewModel(api, token)
        assertEquals(ResetLinkStatus.Valid("david@example.com"), vm.state.value.link)
    }

    @Test
    fun invalidLinkLeadsToTheExpiredScreen() {
        api.verifyResult = ApiResult.Failure(410, "RESET_LINK_INVALID")
        assertEquals(ResetLinkStatus.Invalid, SetNewPasswordViewModel(api, token).state.value.link)
    }

    @Test
    fun weakPasswordIsRejectedLocally() {
        val vm = SetNewPasswordViewModel(api, token)
        vm.onPasswordChange("short")
        vm.submit()
        assertEquals(AuthMessages.passwordError("PASSWORD_TOO_SHORT"), vm.state.value.passwordError)
        assertFalse("complete" in api.calls)
    }

    @Test
    fun serverPolicyErrorIsShown() {
        api.completeResult = ApiResult.Failure(422, "VALIDATION_FAILED", listOf(FieldError("newPassword", "PASSWORD_TOO_COMMON")))
        val vm = SetNewPasswordViewModel(api, token)
        vm.onPasswordChange("correct horse battery")
        vm.submit()
        assertEquals(AuthMessages.passwordError("PASSWORD_TOO_COMMON"), vm.state.value.passwordError)
    }

    @Test
    fun successReturnsTheEmailForTheLoginScreen() {
        val vm = SetNewPasswordViewModel(api, token)
        vm.onPasswordChange("correct horse battery")
        vm.submit()
        assertEquals("david@example.com", vm.state.value.completedEmail)
    }

    @Test
    fun linkUsedMeanwhileLeadsToTheExpiredScreen() {
        api.completeResult = ApiResult.Failure(410, "RESET_LINK_INVALID")
        val vm = SetNewPasswordViewModel(api, token)
        vm.onPasswordChange("correct horse battery")
        vm.submit()
        assertEquals(ResetLinkStatus.Invalid, vm.state.value.link)
    }

    @Test
    fun resendShowsTheConfirmationEvenForAnUnknownToken() {
        api.resendResult = ApiResult.Failure(400, "MALFORMED_REQUEST")
        val vm = ResendLinkViewModel(api, token)
        vm.resend()
        assertTrue(vm.state.value.sent)
    }
}
