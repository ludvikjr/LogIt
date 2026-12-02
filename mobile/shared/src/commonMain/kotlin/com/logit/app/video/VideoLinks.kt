package com.logit.app.video

import com.logit.app.core.network.ApiResult
import com.logit.app.core.session.AppMode
import com.logit.app.navigation.Route
import kotlinx.serialization.Serializable

/** `GET /videos/{videoId}/link` (011 data-model.md `VideoLinkTarget`). */
@Serializable
data class VideoLinkTarget(val viewer: String, val logId: String, val reviewed: Boolean)

/** Where a video link from an exported file leads (011 contracts/deep-links.md). */
object VideoLinks {
    const val UNAVAILABLE = "This video isn't available."
    const val FAILED = "Can't open the video. Check your connection and try again."

    sealed interface Outcome {
        data class Open(val mode: AppMode, val route: Route) : Outcome
        data class Message(val text: String) : Outcome
    }

    fun outcome(videoId: String, result: ApiResult<VideoLinkTarget>): Outcome = when (result) {
        is ApiResult.Success -> {
            val t = result.value
            when {
                t.viewer == "COACH" -> Outcome.Open(AppMode.COACH, Route.VideoReview(t.logId, videoId))
                t.reviewed -> Outcome.Open(AppMode.CLIENT, Route.CoachFeedback(t.logId))
                else -> Outcome.Open(AppMode.CLIENT, Route.LogSummary(t.logId))
            }
        }
        is ApiResult.Failure -> Outcome.Message(if (result.status in setOf(403, 404)) UNAVAILABLE else FAILED)
        ApiResult.NetworkError -> Outcome.Message(FAILED)
    }
}
