package com.logit.backend.progress.domain

import com.logit.backend.auth.persistence.AccountStatus
import com.logit.backend.auth.persistence.UserAccount
import com.logit.backend.auth.persistence.UserAccountRepository
import com.logit.backend.block.domain.BlockCalendar
import com.logit.backend.block.domain.BlockStatus
import com.logit.backend.block.domain.CoachClientAccess
import com.logit.backend.block.persistence.AmountUnit
import com.logit.backend.block.persistence.ExerciseRepository
import com.logit.backend.block.persistence.PlannedExerciseRepository
import com.logit.backend.block.persistence.TrainingBlock
import com.logit.backend.block.persistence.TrainingBlockRepository
import com.logit.backend.block.persistence.WorkoutRepository
import com.logit.backend.common.config.LogItProperties
import com.logit.backend.feedback.persistence.WorkoutFeedbackRepository
import com.logit.backend.log.domain.CompletionService
import com.logit.backend.log.persistence.WorkoutLog
import com.logit.backend.log.persistence.WorkoutLogExercise
import com.logit.backend.log.persistence.WorkoutLogExerciseRepository
import com.logit.backend.log.persistence.WorkoutLogRepository
import com.logit.backend.progress.api.ActivityDto
import com.logit.backend.progress.api.ActivityItemDto
import com.logit.backend.progress.api.ClientCompletionDto
import com.logit.backend.progress.api.ClientProgressDto
import com.logit.backend.progress.api.CoachProgressDto
import com.logit.backend.progress.api.ExerciseProgressDto
import com.logit.backend.progress.api.FinishedBlockDto
import com.logit.backend.progress.api.GoalDto
import com.logit.backend.progress.api.PersonalRecordDto
import com.logit.backend.progress.api.SessionDto
import com.logit.backend.progress.api.SessionSetDto
import com.logit.backend.progress.api.TopSetDto
import com.logit.backend.progress.api.WeekBarDto
import com.logit.backend.video.persistence.ExerciseVideoRepository
import com.logit.backend.video.persistence.VideoStatus
import java.math.RoundingMode
import java.time.Clock
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters
import java.util.UUID
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** Percent of [done] of [planned], rounded to whole percent; 0 without planned workouts (008 FR-002). */
fun percent(done: Int, planned: Int): Int =
    if (planned == 0) 0 else java.math.BigDecimal(done * 100).divide(java.math.BigDecimal(planned), 0, RoundingMode.HALF_UP).toInt()

/** Finished blocks and their completion (008 FR-001 – FR-007; research R2). */
@Service
class ClientProgressService(
    private val blocks: TrainingBlockRepository,
    private val workouts: WorkoutRepository,
    private val completion: CompletionService,
    private val calendar: BlockCalendar,
) {
    @Transactional(readOnly = true)
    fun progress(user: UserAccount): ClientProgressDto {
        val finished = finishedBlocks(user.id)
        val done = finished.sumOf { it.done }
        val planned = finished.sumOf { it.planned }
        return ClientProgressDto(
            since = finished.minOfOrNull { it.startDate },
            workoutsDone = done,
            blocksFinished = finished.size,
            averageCompletion = percent(done, planned),
            blocks = finished,
        )
    }

    /** Finished blocks of a client, newest first (also the client detail's past blocks, FR-018). */
    @Transactional(readOnly = true)
    fun finishedBlocks(clientId: UUID): List<FinishedBlockDto> {
        val today = calendar.today()
        val finished = blocks.findByClientIdOrderByStartDate(clientId).filter { calendar.status(it, today) == BlockStatus.FINISHED }
        if (finished.isEmpty()) return emptyList()
        val perBlock = workouts.findByBlockIdIn(finished.map { it.id }).groupingBy { it.blockId }.eachCount()
        val done = completion.forBlocks(finished.map { it.id })
        return finished.sortedByDescending { it.startDate }.map {
            FinishedBlockDto(it.id, it.name, it.startDate, it.endDate, it.weeks, done.getValue(it.id).doneFrom(1), (perBlock[it.id] ?: 0) * it.weeks)
        }
    }
}

/** One session of an exercise with its rules applied (research R3). */
internal data class Session(val log: WorkoutLog, val exercise: WorkoutLogExercise, val top: SetValue)

/** Sessions of one exercise of a client in date order, with records (008 FR-010, FR-011). */
internal fun sessionsOf(items: List<WorkoutLogExercise>, logs: Map<UUID, WorkoutLog>): List<Pair<Session, Boolean>> {
    val sessions = items.mapNotNull { e ->
        val log = logs[e.logId] ?: return@mapNotNull null
        val top = ProgressRules.topSet(e.loggedSets.map { SetValue(it.amount, it.weightKg) }) ?: return@mapNotNull null
        Session(log, e, top)
    }.sortedWith(compareBy({ it.log.logDate }, { it.log.createdAt }))
    return sessions.zip(ProgressRules.records(sessions.map { it.top }))
}

/** The progress of an exercise of a client (008 FR-008 – FR-012; research R3). */
@Service
class ExerciseProgressService(
    private val logs: WorkoutLogRepository,
    private val logExercises: WorkoutLogExerciseRepository,
    private val exercises: ExerciseRepository,
    private val plannedExercises: PlannedExerciseRepository,
    private val workouts: WorkoutRepository,
    private val blocks: TrainingBlockRepository,
    private val users: UserAccountRepository,
    private val access: CoachClientAccess,
) {
    @Transactional(readOnly = true)
    fun forClient(user: UserAccount, exerciseId: UUID, plannedExerciseId: UUID?) = progress(user.id, exerciseId, plannedExerciseId)

    @Transactional(readOnly = true)
    fun forCoach(coach: UserAccount, clientId: UUID, exerciseId: UUID, plannedExerciseId: UUID?): ExerciseProgressDto {
        val client = access.client(coach, clientId)
        return progress(client.id, exerciseId, plannedExerciseId)
    }

    private fun progress(clientId: UUID, exerciseId: UUID, plannedExerciseId: UUID?): ExerciseProgressDto {
        val exercise = exercises.findByIdOrNull(exerciseId) ?: throw com.logit.backend.common.api.ApiException(
            org.springframework.http.HttpStatus.NOT_FOUND, com.logit.backend.common.api.ProblemCode.NOT_FOUND,
        )
        val items = logExercises.findPerformedByClient(clientId, exerciseId)
        val logMap = logs.findAllById(items.map { it.logId }.toSet()).associateBy { it.id }
        val sessions = sessionsOf(items, logMap)
        val clientBlocks = blocks.findByClientIdOrderByStartDate(clientId)
        // The goal of the plan context, only from the client's own blocks (constitution III).
        val planned = plannedExerciseId?.let { plannedExercises.findByIdOrNull(it) }
            ?.takeIf { p -> workouts.findByIdOrNull(p.workoutId)?.blockId in clientBlocks.map { it.id } }
        val latest = sessions.lastOrNull()?.first?.exercise
        val goal = when {
            planned != null -> planned.weightKg?.let { GoalDto(it.stripTrailingZeros(), planned.weightMode!!) }
            else -> latest?.weightKg?.let { GoalDto(it.stripTrailingZeros(), latest.weightMode!!) }
        }
        val unit = planned?.unit ?: latest?.unit ?: AmountUnit.REPS
        return ExerciseProgressDto(
            exerciseId = exercise.id,
            exerciseName = exercise.name,
            unit = unit,
            goal = goal,
            blockStarts = clientBlocks.map { it.startDate },
            sessions = sessions.map { (s, record) ->
                val sets = s.exercise.loggedSets.map { SetValue(it.amount, it.weightKg) }
                SessionDto(
                    logId = s.log.id,
                    date = s.log.logDate,
                    sets = s.exercise.loggedSets.map { SessionSetDto(it.number, it.amount.stripTrailingZeros(), it.weightKg?.stripTrailingZeros()) },
                    actualRpe = s.exercise.actualRpe,
                    topSet = TopSetDto(s.top.amount.stripTrailingZeros(), s.top.weightKg?.stripTrailingZeros()),
                    estimatedOneRepMax = ProgressRules.oneRepMax(sets, s.exercise.unit),
                    personalRecord = record,
                )
            },
        )
    }
}

/** The coach's overview of the current month (008 FR-013 – FR-020; research R4). */
@Service
class CoachProgressService(
    private val users: UserAccountRepository,
    private val blocks: TrainingBlockRepository,
    private val workouts: WorkoutRepository,
    private val logs: WorkoutLogRepository,
    private val logExercises: WorkoutLogExerciseRepository,
    private val exercises: ExerciseRepository,
    private val completion: CompletionService,
    private val calendar: BlockCalendar,
    private val videos: ExerciseVideoRepository,
    private val properties: LogItProperties,
) {
    @Transactional(readOnly = true)
    fun progress(coach: UserAccount): CoachProgressDto {
        val today = calendar.today()
        val month = YearMonth.from(today)
        val clients = users.findByCoachIdAndStatus(coach.id, AccountStatus.ACTIVE).filter { it.id != coach.id }
        val clientIds = clients.map { it.id }
        val clientBlocks = if (clientIds.isEmpty()) emptyList() else blocks.findByClientIdInOrderByStartDate(clientIds)
        val perBlock = if (clientBlocks.isEmpty()) emptyMap() else workouts.findByBlockIdIn(clientBlocks.map { it.id }).groupingBy { it.blockId }.eachCount()
        val done = completion.forBlocks(clientBlocks.map { it.id })
        val completions = clients.mapNotNull { client ->
            var planned = 0; var logged = 0; var weeks = 0
            for (block in clientBlocks.filter { it.clientId == client.id }) {
                for (n in 1..block.weeks) {
                    if (YearMonth.from(block.startDate.plusDays(7L * (n - 1))) != month) continue
                    weeks++
                    planned += perBlock[block.id] ?: 0
                    logged += done.getValue(block.id).done(n)
                }
            }
            if (planned == 0) null else ClientCompletionDto(client.id, client.firstName, client.lastName, logged, planned, weeks)
        }.sortedByDescending { percent(it.done, it.planned) }

        val allLogs = if (clientIds.isEmpty()) emptyList() else logs.findByClientIdIn(clientIds)
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val weekBars = (5 downTo 0).map { back ->
            val start = monday.minusWeeks(back.toLong())
            WeekBarDto(start, allLogs.count { it.logDate >= start && it.logDate <= start.plusDays(6) }, back == 0)
        }
        val records = monthRecords(clients, allLogs, month)
        return CoachProgressDto(
            month = month.toString(),
            done = completions.sumOf { it.done },
            planned = completions.sumOf { it.planned },
            activeClients = clients.size,
            newRecords = records.size,
            videosReviewed = videos.countByReviewedByAndReviewedAtBetween(
                coach.id,
                month.atDay(1).atStartOfDay(properties.timeZone).toInstant(),
                month.plusMonths(1).atDay(1).atStartOfDay(properties.timeZone).toInstant(),
            ).toInt(),
            weeks = weekBars,
            clients = completions,
            records = records,
        )
    }

    private fun monthRecords(clients: List<UserAccount>, allLogs: List<WorkoutLog>, month: YearMonth): List<PersonalRecordDto> {
        if (allLogs.isEmpty()) return emptyList()
        val logMap = allLogs.associateBy { it.id }
        val items = logExercises.findByLogIdInOrderByPosition(allLogs.map { it.id })
        val names = exercises.findAllById(items.map { it.exerciseId }.toSet()).associate { it.id to it.name }
        val byClient = clients.associateBy { it.id }
        return items.groupBy { logMap.getValue(it.logId).clientId to it.exerciseId }.flatMap { (key, list) ->
            val sessions = sessionsOf(list, logMap)
            sessions.mapIndexedNotNull { i, (s, record) ->
                if (!record || YearMonth.from(s.log.logDate) != month) return@mapIndexedNotNull null
                PersonalRecordDto(
                    clientId = key.first,
                    clientFirstName = byClient[key.first]?.firstName.orEmpty(),
                    exerciseId = key.second,
                    exerciseName = names[key.second].orEmpty(),
                    date = s.log.logDate,
                    unit = s.exercise.unit,
                    amount = s.top.amount.stripTrailingZeros(),
                    weightKg = s.top.weightKg?.stripTrailingZeros(),
                    gain = ProgressRules.gain(s.top, sessions.take(i).map { it.first.top })?.stripTrailingZeros(),
                )
            }
        }.sortedWith(compareByDescending<PersonalRecordDto> { it.date })
    }
}

/** Recent activity of the coach's active clients (008 FR-021 – FR-026; research R5). */
@Service
class ActivityService(
    private val users: UserAccountRepository,
    private val logs: WorkoutLogRepository,
    private val logExercises: WorkoutLogExerciseRepository,
    private val workouts: WorkoutRepository,
    private val exercises: ExerciseRepository,
    private val feedbacks: WorkoutFeedbackRepository,
    private val videos: ExerciseVideoRepository,
    private val clock: Clock,
) {
    @Transactional(readOnly = true)
    fun activity(coach: UserAccount, limit: Int?): ActivityDto {
        val clients = users.findByCoachIdAndStatus(coach.id, AccountStatus.ACTIVE).filter { it.id != coach.id }.associateBy { it.id }
        if (clients.isEmpty()) return ActivityDto(0, emptyList())
        val recent = logs.findByClientIdInAndCreatedAtAfterOrderByCreatedAtDesc(clients.keys, clock.instant().minus(PERIOD))
            .filter { !it.loggedByCoach }
        if (recent.isEmpty()) return ActivityDto(0, emptyList())
        val ids = recent.map { it.id }
        val items = logExercises.findByLogIdInOrderByPosition(ids).groupBy { it.logId }
        val workoutNames = workouts.findAllById(recent.map { it.workoutId }.toSet()).associate { it.id to it.name }
        val names = exercises.findAllById(items.values.flatten().flatMap { listOf(it.exerciseId, it.originalExerciseId) }.toSet()).associate { it.id to it.name }
        val reviewed = feedbacks.findByLogIdIn(ids).map { it.logId }.toSet()
        val logOfExercise = items.values.flatten().associate { it.id to it.logId }
        val videoCounts = videos.findByLogExerciseIdIn(logOfExercise.keys).filter { it.status == VideoStatus.UPLOADED }
            .groupingBy { logOfExercise.getValue(it.logExerciseId!!) }.eachCount()
        val all = recent.flatMap { log ->
            val state = when {
                !log.needsReview -> "NONE"
                log.id in reviewed -> "REVIEWED"
                else -> "WAITING"
            }
            fun item(type: String, e: WorkoutLogExercise? = null, comment: String? = null, rpe: Int? = null, count: Int? = null, videoCount: Int? = null) = ActivityItemDto(
                type = type, logId = log.id, clientId = log.clientId, clientFirstName = clients[log.clientId]?.firstName.orEmpty(),
                workoutName = workoutNames[log.workoutId].orEmpty(), at = log.createdAt,
                exerciseName = e?.let { names[it.exerciseId] }, originalExerciseName = e?.takeIf { it.swapped }?.let { names[it.originalExerciseId] },
                comment = comment, actualRpe = rpe, exerciseCount = count, videoCount = videoCount, reviewState = state,
            )
            val exercisesOfLog = items[log.id].orEmpty()
            val uploaded = videoCounts[log.id]?.let { listOf(item("UPLOADED", videoCount = it)) }.orEmpty()
            listOf(item("LOGGED", count = exercisesOfLog.count { it.loggedSets.isNotEmpty() })) + uploaded + exercisesOfLog.flatMap { e ->
                listOfNotNull(
                    e.feedbackComment?.takeIf { it.isNotBlank() }?.let { item("COMMENTED", e, comment = it) },
                    e.actualRpe?.let { item("RATED", e, rpe = it) },
                    item("SWAPPED", e).takeIf { e.swapped },
                )
            }
        }
        return ActivityDto(all.size, if (limit != null) all.take(limit) else all)
    }

    companion object {
        val PERIOD: Duration = Duration.ofDays(30)
    }
}
