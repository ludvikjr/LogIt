package com.logit.backend.log.domain

import com.logit.backend.auth.persistence.UserAccount
import com.logit.backend.auth.persistence.UserAccountRepository
import com.logit.backend.block.api.AmountDto
import com.logit.backend.block.api.RpeDto
import com.logit.backend.block.api.WeightDto
import com.logit.backend.block.domain.BlockCalendar
import com.logit.backend.block.domain.CoachClientAccess
import com.logit.backend.block.persistence.ExerciseRepository
import com.logit.backend.block.persistence.PlannedExerciseRepository
import com.logit.backend.block.persistence.TrainingBlock
import com.logit.backend.block.persistence.TrainingBlockRepository
import com.logit.backend.block.persistence.Workout
import com.logit.backend.block.persistence.WorkoutRepository
import com.logit.backend.common.api.ApiException
import com.logit.backend.common.api.ProblemCode
import com.logit.backend.common.api.ValidationException
import com.logit.backend.feedback.domain.ReviewService
import com.logit.backend.feedback.persistence.ExerciseCommentRepository
import com.logit.backend.feedback.persistence.WorkoutFeedbackRepository
import com.logit.backend.log.api.ActivityItemDto
import com.logit.backend.log.api.CheckInDto
import com.logit.backend.log.api.FeedbackSummaryDto
import com.logit.backend.log.api.LoggedExerciseDto
import com.logit.backend.log.api.LoggedSetDto
import com.logit.backend.log.api.PrescriptionDto
import com.logit.backend.log.api.WeekProgressDto
import com.logit.backend.log.api.WorkoutLogDto
import com.logit.backend.log.api.WorkoutLogInput
import com.logit.backend.log.persistence.ChangeRequest
import com.logit.backend.log.persistence.ChangeRequestRepository
import com.logit.backend.log.persistence.LoggedSet
import com.logit.backend.log.persistence.WorkoutLog
import com.logit.backend.log.persistence.WorkoutLogExercise
import com.logit.backend.log.persistence.WorkoutLogExerciseRepository
import com.logit.backend.log.persistence.WorkoutLogRepository
import com.logit.backend.video.domain.VideoService
import java.time.Clock
import java.util.UUID
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** A saved log and whether this request created it (`201`) or found it from an earlier attempt (`200`). */
data class SavedLog(val log: WorkoutLogDto, val created: Boolean)

/**
 * Saving and reading workout logs (UC04; 006 research R1 – R3, R8, R10, R11). A log is written as a
 * whole after [LogValidator] accepted it; a retry with the same id returns the stored log, and a
 * second log of a workout in the same week is refused with `409`.
 */
@Service
class WorkoutLogService(
    private val blocks: TrainingBlockRepository,
    private val workouts: WorkoutRepository,
    private val plannedExercises: PlannedExerciseRepository,
    private val exercises: ExerciseRepository,
    private val logs: WorkoutLogRepository,
    private val logExercises: WorkoutLogExerciseRepository,
    private val changeRequests: ChangeRequestRepository,
    private val coachComments: ExerciseCommentRepository,
    private val feedbacks: WorkoutFeedbackRepository,
    private val users: UserAccountRepository,
    private val completion: CompletionService,
    private val validator: LogValidator,
    private val access: CoachClientAccess,
    private val calendar: BlockCalendar,
    private val videos: VideoService,
    private val clock: Clock,
) {

    /** The caller logs a workout of their own block. */
    @Transactional
    fun saveAsClient(user: UserAccount, workoutId: UUID, input: WorkoutLogInput): SavedLog {
        val (workout, block) = workoutOf(workoutId)
        if (block.clientId != user.id) throw notFound()
        return save(user, user.id, block, workout, input, byCoach = false)
    }

    /** A coach logs a workout of an active client (or of themselves with own training), UC04 1a. */
    @Transactional
    fun saveAsCoach(coach: UserAccount, clientId: UUID, workoutId: UUID, input: WorkoutLogInput): SavedLog {
        val client = access.client(coach, clientId)
        val (workout, block) = workoutOf(workoutId)
        if (block.clientId != client.id) throw notFound()
        return save(coach, client.id, block, workout, input, byCoach = client.id != coach.id)
    }

    @Transactional(readOnly = true)
    fun getForClient(user: UserAccount, logId: UUID): WorkoutLogDto {
        val log = logs.findByIdOrNull(logId)?.takeIf { it.clientId == user.id } ?: throw notFound()
        return dto(log, user.id)
    }

    @Transactional(readOnly = true)
    fun getForCoach(coach: UserAccount, logId: UUID): WorkoutLogDto {
        val log = logs.findByIdOrNull(logId) ?: throw notFound()
        access.client(coach, log.clientId)
        return dto(log, coach.id)
    }

    /** A log read by the review of `007` (research R6); access is checked by the caller. */
    @Transactional(readOnly = true)
    fun read(log: WorkoutLog, viewerId: UUID): WorkoutLogDto = dto(log, viewerId)

    /**
     * The caller's latest logged and reviewed workouts, newest first, at most 5 (006 FR-024, research
     * R10; 007 FR-022, research R8). Reviews are read through the `feedback` repositories.
     */
    @Transactional(readOnly = true)
    fun activity(user: UserAccount): List<ActivityItemDto> {
        val latest = logs.findTop5ByClientIdOrderByLogDateDescCreatedAtDesc(user.id)
        val reviews = feedbacks.latestForClient(user.id, org.springframework.data.domain.PageRequest.of(0, ACTIVITY_SIZE))
        if (latest.isEmpty() && reviews.isEmpty() && videos.latestReviews(user.id).isEmpty()) return emptyList()
        val reviewedLogs = logs.findAllById(reviews.map { it.logId }).associateBy { it.id }
        val names = workouts.findAllById((latest.map { it.workoutId } + reviewedLogs.values.map { it.workoutId }).toSet()).associate { it.id to it.name }
        val performed = logExercises.performedCounts(latest.map { it.id }).associate { (it[0] as UUID) to (it[1] as Number).toInt() }
        val people = users.findAllById((latest.map { it.loggedBy } + reviews.map { it.coachId }).toSet()).associate { it.id to it.firstName }
        val commentCounts = coachComments.findByLogIdIn(reviews.map { it.logId }).groupingBy { it.logId }.eachCount()
        // 010 FR-016: "{coach} reviewed your video", one item per reviewed video.
        val videoReviews = videos.latestReviews(user.id)
        val videoLogs = logs.findAllById(videoReviews.map { it.logId }.toSet()).associateBy { it.id }
        val videoNames = workouts.findAllById(videoLogs.values.map { it.workoutId }.toSet()).associate { it.id to it.name }
        val reviewers = users.findAllById(videoReviews.map { it.coachId }.toSet()).associate { it.id to it.firstName }
        val reviewedVideos = videoReviews.map {
            it.reviewedAt to ActivityItemDto(
                type = "VIDEO_REVIEWED",
                logId = it.logId,
                date = calendar.dateOf(it.reviewedAt),
                workoutName = videoLogs[it.logId]?.let { l -> videoNames[l.workoutId] }.orEmpty(),
                coachName = reviewers[it.coachId].orEmpty(),
                isNew = !it.seen,
            )
        }
        val reviewed = reviews.map {
            it.sentAt to ActivityItemDto(
                type = "WORKOUT_REVIEWED",
                logId = it.logId,
                date = calendar.dateOf(it.sentAt),
                workoutName = reviewedLogs[it.logId]?.let { l -> names[l.workoutId] }.orEmpty(),
                coachName = people[it.coachId].orEmpty(),
                commentCount = commentCounts[it.logId] ?: 0,
                isNew = it.seenAt == null,
            )
        }
        val logged = latest.map {
            it.createdAt to ActivityItemDto(
                type = "WORKOUT_LOGGED",
                logId = it.id,
                date = it.logDate,
                workoutName = names[it.workoutId].orEmpty(),
                durationSeconds = it.durationSeconds,
                exerciseCount = performed[it.id] ?: 0,
                loggedByCoach = it.loggedByCoach,
                loggedByName = people[it.loggedBy].orEmpty(),
            )
        }
        // Items are ordered by their day (the log date or the review date), then by the time they happened.
        return (reviewed + reviewedVideos + logged)
            .sortedWith(compareByDescending<Pair<java.time.Instant, ActivityItemDto>> { it.second.date }.thenByDescending { it.first })
            .take(ACTIVITY_SIZE)
            .map { it.second }
    }

    private fun save(caller: UserAccount, clientId: UUID, block: TrainingBlock, workout: Workout, input: WorkoutLogInput, byCoach: Boolean): SavedLog {
        input.id?.let { id ->
            logs.findByIdOrNull(id)?.let { existing ->
                if (existing.clientId == clientId && existing.workoutId == workout.id) return SavedLog(dto(existing, caller.id), created = false)
                throw ApiException(HttpStatus.CONFLICT, ProblemCode.WORKOUT_ALREADY_LOGGED)
            }
        }
        val planned = plannedExercises.findByWorkoutIdInOrderByPosition(listOf(workout.id)).map { it.id }.toSet()
        val referenced = input.exercises.flatMap { listOfNotNull(it.exerciseId, it.originalExerciseId, it.changeRequest?.proposedExerciseId) }.toSet()
        val known = if (referenced.isEmpty()) emptySet() else exercises.findAllById(referenced).map { it.id }.toSet()
        val context = LogValidationContext(calendar.today(), block, planned, known)
        validator.validate(input, context).takeIf { it.isNotEmpty() }?.let { throw ValidationException(it) }

        val date = input.date!!
        val week = LogValidator.weekOf(block, date)
        if (logs.existsByWorkoutIdAndWeekNumber(workout.id, week)) throw ApiException(HttpStatus.CONFLICT, ProblemCode.WORKOUT_ALREADY_LOGGED)
        val checkIn = input.checkIn ?: CheckInDto()
        val log = WorkoutLog(
            id = input.id!!, clientId = clientId, blockId = block.id, workoutId = workout.id, weekNumber = week, logDate = date,
            startedAt = input.startedAt!!, finishedAt = input.finishedAt!!, durationSeconds = input.durationSeconds!!,
            durationManual = input.durationManual!!, loggedBy = caller.id, loggedByCoach = byCoach,
            sleepHours = checkIn.sleepHours, pain = checkIn.pain?.trim()?.ifEmpty { null },
            otherFactors = checkIn.otherFactors?.trim()?.ifEmpty { null }, createdAt = clock.instant(),
            needsReview = ReviewRules.needsReview(
                loggedByCoach = byCoach,
                ownTraining = block.clientId == block.coachId,
                comments = input.exercises.map { it.feedbackComment },
                changeRequests = input.exercises.count { it.changeRequest != null },
                videos = videos.uploadedCount(clientId, input.exercises.flatMap { e -> e.videos.map { it.id } }),
            ),
        )
        try {
            logs.insert(log)
            input.exercises.forEachIndexed { position, e ->
                val p = e.prescription!!
                val performed = e.exerciseId ?: e.originalExerciseId!!
                val logExerciseId = UUID.randomUUID()
                logExercises.insert(
                    WorkoutLogExercise(
                        id = logExerciseId, logId = log.id, position = position, plannedExerciseId = e.plannedExerciseId,
                        supersetKey = e.supersetKey, supersetRounds = e.supersetRounds, originalExerciseId = e.originalExerciseId!!,
                        exerciseId = performed, swapped = performed != e.originalExerciseId, sets = p.sets!!, unit = p.unit!!,
                        amountMin = p.amount!!.min!!, amountMax = p.amount.max, rpeMin = p.rpe?.min, rpeMax = p.rpe?.max,
                        weightKg = p.weight?.kg, weightMode = p.weight?.mode, note = p.note?.trim()?.ifEmpty { null },
                        feedbackComment = e.feedbackComment?.trim()?.ifEmpty { null }, actualRpe = e.actualRpe,
                        loggedSets = e.sets.sortedBy { it.number }.map { LoggedSet(it.number!!, it.amount!!, it.weightKg) }.toMutableList(),
                    ),
                )
                // 010 research R3: videos uploaded during the workout belong to the logged exercise now.
                videos.attach(clientId, byCoach, logExerciseId, e.videos, "exercises[$position].videos")
                // 007 FR-035: change requests reach the coach only with the saved log.
                e.changeRequest?.let { r ->
                    changeRequests.insert(
                        ChangeRequest(
                            id = UUID.randomUUID(), clientId = clientId, coachId = block.coachId, blockId = block.id, workoutId = workout.id,
                            plannedExerciseId = e.plannedExerciseId, originalExerciseId = e.originalExerciseId!!,
                            proposedExerciseId = r.proposedExerciseId!!, reason = r.reason!!.trim(), status = PENDING,
                            createdAt = log.createdAt, logExerciseId = logExerciseId,
                        ),
                    )
                }
            }
            logs.flush()
        } catch (ex: DataIntegrityViolationException) {
            if (ex.mostSpecificCause.message?.contains("uq_workout_log_week") == true) throw ApiException(HttpStatus.CONFLICT, ProblemCode.WORKOUT_ALREADY_LOGGED)
            throw ex
        }
        return SavedLog(dto(log, caller.id), created = true)
    }

    private fun workoutOf(workoutId: UUID): Pair<Workout, TrainingBlock> {
        val workout = workouts.findByIdOrNull(workoutId) ?: throw notFound()
        val block = blocks.findByIdOrNull(workout.blockId) ?: throw notFound()
        return workout to block
    }

    private fun dto(log: WorkoutLog, viewerId: UUID): WorkoutLogDto {
        val block = blocks.findByIdOrNull(log.blockId)!!
        val items = logExercises.findByLogIdOrderByPosition(log.id)
        val videosByExercise = videos.forExercises(items.map { it.id }, viewerId)
        val requests = changeRequests.findByLogExerciseIdIn(items.map { it.id }).associateBy { it.logExerciseId }
        val names = exercises.findAllById(
            (items.flatMap { listOf(it.exerciseId, it.originalExerciseId) } + requests.values.map { it.proposedExerciseId }).toSet(),
        ).associate { it.id to it.name }
        val weekStart = block.startDate.plusDays(7L * (log.weekNumber - 1))
        val planned = workouts.findByBlockIdOrderByPosition(block.id).size
        return WorkoutLogDto(
            id = log.id,
            clientId = log.clientId,
            workoutId = log.workoutId,
            workoutName = workouts.findByIdOrNull(log.workoutId)?.name.orEmpty(),
            blockId = log.blockId,
            date = log.logDate,
            startedAt = log.startedAt,
            finishedAt = log.finishedAt,
            durationSeconds = log.durationSeconds,
            durationManual = log.durationManual,
            loggedByCoach = log.loggedByCoach,
            loggedByName = users.findByIdOrNull(log.loggedBy)?.firstName.orEmpty(),
            checkIn = CheckInDto(log.sleepHours?.stripTrailingZeros(), log.pain, log.otherFactors),
            exercises = items.map { e ->
                LoggedExerciseDto(
                    id = e.id,
                    plannedExerciseId = e.plannedExerciseId,
                    supersetKey = e.supersetKey,
                    supersetRounds = e.supersetRounds,
                    originalExerciseId = e.originalExerciseId,
                    originalExerciseName = names[e.originalExerciseId].orEmpty(),
                    exerciseId = e.exerciseId,
                    exerciseName = names[e.exerciseId].orEmpty(),
                    swapped = e.swapped,
                    prescription = PrescriptionDto(
                        sets = e.sets,
                        unit = e.unit,
                        amount = AmountDto(e.amountMin.stripTrailingZeros(), e.amountMax?.stripTrailingZeros()),
                        rpe = e.rpeMin?.let { RpeDto(it, e.rpeMax) },
                        weight = e.weightKg?.let { WeightDto(it.stripTrailingZeros(), e.weightMode) },
                        note = e.note,
                    ),
                    sets = e.loggedSets.map { LoggedSetDto(it.number, it.amount.stripTrailingZeros(), it.weightKg?.stripTrailingZeros()) },
                    feedbackComment = e.feedbackComment,
                    actualRpe = e.actualRpe,
                    videos = videosByExercise[e.id].orEmpty(),
                    changeRequest = requests[e.id]?.let { ReviewService.changeRequest(it, names[it.proposedExerciseId].orEmpty()) },
                )
            },
            coachFirstName = users.findByIdOrNull(block.coachId)?.firstName.orEmpty(),
            feedback = feedbackSummary(log, block.coachId, videosByExercise.values.flatten().count { it.review != null }),
            week = WeekProgressDto(
                number = log.weekNumber,
                startDate = weekStart,
                endDate = weekStart.plusDays(6),
                done = completion.forBlocks(listOf(block.id)).getValue(block.id).done(log.weekNumber),
                planned = planned,
            ),
        )
    }

    /** The entry to the coach feedback (007 FR-024); a video review counts as a comment (010). */
    private fun feedbackSummary(log: WorkoutLog, blockCoachId: UUID, videoReviews: Int): FeedbackSummaryDto? {
        val feedback = feedbacks.findByLogId(log.id)
        val comments = coachComments.findByLogId(log.id)
        if (feedback == null && comments.isEmpty() && videoReviews == 0) return null
        val coachId = feedback?.coachId ?: comments.firstOrNull()?.coachId ?: blockCoachId
        return FeedbackSummaryDto(
            state = if (feedback == null) "COMMENTED" else "REVIEWED",
            coachFirstName = users.findByIdOrNull(coachId)?.firstName.orEmpty(),
            commentCount = comments.size + videoReviews,
        )
    }

    private fun notFound() = ApiException(HttpStatus.NOT_FOUND, ProblemCode.NOT_FOUND)

    companion object {
        const val ACTIVITY_SIZE = 5
        const val PENDING = "PENDING"
        const val ANSWERED = "ANSWERED"
    }
}
