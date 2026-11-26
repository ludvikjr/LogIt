package com.logit.app.feedback

import com.logit.app.core.network.ApiResult
import com.logit.app.core.storage.InMemoryTextStore
import com.logit.app.testing.FakeFeedbackApi
import com.logit.app.testing.MainDispatcherTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** The workout review (007 US1, US2; FR-011 – FR-021, research R3 – R5). */
class WorkoutReviewViewModelTest : MainDispatcherTest() {
    private val api = FakeFeedbackApi().apply { reviewResult = ApiResult.Success(review()) }
    private val text = InMemoryTextStore()
    private val drafts = FeedbackDraftStore(text)

    private fun vm() = WorkoutReviewViewModel("l1", api, drafts, "coach", { savedAt }).also { it.refresh() }

    @Test
    fun aSentCommentReplacesTheReply() {
        val vm = vm()
        vm.openReply("x2")
        vm.setReply("  Push the knees out ")
        // The backend returns the review with the stored comment afterwards.
        api.reviewResult = ApiResult.Success(review(comment = CoachComment("c", "x2", "Push the knees out", savedAt)))
        vm.sendReply()
        val s = vm.state.value
        assertEquals("Push the knees out", s.review!!.exercises.first { it.logExerciseId == "x2" }.coachComment?.text)
        assertNull(s.replyTo)
        assertTrue(s.unsent.isEmpty())
        assertNull(text.text) // the draft is gone once the backend has the comment
    }

    @Test
    fun aFailedCommentStaysAsUnsentAndIsRetriedWithTheSameId() {
        val vm = vm()
        api.commentResult = ApiResult.NetworkError
        vm.openReply("x2"); vm.setReply("Push the knees out"); vm.sendReply()
        assertNotNull(vm.state.value.unsent["x2"])
        assertFalse(vm.state.value.canSendFeedback.also { vm.setFeedback("Great") })
        vm.setFeedback("Great session")
        assertFalse(vm.state.value.canSendFeedback) // FR-017: the unsent comment comes first

        // Closing the app keeps the draft (FR-014).
        val reopened = WorkoutReviewViewModel("l1", api, drafts, "coach", { savedAt }).also { it.refresh() }
        assertEquals("Push the knees out", reopened.state.value.unsent["x2"]?.text)
        api.commentResult = null
        reopened.retry("x2")
        assertEquals(1, api.sentIds.toSet().size) // the retry reuses the id of the first send (FR-015)
        assertTrue(reopened.state.value.unsent.isEmpty())
    }

    @Test
    fun anUnsentCommentCanBeDeleted() {
        val vm = vm()
        api.commentResult = ApiResult.NetworkError
        vm.openReply("x2"); vm.setReply("Text"); vm.sendReply()
        vm.delete("x2")
        assertTrue(vm.state.value.unsent.isEmpty())
        assertNull(text.text)
    }

    @Test
    fun overallFeedbackWithAQuickReplyIsSentAndAFailureKeepsTheDraft() {
        val vm = vm()
        assertFalse(vm.state.value.canSendFeedback)
        vm.quickReply("Great work")
        assertEquals("Great work.", vm.state.value.feedbackText)
        api.feedbackResult = ApiResult.NetworkError
        vm.sendFeedback()
        assertTrue(vm.state.value.feedbackFailed)
        assertEquals("Great work.", WorkoutReviewViewModel("l1", api, drafts, "coach", { savedAt }).state.value.feedbackText)

        api.feedbackResult = null
        api.reviewResult = ApiResult.Success(review(state = "REVIEWED", feedback = OverallFeedback("f", "Great work.", savedAt, "David")))
        vm.sendFeedback()
        assertEquals(1, api.sentIds.toSet().size) // FR-020: the retry reuses the id
        assertTrue(vm.state.value.reviewed)
        assertNull(text.text)
    }

    @Test
    fun feedbackFromAnotherDeviceShowsTheReviewAsReviewed() {
        val vm = vm()
        vm.setFeedback("Late")
        api.feedbackResult = ApiResult.Failure(409, "WORKOUT_ALREADY_REVIEWED")
        api.reviewResult = ApiResult.Success(review(state = "REVIEWED", feedback = OverallFeedback("f", "First", savedAt, "David")))
        vm.sendFeedback()
        assertTrue(vm.state.value.alreadyReviewed)
        assertTrue(vm.state.value.reviewed)
        assertEquals("First", vm.state.value.review?.feedback?.text)
    }

    @Test
    fun aFailedLoadOffersARetry() {
        api.reviewResult = ApiResult.NetworkError
        val vm = vm()
        assertTrue(vm.state.value.loadFailed)
        api.reviewResult = ApiResult.Success(review())
        vm.refresh()
        assertFalse(vm.state.value.loadFailed)
        assertEquals(Instant.parse("2026-11-16T10:16:00Z"), vm.time())
    }
}
