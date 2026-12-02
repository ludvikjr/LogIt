package com.logit.app.video

import com.logit.app.core.network.ApiResult
import com.logit.app.core.session.AppMode
import com.logit.app.navigation.Route
import kotlin.test.Test
import kotlin.test.assertEquals

/** Video links from exported files (011 FR-015, contracts/deep-links.md). */
class VideoLinksTest {
    @Test
    fun theCoachOpensTheVideoReviewAndTheClientTheFeedbackOrSummary() {
        assertEquals(
            VideoLinks.Outcome.Open(AppMode.COACH, Route.VideoReview("l1", "v1")),
            VideoLinks.outcome("v1", ApiResult.Success(VideoLinkTarget("COACH", "l1", false))),
        )
        assertEquals(
            VideoLinks.Outcome.Open(AppMode.CLIENT, Route.CoachFeedback("l1")),
            VideoLinks.outcome("v1", ApiResult.Success(VideoLinkTarget("CLIENT", "l1", true))),
        )
        assertEquals(
            VideoLinks.Outcome.Open(AppMode.CLIENT, Route.LogSummary("l1")),
            VideoLinks.outcome("v1", ApiResult.Success(VideoLinkTarget("CLIENT", "l1", false))),
        )
    }

    @Test
    fun anUnavailableVideoAndAFailureSayWhy() {
        assertEquals(VideoLinks.Outcome.Message(VideoLinks.UNAVAILABLE), VideoLinks.outcome("v1", ApiResult.Failure(404, "NOT_FOUND")))
        assertEquals(VideoLinks.Outcome.Message(VideoLinks.FAILED), VideoLinks.outcome("v1", ApiResult.NetworkError))
    }
}
