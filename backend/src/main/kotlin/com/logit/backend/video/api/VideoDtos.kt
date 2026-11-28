package com.logit.backend.video.api

import java.time.Instant
import java.util.UUID

// Models of 010 contracts/videos-api.yaml.

data class VideoInput(
    val id: UUID,
    val setNumber: Int,
    val durationSeconds: Int,
)

/** The coach's review of a video; the text can describe the client's body, so it is never printed. */
data class ReviewInput(val id: UUID, val text: String) {
    override fun toString() = "ReviewInput(id=$id)"
}

data class VideoReviewDto(val text: String, val sentAt: Instant) {
    override fun toString() = "VideoReviewDto(sentAt=$sentAt)"
}

data class VideoDto(
    val id: UUID,
    val setNumber: Int,
    val durationSeconds: Int,
    val status: String,
    val available: Boolean,
    val uploadedAt: Instant?,
    val streamUrl: String?,
    val thumbnailUrl: String?,
    val review: VideoReviewDto?,
)

/** A video listed in a log (006 `videos` of a logged exercise). */
data class LoggedVideoInput(val id: UUID, val setNumber: Int)
