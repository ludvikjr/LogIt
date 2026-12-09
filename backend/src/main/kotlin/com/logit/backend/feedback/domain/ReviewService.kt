package com.logit.backend.feedback.domain

import com.logit.backend.auth.persistence.UserAccount
import com.logit.backend.auth.persistence.UserAccountRepository
import com.logit.backend.block.persistence.ExerciseRepository
import com.logit.backend.block.persistence.TrainingBlockRepository
import com.logit.backend.block.persistence.WorkoutRepository
import com.logit.backend.common.api.ApiException
import com.logit.backend.common.api.ProblemCode
import com.logit.backend.feedback.api.ChangeRequestDto
import com.logit.backend.feedback.api.ClientExerciseFeedbackDto
import com.logit.backend.feedback.api.ClientFeedbackDto
import com.logit.backend.feedback.api.CoachCommentDto
import com.logit.backend.feedback.api.ExerciseFeedbackDto
import com.logit.backend.feedback.api.OverallFeedbackDto
import com.logit.backend.feedback.api.ReviewListItemDto
import com.logit.backend.feedback.api.WorkoutReviewDto
import com.logit.backend.feedback.persistence.ExerciseComment
import com.logit.backend.feedback.persistence.ExerciseCommentRepository
import com.logit.backend.feedback.persistence.WorkoutFeedback
import com.logit.backend.feedback.persistence.WorkoutFeedbackRepository
import com.logit.backend.log.domain.WorkoutLogService
import com.logit.backend.log.persistence.ChangeRequest
import com.logit.backend.log.persistence.ChangeRequestRepository
import com.logit.backend.log.persistence.WorkoutLog
import com.logit.backend.log.persistence.WorkoutLogExercise
import com.logit.backend.log.persistence.WorkoutLogExerciseRepository
import com.logit.backend.log.persistence.WorkoutLogRepository
import com.logit.backend.video.domain.VideoService
import com.logit.backend.video.persistence.ExerciseVideoRepository
import com.logit.backend.video.persistence.VideoStatus
import java.time.Clock
import java.time.Duration
import java.util.UUID
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** The review state of a log in the coach's lists and the review (007 data-model.md). */
enum class ReviewState { WAITING, REVIEWED }

/**
 * Reading the coach's lists, the workout review and the client's view of the feedback (007
 * FR-002 – FR-009, FR-023 – FR-025; research R6, R7).
 */
@Service
class ReviewService(
    private val access: ReviewAccess,
    private val logs: WorkoutLogRepository,
    private val logExercises: WorkoutLogExerciseRepository,
    private val comments: ExerciseCommentRepository,
    private val feedbacks: WorkoutFeedbackRepository,
    private val requests: ChangeRequestRepository,
    private val workouts: WorkoutRepository,
    private val blocks: TrainingBlockRepository,
    private val exercises: ExerciseRepository,
    private val users: UserAccountRepository,
    private val logService: WorkoutLogService,
    private val videos: VideoService,
    private val videoRows: ExerciseVideoRepository,
    private val clock: Clock,
) {

    /** Logs awaiting review, the longest waiting first (FR-002). */
    @Transactional(readOnly = true)
    fun waiting(coach: UserAccount): List<ReviewListItemDto> = items(feedbacks.waitingLogs(coach.id), emptyMap())

    /** Logs reviewed in the last 30 days, the newest review first (FR-003). */
    @Transactional(readOnly = true)
    fun reviewed(coach: UserAccount): List<ReviewListItemDto> {
        val sent = feedbacks.reviewedSince(coach.id, clock.instant().minus(REVIEWED_FOR))
        val byId = logs.findAllById(sent.map { it.logId }).associateBy { it.id }
        return items(sent.mapNotNull { byId[it.logId] }, sent.associate { it.logId to it })
    }

    @Transactional(readOnly = true)
    fun review(coach: UserAccount, logId: UUID): WorkoutReviewDto {
        val log = access.coachLog(coach, logId)
        val client = users.findByIdOrNull(log.clientId)!!
        val feedback = feedbacks.findByLogId(log.id)
        val items = logExercises.findByLogIdOrderByPosition(log.id)
        return WorkoutReviewDto(
            log = logService.read(log, coach.id),
            clientFirstName = client.firstName,
            clientLastName = client.lastName,
            savedAt = log.createdAt,
            state = (if (feedback == null) ReviewState.WAITING else ReviewState.REVIEWED).name,
            exercises = exerciseFeedback(items, coach.id).map { it.second },
            feedback = feedback?.let { overall(it) },
        )
    }

    /** The coach feedback for the client; `404` without a coach comment and without feedback (FR-025). */
    @Transactional(readOnly = true)
    fun forClient(user: UserAccount, logId: UUID): ClientFeedbackDto {
        val log = access.clientLog(user, logId)
        val feedback = feedbacks.findByLogId(log.id)
        val items = logExercises.findByLogIdOrderByPosition(log.id)
        val labels = ReviewLabels.of(items.map { it.supersetKey })
        val entries = exerciseFeedback(items, user.id)
        if (feedback == null && entries.none { it.second.coachComment != null || it.second.videos.any { v -> v.review != null } }) throw notFound()
        val names = exercises.findAllById(items.map { it.exerciseId }.toSet()).associate { it.id to it.name }
        val coachId = feedback?.coachId ?: blocks.findByIdOrNull(log.blockId)!!.coachId
        return ClientFeedbackDto(
            logId = log.id,
            workoutName = workouts.findByIdOrNull(log.workoutId)?.name.orEmpty(),
            date = log.logDate,
            coachFirstName = users.findByIdOrNull(coachId)?.firstName.orEmpty(),
            feedback = feedback?.let { overall(it) },
            exercises = entries.mapIndexedNotNull { i, (item, e) ->
                if (!e.awaitingFeedback && e.coachComment == null) return@mapIndexedNotNull null
                ClientExerciseFeedbackDto(
                    logExerciseId = item.id, label = labels[i], exerciseName = names[item.exerciseId].orEmpty(),
                    awaitingFeedback = e.awaitingFeedback, clientComment = e.clientComment, actualRpe = e.actualRpe,
                    changeRequest = e.changeRequest, coachComment = e.coachComment, videos = e.videos,
                )
            },
        )
    }

    private fun exerciseFeedback(items: List<WorkoutLogExercise>, viewerId: UUID): List<Pair<WorkoutLogExercise, ExerciseFeedbackDto>> {
        if (items.isEmpty()) return emptyList()
        val ids = items.map { it.id }
        val videosByExercise = videos.forExercises(ids, viewerId).mapValues { (_, list) -> list.filter { it.status == "UPLOADED" } }
        val byExercise = comments.findByLogId(items.first().logId).associateBy { it.logExerciseId }
        val requestsByExercise = requests.findByLogExerciseIdIn(ids).associateBy { it.logExerciseId }
        val proposedNames = exercises.findAllById(requestsByExercise.values.map { it.proposedExerciseId }.toSet()).associate { it.id to it.name }
        return items.map { e ->
            val request = requestsByExercise[e.id]
            val exerciseVideos = videosByExercise[e.id].orEmpty()
            e to ExerciseFeedbackDto(
                logExerciseId = e.id,
                awaitingFeedback = awaitsFeedback(e, request) || exerciseVideos.isNotEmpty(),
                clientComment = e.feedbackComment,
                actualRpe = e.actualRpe,
                changeRequest = request?.let { changeRequest(it, proposedNames[it.proposedExerciseId].orEmpty()) },
                coachComment = byExercise[e.id]?.let { comment(it) },
                videos = exerciseVideos,
            )
        }
    }

    private fun items(list: List<WorkoutLog>, sent: Map<UUID, WorkoutFeedback>): List<ReviewListItemDto> {
        if (list.isEmpty()) return emptyList()
        val clients = users.findAllById(list.map { it.clientId }.toSet()).associateBy { it.id }
        val names = workouts.findAllById(list.map { it.workoutId }.toSet()).associate { it.id to it.name }
        val exercisesOfLogs = logExercises.findByLogIdInOrderByPosition(list.map { it.id })
        val byLog = exercisesOfLogs.groupBy { it.logId }
        val logOfExercise = exercisesOfLogs.associate { it.id to it.logId }
        val videoCounts = videoRows.findByLogExerciseIdIn(logOfExercise.keys).filter { it.status == VideoStatus.UPLOADED }
            .groupingBy { logOfExercise.getValue(it.logExerciseId!!) }.eachCount()
        val requestCounts = requests.findByLogExerciseIdIn(logOfExercise.keys)
            .groupingBy { logOfExercise.getValue(it.logExerciseId) }.eachCount()
        return list.map { log ->
            val commented = byLog[log.id].orEmpty().filter { !it.feedbackComment.isNullOrBlank() }
            val client = clients.getValue(log.clientId)
            ReviewListItemDto(
                logId = log.id,
                clientId = log.clientId,
                clientFirstName = client.firstName,
                clientLastName = client.lastName,
                workoutName = names[log.workoutId].orEmpty(),
                savedAt = log.createdAt,
                commentCount = commented.size,
                firstComment = commented.firstOrNull()?.feedbackComment,
                firstCommentRpe = commented.firstOrNull()?.actualRpe,
                reviewedAt = sent[log.id]?.sentAt,
                videoCount = videoCounts[log.id] ?: 0,
                changeRequestCount = requestCounts[log.id] ?: 0,
            )
        }
    }

    private fun overall(f: WorkoutFeedback) =
        OverallFeedbackDto(f.id, f.text, f.sentAt, users.findByIdOrNull(f.coachId)?.firstName.orEmpty())

    private fun notFound() = ApiException(HttpStatus.NOT_FOUND, ProblemCode.NOT_FOUND)

    companion object {
        val REVIEWED_FOR: Duration = Duration.ofDays(30)

        /** An exercise awaits feedback with a client comment or a change request (FR-008). */
        fun awaitsFeedback(e: WorkoutLogExercise, request: ChangeRequest?) = request != null || !e.feedbackComment.isNullOrBlank()

        fun comment(c: ExerciseComment) = CoachCommentDto(c.id, c.logExerciseId, c.text, c.sentAt)

        fun changeRequest(r: ChangeRequest, proposedName: String) =
            ChangeRequestDto(r.proposedExerciseId, proposedName, r.reason, r.status, r.answeredAt)
    }
}
