package com.logit.app.coach

import com.logit.app.core.network.ApiResult
import com.logit.app.testing.FakeCoachApi
import com.logit.app.testing.MainDispatcherTest
import com.logit.app.testing.pendingInvite
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** US1 (FR-006, FR-024) – client list sections. */
class ClientsViewModelTest : MainDispatcherTest() {
    private val api = FakeCoachApi()
    private val vm by lazy { ClientsViewModel(api) }

    private val requested = pendingInvite.copy(clientId = "i2", status = InviteStatus.NEW_INVITE_REQUESTED, newInviteRequestedAt = "2026-12-02T10:00:00Z")

    @Test
    fun listShowsInvitesAndActiveClients() {
        api.clientsResult = ApiResult.Success(CoachClients(listOf(requested, pendingInvite), listOf(ActiveClient("a1", "Petr", "Marek"))))
        vm.refresh()
        val s = vm.state.value
        assertFalse(s.loading)
        assertEquals(listOf("i2", "i1"), s.invites.map { it.clientId })
        assertEquals(listOf("a1"), s.active.map { it.clientId })
        assertEquals(listOf(requested), s.requests)
        assertTrue(requested.canResend)
        assertFalse(pendingInvite.canResend)
    }

    @Test
    fun emptyListIsReported() {
        vm.refresh()
        assertTrue(vm.state.value.isEmpty)
    }

    @Test
    fun failedReloadKeepsTheLoadedList() {
        api.clientsResult = ApiResult.Success(CoachClients(listOf(pendingInvite)))
        vm.refresh()
        api.clientsResult = ApiResult.NetworkError
        vm.refresh()
        val s = vm.state.value
        assertTrue(s.loadFailed)
        assertEquals(listOf(pendingInvite), s.invites)
        assertFalse(s.isEmpty)
    }

    @Test
    fun captionsFollowTheInviteState() {
        assertTrue(CoachMessages.inviteCaption(pendingInvite).startsWith("Invite sent "))
        assertTrue(CoachMessages.inviteCaption(requested).endsWith("asked for a new link"))
    }
}
