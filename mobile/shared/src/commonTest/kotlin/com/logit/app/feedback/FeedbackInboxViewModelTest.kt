package com.logit.app.feedback

import com.logit.app.core.network.ApiResult
import com.logit.app.testing.FakeFeedbackApi
import com.logit.app.testing.MainDispatcherTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** "To review" and the client's view (007 FR-002 – FR-005, FR-022). */
class FeedbackInboxViewModelTest : MainDispatcherTest() {
    private val item = ReviewListItem("l1", "c1", "Ludvik", "Novák", "Full body strength", savedAt, 1, "Grind", 8)

    @Test
    fun bothListsAreLoadedAndAFailureOffersARetry() {
        val api = FakeFeedbackApi().apply { waiting = ApiResult.NetworkError }
        val vm = FeedbackInboxViewModel(api)
        vm.refresh()
        assertTrue(vm.state.value.failed)
        api.waiting = ApiResult.Success(listOf(item))
        vm.refresh()
        assertEquals(listOf(item), vm.state.value.waiting)
        assertEquals(emptyList(), vm.state.value.reviewed)
        vm.select(1)
        assertEquals(1, vm.state.value.tab)
    }

    @Test
    fun openingTheCoachFeedbackMarksItAsSeenOnce() {
        val api = FakeFeedbackApi()
        val vm = CoachFeedbackViewModel(api, "l1")
        vm.markSeen(); vm.markSeen()
        assertEquals(1, api.calls.count { it == "seen:l1" })
        assertTrue("Grind" !in item.toString())
    }
}
