package com.logit.backend.block.domain

import com.logit.backend.auth.persistence.UserAccount
import com.logit.backend.auth.persistence.UserAccountRepository
import com.logit.backend.block.api.AmountDto
import com.logit.backend.block.api.BlockContextDto
import com.logit.backend.block.api.ClientBlockDto
import com.logit.backend.block.api.ClientExerciseDto
import com.logit.backend.block.api.ClientWorkoutDto
import com.logit.backend.block.api.CoachDto
import com.logit.backend.block.api.PlanDto
import com.logit.backend.block.api.RpeDto
import com.logit.backend.block.api.SupersetDto
import com.logit.backend.block.api.WeekStatusDto
import com.logit.backend.block.api.WeightDto
import com.logit.backend.block.api.WorkoutSummaryDto
import com.logit.backend.block.persistence.ExerciseRepository
import com.logit.backend.block.persistence.PlannedExerciseRepository
import com.logit.backend.block.persistence.SupersetRepository
import com.logit.backend.block.persistence.TrainingBlock
import com.logit.backend.block.persistence.TrainingBlockRepository
import com.logit.backend.block.persistence.Workout
import com.logit.backend.block.persistence.WorkoutRepository
import com.logit.backend.common.api.ApiException
import com.logit.backend.common.api.ProblemCode
import com.logit.backend.log.api.ThisWeekDto
import com.logit.backend.log.api.ThisWeekWorkoutDto
import com.logit.backend.log.domain.BlockCompletion
import com.logit.backend.log.domain.CompletionService
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.util.UUID

/**
 * The caller's own plan as a client (UC03; 005 research R1 – R6). Every query is scoped to blocks
 * whose client is the caller, which covers a client and a coach with own training; a block or
 * workout of anyone else, or of a finished block, is answered as not found. Nothing is written.
 */
@Service
class MyPlanService(
    private val blocks: TrainingBlockRepository,
    private val workouts: WorkoutRepository,
    private val supersets: SupersetRepository,
    private val plannedExercises: PlannedExerciseRepository,
    private val exercises: ExerciseRepository,
    private val users: UserAccountRepository,
    private val calendar: BlockCalendar,
    private val completion: CompletionService,
    private val feedbacks: com.logit.backend.feedback.persistence.WorkoutFeedbackRepository,
) {
    private val calculator = MyPlanCalculator(calendar)

    @Transactional(readOnly = true)
    fun plan(user: UserAccount): PlanDto {
        val today = calendar.today()
        val (current, next) = calculator.select(blocks.findByClientIdOrderByStartDate(user.id), today)
        val shown = listOfNotNull(current, next)
        val content = workoutsOf(shown.map { it.id })
        val done = completion.forBlocks(shown.map { it.id })
        return PlanDto(
            today = today,
            coach = coachOf(user),
            currentBlock = current?.let { calculator.clientBlock(it, content[it.id].orEmpty(), today, done.getValue(it.id)) },
            nextBlock = next?.let { calculator.clientBlock(it, content[it.id].orEmpty(), today, done.getValue(it.id)) },
        )
    }

    @Transactional(readOnly = true)
    fun block(user: UserAccount, blockId: UUID): ClientBlockDto {
        val today = calendar.today()
        // 008 research R2: finished blocks are shown too, with every week in the past.
        val block = blocks.findById(blockId).orElseThrow(::notFound).takeIf { it.clientId == user.id } ?: throw notFound()
        return history(block)
    }

    /** A block of a client with its weeks and logs, also finished (008 FR-005, FR-018); access is checked by the caller. */
    @Transactional(readOnly = true)
    fun history(block: TrainingBlock): ClientBlockDto {
        val today = calendar.today()
        return calculator.clientBlock(block, workoutsOf(listOf(block.id))[block.id].orEmpty(), today, completion.forBlocks(listOf(block.id)).getValue(block.id))
    }

    @Transactional(readOnly = true)
    fun workout(user: UserAccount, workoutId: UUID): ClientWorkoutDto {
        val today = calendar.today()
        val workout = workouts.findById(workoutId).orElseThrow(::notFound)
        val block = ownVisibleBlock(user, workout.blockId, today)
        val planned = plannedExercises.findByWorkoutIdInOrderByPosition(listOf(workout.id))
        val names = exercises.findAllById(planned.map { it.exerciseId }.toSet()).associate { it.id to it.name }
        val log = calendar.currentWeek(block, today)?.let { completion.forBlocks(listOf(block.id)).getValue(block.id).log(it, workout.id) }
        return ClientWorkoutDto(
            id = workout.id,
            name = workout.name,
            durationMinutes = workout.durationMinutes,
            block = BlockContextDto(block.id, block.name, block.startDate, calendar.status(block, today).name, calendar.currentWeek(block, today), block.weeks),
            coach = coachOf(user),
            supersets = supersets.findByWorkoutIdIn(listOf(workout.id)).map { SupersetDto(it.id, it.rounds) },
            exercises = planned.map { p ->
                ClientExerciseDto(
                    id = p.id,
                    exerciseId = p.exerciseId,
                    exerciseName = names.getValue(p.exerciseId),
                    supersetId = p.supersetId,
                    sets = p.sets,
                    unit = p.unit,
                    amount = AmountDto(p.amountMin.stripTrailingZeros(), p.amountMax?.stripTrailingZeros()),
                    rpe = p.rpeMin?.let { RpeDto(it, p.rpeMax) },
                    weight = p.weightKg?.let { WeightDto(it.stripTrailingZeros(), p.weightMode) },
                    note = p.note,
                )
            },
            doneThisWeek = log != null,
            logId = log?.id,
        )
    }

    /** "This week" of a client's current block for the coach's client detail (006 FR-037), or null. */
    @Transactional(readOnly = true)
    fun thisWeek(clientId: UUID): ThisWeekDto? {
        val today = calendar.today()
        val block = calculator.select(blocks.findByClientIdOrderByStartDate(clientId), today).first ?: return null
        val week = calendar.currentWeek(block, today) ?: return null
        val start = block.startDate.plusDays(7L * (week - 1))
        val done = completion.forBlocks(listOf(block.id)).getValue(block.id)
        val blockWorkouts = workouts.findByBlockIdOrderByPosition(block.id)
        val weekLogs = blockWorkouts.mapNotNull { done.log(week, it.id)?.id }
        // 007 FR-029: a waiting or reviewed workout opens its review.
        val reviewed = if (weekLogs.isEmpty()) emptySet() else feedbacks.findByLogIdIn(weekLogs).map { it.logId }.toSet()
        return ThisWeekDto(
            number = week,
            startDate = start,
            endDate = start.plusDays(6),
            done = done.done(week),
            planned = blockWorkouts.size,
            workouts = blockWorkouts.map { w ->
                val log = done.log(week, w.id)
                val reviewState = when {
                    log == null || !log.needsReview -> "NONE"
                    log.id in reviewed -> "REVIEWED"
                    else -> "WAITING"
                }
                ThisWeekWorkoutDto(w.id, w.name, w.position, log?.logDate, log?.id, log?.loggedByCoach ?: false, reviewState)
            },
        )
    }

    /** A current or upcoming block of the caller; anything else is "not found" (research R1). */
    private fun ownVisibleBlock(user: UserAccount, blockId: UUID, today: LocalDate): TrainingBlock {
        val block = blocks.findById(blockId).orElseThrow(::notFound)
        if (block.clientId != user.id || calendar.status(block, today) == BlockStatus.FINISHED) throw notFound()
        return block
    }

    /** The coach of the caller; a coach with own training is their own coach (003). */
    private fun coachOf(user: UserAccount): CoachDto {
        val coach = user.coachId?.takeIf { it != user.id }?.let { users.findById(it).orElse(null) } ?: user
        return CoachDto(coach.firstName)
    }

    private fun notFound() = ApiException(HttpStatus.NOT_FOUND, ProblemCode.NOT_FOUND)

    /** Workouts of [blockIds] in block order with their counts, loaded in three queries. */
    private fun workoutsOf(blockIds: List<UUID>): Map<UUID, List<BlockWorkout>> {
        val ws = if (blockIds.isEmpty()) emptyList() else workouts.findByBlockIdIn(blockIds)
        if (ws.isEmpty()) return emptyMap()
        val ids = ws.map { it.id }
        val exerciseCounts = plannedExercises.findByWorkoutIdInOrderByPosition(ids).groupingBy { it.workoutId }.eachCount()
        val supersetCounts = supersets.findByWorkoutIdIn(ids).groupingBy { it.workoutId }.eachCount()
        return ws.sortedBy { it.position }
            .map { BlockWorkout(it, exerciseCounts[it.id] ?: 0, supersetCounts[it.id] ?: 0) }
            .groupBy { it.workout.blockId }
    }
}

/** A workout of a block with the number of its planned exercises and supersets. */
data class BlockWorkout(val workout: Workout, val exerciseCount: Int, val supersetCount: Int)

/** Pure rules of the client's plan (FR-002, FR-023; research R2 – R4). */
class MyPlanCalculator(private val calendar: BlockCalendar) {

    /** The current block (its dates contain today) and the next one (earliest start after today). */
    fun select(clientBlocks: List<TrainingBlock>, today: LocalDate): Pair<TrainingBlock?, TrainingBlock?> {
        val current = clientBlocks.firstOrNull { calendar.status(it, today) == BlockStatus.CURRENT }
        val next = clientBlocks.filter { calendar.status(it, today) == BlockStatus.UPCOMING }.minByOrNull { it.startDate }
        return current to next
    }

    fun clientBlock(block: TrainingBlock, blockWorkouts: List<BlockWorkout>, today: LocalDate, done: BlockCompletion = BlockCompletion.EMPTY): ClientBlockDto {
        val week = calendar.currentWeek(block, today)
        return ClientBlockDto(
            id = block.id,
            name = block.name,
            startDate = block.startDate,
            endDate = block.endDate,
            weeks = block.weeks,
            status = calendar.status(block, today).name,
            currentWeek = week,
            weekOverview = calendar.weeks(block, today).map {
                WeekStatusDto(it.number, it.startDate, it.endDate, done.done(it.number), blockWorkouts.size, it.state.name, done.refs(it.number))
            },
            workouts = blockWorkouts.map {
                val log = week?.let { w -> done.log(w, it.workout.id) }
                WorkoutSummaryDto(
                    id = it.workout.id,
                    name = it.workout.name,
                    position = it.workout.position,
                    durationMinutes = it.workout.durationMinutes,
                    exerciseCount = it.exerciseCount,
                    supersetCount = it.supersetCount,
                    doneThisWeek = log != null,
                    completedOn = log?.logDate,
                    logId = log?.id,
                    loggedByCoach = log?.loggedByCoach ?: false,
                    hasFeedback = log != null && done.hasFeedback(log.id),
                )
            },
        )
    }
}
