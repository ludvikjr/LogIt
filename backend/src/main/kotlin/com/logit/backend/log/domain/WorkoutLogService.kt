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
import com.logit.backend.log.api.ActivityItemDto
import com.logit.backend.log.api.CheckInDto
import com.logit.backend.log.api.LoggedExerciseDto
import com.logit.backend.log.api.LoggedSetDto
import com.logit.backend.log.api.PrescriptionDto
import com.logit.backend.log.api.WeekProgressDto
import com.logit.backend.log.api.WorkoutLogDto
import com.logit.backend.log.api.WorkoutLogInput
import com.logit.backend.log.persistence.LoggedSet
import com.logit.backend.log.persistence.WorkoutLog
import com.logit.backend.log.persistence.WorkoutLogExercise
import com.logit.backend.log.persistence.WorkoutLogExerciseRepository
import com.logit.backend.log.persistence.WorkoutLogRepository
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.util.UUID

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
    private val users: UserAccountRepository,
    private val completion: CompletionService,
    private val validator: LogValidator,
    private val access: CoachClientAccess,
    private val calendar: BlockCalendar,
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
        return dto(log)
    }

    @Transactional(readOnly = true)
    fun getForCoach(coach: UserAccount, logId: UUID): WorkoutLogDto {
        val log = logs.findByIdOrNull(logId) ?: throw notFound()
        access.client(coach, log.clientId)
        return dto(log)
    }

    /** The caller's latest logged workouts (FR-024, research R10). */
    @Transactional(readOnly = true)
    fun activity(user: UserAccount): List<ActivityItemDto> {
        val latest = logs.findTop5ByClientIdOrderByLogDateDescCreatedAtDesc(user.id)
        if (latest.isEmpty()) return emptyList()
        val names = workouts.findAllById(latest.map { it.workoutId }.toSet()).associate { it.id to it.name }
        val performed = logExercises.performedCounts(latest.map { it.id }).associate { (it[0] as UUID) to (it[1] as Number).toInt() }
        val people = users.findAllById(latest.map { it.loggedBy }.toSet()).associate { it.id to it.firstName }
        return latest.map {
            ActivityItemDto(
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
    }

    private fun save(caller: UserAccount, clientId: UUID, block: TrainingBlock, workout: Workout, input: WorkoutLogInput, byCoach: Boolean): SavedLog {
        input.id?.let { id ->
            logs.findByIdOrNull(id)?.let { existing ->
                if (existing.clientId == clientId && existing.workoutId == workout.id) return SavedLog(dto(existing), created = false)
                throw ApiException(HttpStatus.CONFLICT, ProblemCode.WORKOUT_ALREADY_LOGGED)
            }
        }
        val planned = plannedExercises.findByWorkoutIdInOrderByPosition(listOf(workout.id)).map { it.id }.toSet()
        val referenced = input.exercises.flatMap { listOfNotNull(it.exerciseId, it.originalExerciseId) }.toSet()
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
        )
        try {
            logs.insert(log)
            input.exercises.forEachIndexed { position, e ->
                val p = e.prescription!!
                val performed = e.exerciseId ?: e.originalExerciseId!!
                logExercises.insert(
                    WorkoutLogExercise(
                        id = UUID.randomUUID(), logId = log.id, position = position, plannedExerciseId = e.plannedExerciseId,
                        supersetKey = e.supersetKey, supersetRounds = e.supersetRounds, originalExerciseId = e.originalExerciseId!!,
                        exerciseId = performed, swapped = performed != e.originalExerciseId, sets = p.sets!!, unit = p.unit!!,
                        amountMin = p.amount!!.min!!, amountMax = p.amount.max, rpeMin = p.rpe?.min, rpeMax = p.rpe?.max,
                        weightKg = p.weight?.kg, weightMode = p.weight?.mode, note = p.note?.trim()?.ifEmpty { null },
                        feedbackComment = e.feedbackComment?.trim()?.ifEmpty { null }, actualRpe = e.actualRpe,
                        loggedSets = e.sets.sortedBy { it.number }.map { LoggedSet(it.number!!, it.amount!!, it.weightKg) }.toMutableList(),
                    ),
                )
            }
            logs.flush()
        } catch (ex: DataIntegrityViolationException) {
            if (ex.mostSpecificCause.message?.contains("uq_workout_log_week") == true) throw ApiException(HttpStatus.CONFLICT, ProblemCode.WORKOUT_ALREADY_LOGGED)
            throw ex
        }
        return SavedLog(dto(log), created = true)
    }

    private fun workoutOf(workoutId: UUID): Pair<Workout, TrainingBlock> {
        val workout = workouts.findByIdOrNull(workoutId) ?: throw notFound()
        val block = blocks.findByIdOrNull(workout.blockId) ?: throw notFound()
        return workout to block
    }

    private fun dto(log: WorkoutLog): WorkoutLogDto {
        val block = blocks.findByIdOrNull(log.blockId)!!
        val items = logExercises.findByLogIdOrderByPosition(log.id)
        val names = exercises.findAllById(items.flatMap { listOf(it.exerciseId, it.originalExerciseId) }.toSet()).associate { it.id to it.name }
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
                )
            },
            week = WeekProgressDto(
                number = log.weekNumber,
                startDate = weekStart,
                endDate = weekStart.plusDays(6),
                done = completion.forBlocks(listOf(block.id)).getValue(block.id).done(log.weekNumber),
                planned = planned,
            ),
        )
    }

    private fun notFound() = ApiException(HttpStatus.NOT_FOUND, ProblemCode.NOT_FOUND)
}
