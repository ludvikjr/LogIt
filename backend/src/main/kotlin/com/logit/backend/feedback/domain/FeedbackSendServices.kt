package com.logit.backend.feedback.domain

import com.logit.backend.auth.persistence.UserAccount
import com.logit.backend.common.api.ApiException
import com.logit.backend.common.api.FieldError
import com.logit.backend.common.api.ProblemCode
import com.logit.backend.common.api.ValidationException
import com.logit.backend.feedback.api.CoachCommentDto
import com.logit.backend.feedback.api.OverallFeedbackDto
import com.logit.backend.feedback.api.TextInput
import com.logit.backend.feedback.persistence.ExerciseComment
import com.logit.backend.feedback.persistence.ExerciseCommentRepository
import com.logit.backend.feedback.persistence.WorkoutFeedback
import com.logit.backend.feedback.persistence.WorkoutFeedbackRepository
import com.logit.backend.log.domain.WorkoutLogService
import com.logit.backend.log.persistence.ChangeRequestRepository
import com.logit.backend.log.persistence.WorkoutLogExerciseRepository
import com.logit.backend.video.persistence.ExerciseVideoRepository
import java.time.Clock
import java.util.UUID
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** A sent item and whether this request created it (`201`) or found it from an earlier attempt (`200`). */
data class Sent<T : Any>(val body: T, val created: Boolean)

/** Validated text of a comment or feedback (007 data-model.md `exercise_comment.text`, `workout_feedback.text`). */
internal fun validText(input: TextInput): Pair<UUID, String> {
    val text = input.text?.trim().orEmpty()
    val errors = buildList {
        if (input.id == null) add(FieldError("id", ProblemCode.VALUE_OUT_OF_RANGE))
        if (text.isEmpty() || text.length > TEXT_MAX) add(FieldError("text", ProblemCode.VALUE_OUT_OF_RANGE))
    }
    if (errors.isNotEmpty()) throw ValidationException(errors)
    return input.id!! to text
}

internal const val TEXT_MAX = 1000

private fun conflict(code: String) = ApiException(HttpStatus.CONFLICT, code)

/**
 * The coach's comment on a logged exercise (007 FR-011 – FR-015, FR-021, FR-031; research R3):
 * idempotent by the app's id, one per exercise, only for an exercise awaiting feedback and only
 * before the overall feedback, unless it answers a change request that is still pending.
 */
@Service
class ExerciseCommentService(
    private val access: ReviewAccess,
    private val logExercises: WorkoutLogExerciseRepository,
    private val comments: ExerciseCommentRepository,
    private val feedbacks: WorkoutFeedbackRepository,
    private val requests: ChangeRequestRepository,
    private val clock: Clock,
) {
    @Transactional
    fun send(coach: UserAccount, logId: UUID, logExerciseId: UUID, input: TextInput): Sent<CoachCommentDto> {
        val log = access.coachLog(coach, logId)
        val exercise = logExercises.findByIdOrNull(logExerciseId)?.takeIf { it.logId == log.id }
            ?: throw ApiException(HttpStatus.NOT_FOUND, ProblemCode.NOT_FOUND)
        val (id, text) = validText(input)
        comments.findByLogExerciseId(exercise.id)?.let {
            if (it.id == id) return Sent(ReviewService.comment(it), created = false)
            throw conflict(ProblemCode.COMMENT_EXISTS)
        }
        val request = requests.findByLogExerciseId(exercise.id)
        val answersPendingRequest = request != null && request.status == WorkoutLogService.PENDING
        if (feedbacks.findByLogId(log.id) != null && !answersPendingRequest) throw conflict(ProblemCode.WORKOUT_ALREADY_REVIEWED)
        if (!ReviewService.awaitsFeedback(exercise, request)) throw conflict(ProblemCode.EXERCISE_NOT_AWAITING_FEEDBACK)
        if (comments.existsById(id)) throw conflict(ProblemCode.COMMENT_EXISTS)

        val comment = ExerciseComment(id, log.id, exercise.id, coach.id, text, clock.instant())
        try {
            comments.insert(comment)
            if (request != null && request.status == WorkoutLogService.PENDING) {
                request.status = WorkoutLogService.ANSWERED
                request.answeredAt = comment.sentAt
            }
            comments.flush()
        } catch (ex: DataIntegrityViolationException) {
            throw conflict(ProblemCode.COMMENT_EXISTS)
        }
        return Sent(ReviewService.comment(comment), created = true)
    }
}

/**
 * The coach's overall feedback (007 FR-016 – FR-020; research R4): idempotent by the app's id;
 * a second feedback for a reviewed log is refused, and so is feedback while a change request of
 * the log is pending (FR-017). The client sees it as new until opened (FR-022).
 */
@Service
class WorkoutFeedbackService(
    private val access: ReviewAccess,
    private val feedbacks: WorkoutFeedbackRepository,
    private val logExercises: WorkoutLogExerciseRepository,
    private val videos: ExerciseVideoRepository,
    private val requests: ChangeRequestRepository,
    private val clock: Clock,
) {
    @Transactional
    fun send(coach: UserAccount, logId: UUID, input: TextInput): Sent<OverallFeedbackDto> {
        val log = access.coachLog(coach, logId)
        val (id, text) = validText(input)
        feedbacks.findByLogId(log.id)?.let {
            if (it.id == id) return Sent(dto(it, coach), created = false)
            throw conflict(ProblemCode.WORKOUT_ALREADY_REVIEWED)
        }
        if (feedbacks.existsById(id)) throw conflict(ProblemCode.WORKOUT_ALREADY_REVIEWED)
        val exerciseIds = logExercises.findByLogIdOrderByPosition(log.id).map { it.id }
        if (exerciseIds.isNotEmpty() && requests.findByLogExerciseIdIn(exerciseIds).any { it.status == WorkoutLogService.PENDING }) {
            throw conflict(ProblemCode.CHANGE_REQUEST_PENDING)
        }
        val feedback = WorkoutFeedback(id, log.id, coach.id, text, clock.instant())
        try {
            feedbacks.insert(feedback)
            feedbacks.flush()
        } catch (ex: DataIntegrityViolationException) {
            throw conflict(ProblemCode.WORKOUT_ALREADY_REVIEWED)
        }
        return Sent(dto(feedback, coach), created = true)
    }

    /** The client opened the feedback: the recent activity item is no longer new (FR-022). */
    @Transactional
    fun markSeen(user: UserAccount, logId: UUID) {
        val log = access.clientLog(user, logId)
        val now = clock.instant()
        // 010 FR-016: opening the feedback also marks the reviews of its videos as seen.
        val ids = logExercises.findByLogIdOrderByPosition(log.id).map { it.id }
        if (ids.isNotEmpty()) videos.findByLogExerciseIdIn(ids).filter { it.reviewedAt != null && it.reviewSeenAt == null }.forEach { it.reviewSeenAt = now }
        val feedback = feedbacks.findByLogId(log.id) ?: return
        if (feedback.seenAt == null) feedback.seenAt = now
    }

    private fun dto(f: WorkoutFeedback, coach: UserAccount) = OverallFeedbackDto(f.id, f.text, f.sentAt, coach.firstName)
}
