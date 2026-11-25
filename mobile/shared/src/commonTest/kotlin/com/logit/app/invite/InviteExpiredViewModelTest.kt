package com.logit.app.invite

import com.logit.app.core.network.ApiResult
import com.logit.app.core.session.SessionManager
import com.logit.app.testing.FakeAuthApi
import com.logit.app.testing.FakeInviteApi
import com.logit.app.testing.InMemorySessionStore
import com.logit.app.testing.MainDispatcherTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** US3 (UC01 3a.1 – 3a.2, FR-018, FR-019) – expired invite and the request for a new one. */
class InviteExpiredViewModelTest : MainDispatcherTest() {
    private val inviteApi = FakeInviteApi().apply {
        verifyResult = ApiResult.Success(VerifyResponse(LinkState.EXPIRED, coachFirstName = "David"))
    }
    private val authApi = FakeAuthApi()
    private val vm by lazy {
        ActivationViewModel("t".repeat(43), inviteApi, authApi, SessionManager(InMemorySessionStore(), authApi), today = { LocalDate(2026, 11, 24) })
    }

    @Test
    fun expiredLinkShowsOnlyTheCoachName() {
        assertEquals(LinkState.EXPIRED, vm.state.value.link)
        assertEquals("David", vm.state.value.coachFirstName)
        assertEquals("", vm.state.value.email)
        assertTrue(InviteMessages.expired("David").contains("Ask David"))
    }

    @Test
    fun requestingANewInviteShowsTheConfirmation() {
        vm.requestNewInvite()
        assertTrue("requestNew" in inviteApi.calls)
        assertTrue(vm.state.value.newInviteRequested)
        assertFalse(vm.state.value.requestingNew)
    }

    @Test
    fun noConnectionKeepsTheExpiredScreenWithAnError() {
        inviteApi.requestNewResult = ApiResult.NetworkError
        vm.requestNewInvite()
        assertTrue(vm.state.value.networkError)
        assertFalse(vm.state.value.newInviteRequested)
        inviteApi.requestNewResult = ApiResult.Success(Unit)
        vm.requestNewInvite()
        assertTrue(vm.state.value.newInviteRequested)
    }
}
