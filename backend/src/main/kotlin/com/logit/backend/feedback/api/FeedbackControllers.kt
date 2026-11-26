package com.logit.backend.feedback.api

import com.logit.backend.auth.domain.AuthenticatedSession
import com.logit.backend.feedback.domain.ExerciseCommentService
import com.logit.backend.feedback.domain.ReviewService
import com.logit.backend.feedback.domain.ReviewState
import com.logit.backend.feedback.domain.Sent
import com.logit.backend.feedback.domain.WorkoutFeedbackService
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

private fun <T : Any> Sent<T>.response(): ResponseEntity<T> = ResponseEntity.status(if (created) HttpStatus.CREATED else HttpStatus.OK).body(body)

/** The coach's review of logged workouts (007 contracts/feedback-api.yaml); role `COACH`. */
@RestController
class CoachReviewController(
    private val reviews: ReviewService,
    private val comments: ExerciseCommentService,
    private val feedbacks: WorkoutFeedbackService,
) {
    @GetMapping("/api/v1/coach/reviews")
    fun list(@AuthenticationPrincipal session: AuthenticatedSession, @RequestParam state: ReviewState): List<ReviewListItemDto> =
        when (state) {
            ReviewState.WAITING -> reviews.waiting(session.user)
            ReviewState.REVIEWED -> reviews.reviewed(session.user)
        }

    @GetMapping("/api/v1/coach/logs/{logId}/review")
    fun review(@AuthenticationPrincipal session: AuthenticatedSession, @PathVariable logId: UUID): WorkoutReviewDto =
        reviews.review(session.user, logId)

    @PostMapping("/api/v1/coach/logs/{logId}/exercises/{logExerciseId}/comment")
    fun comment(
        @AuthenticationPrincipal session: AuthenticatedSession,
        @PathVariable logId: UUID,
        @PathVariable logExerciseId: UUID,
        @RequestBody input: TextInput,
    ): ResponseEntity<CoachCommentDto> = comments.send(session.user, logId, logExerciseId, input).response()

    @PostMapping("/api/v1/coach/logs/{logId}/feedback")
    fun feedback(
        @AuthenticationPrincipal session: AuthenticatedSession,
        @PathVariable logId: UUID,
        @RequestBody input: TextInput,
    ): ResponseEntity<OverallFeedbackDto> = feedbacks.send(session.user, logId, input).response()
}

/** The client's view of the coach feedback on their logs (007 FR-022 – FR-025). */
@RestController
class MyFeedbackController(private val reviews: ReviewService, private val feedbacks: WorkoutFeedbackService) {

    @GetMapping("/api/v1/me/logs/{logId}/feedback")
    fun get(@AuthenticationPrincipal session: AuthenticatedSession, @PathVariable logId: UUID): ClientFeedbackDto =
        reviews.forClient(session.user, logId)

    @PostMapping("/api/v1/me/logs/{logId}/feedback/seen")
    fun seen(@AuthenticationPrincipal session: AuthenticatedSession, @PathVariable logId: UUID): ResponseEntity<Void> {
        feedbacks.markSeen(session.user, logId)
        return ResponseEntity.noContent().build()
    }
}
