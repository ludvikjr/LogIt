package com.logit.backend.block.domain

import com.logit.backend.auth.persistence.UserAccount
import com.logit.backend.block.api.AmountDto
import com.logit.backend.block.api.BlockDto
import com.logit.backend.block.api.BlockInput
import com.logit.backend.block.api.ExerciseDto
import com.logit.backend.block.api.PlannedExerciseDto
import com.logit.backend.block.api.PlannedExerciseInput
import com.logit.backend.block.api.RpeDto
import com.logit.backend.block.api.SupersetDto
import com.logit.backend.block.api.WeekStatusDto
import com.logit.backend.block.api.WeightDto
import com.logit.backend.block.api.WorkoutDto
import com.logit.backend.block.persistence.ExerciseRepository
import com.logit.backend.block.persistence.PlannedExercise
import com.logit.backend.block.persistence.PlannedExerciseRepository
import com.logit.backend.block.persistence.Superset
import com.logit.backend.block.persistence.SupersetRepository
import com.logit.backend.block.persistence.TrainingBlock
import com.logit.backend.block.persistence.TrainingBlockRepository
import com.logit.backend.block.persistence.Workout
import com.logit.backend.block.persistence.WorkoutRepository
import com.logit.backend.common.api.ApiException
import com.logit.backend.common.api.FieldError
import com.logit.backend.common.api.ProblemCode
import com.logit.backend.common.api.ValidationException
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import com.logit.backend.log.domain.CompletionService
import java.time.Clock
import java.util.UUID

/**
 * Creating, reading and changing blocks (UC02; research R5, R6). A block is always written as a
 * whole in one transaction after [BlockValidator] accepted it, so a failure leaves nothing behind.
 */
@Service
class BlockService(
    private val access: CoachClientAccess,
    private val blocks: TrainingBlockRepository,
    private val workouts: WorkoutRepository,
    private val supersets: SupersetRepository,
    private val plannedExercises: PlannedExerciseRepository,
    private val exercises: ExerciseRepository,
    private val validator: BlockValidator,
    private val calendar: BlockCalendar,
    private val clock: Clock,
    private val completion: CompletionService,
) {

    @Transactional
    fun create(coach: UserAccount, clientId: UUID, input: BlockInput): BlockDto {
        val client = access.client(coach, clientId)
        if (input.id != null && blocks.existsById(input.id)) throw ApiException(HttpStatus.CONFLICT, ProblemCode.BLOCK_EXISTS)
        val context = BlockValidationContext(
            today = calendar.today(),
            otherBlocks = blocks.findByClientIdOrderByStartDate(client.id),
            knownExerciseIds = knownExercises(input),
        )
        validator.validate(input, context).takeIf { it.isNotEmpty() }?.let { throw ValidationException(it) }

        val now = clock.instant()
        val block = TrainingBlock(input.id!!, client.id, coach.id, input.name!!.trim(), input.startDate!!, input.weeks!!, now, now)
        guardOverlap {
            blocks.insert(block)
            input.workouts.forEachIndexed { position, w ->
                workouts.insert(Workout(w.id!!, block.id, w.name!!.trim(), position, w.durationMinutes))
                w.supersets.forEach { supersets.insert(Superset(it.id!!, w.id, it.rounds!!)) }
                w.exercises.forEachIndexed { index, e -> plannedExercises.insert(newPlanned(e, w.id, index)) }
            }
            blocks.flush()
        }
        return dto(block)
    }

    @Transactional(readOnly = true)
    fun get(coach: UserAccount, blockId: UUID): BlockDto = dto(access.block(coach, blockId).first)

    @Transactional
    fun update(coach: UserAccount, blockId: UUID, input: BlockInput): BlockDto {
        val (block, client) = access.block(coach, blockId)
        val today = calendar.today()
        val status = calendar.status(block, today)
        if (status == BlockStatus.FINISHED) throw ApiException(HttpStatus.CONFLICT, ProblemCode.BLOCK_FINISHED)
        if (input.id != null && input.id != block.id) throw ValidationException(listOf(FieldError("id", ProblemCode.VALUE_OUT_OF_RANGE)))

        val storedWorkouts = workouts.findByBlockIdOrderByPosition(block.id)
        val workoutIds = storedWorkouts.map { it.id }.toSet()
        val storedSupersets = supersets.findByWorkoutIdIn(workoutIds).associateBy { it.id }
        val storedExercises = plannedExercises.findByWorkoutIdInOrderByPosition(workoutIds).associateBy { it.id }
        val context = BlockValidationContext(
            today = today,
            otherBlocks = blocks.findByClientIdOrderByStartDate(client.id).filter { it.id != block.id },
            knownExerciseIds = knownExercises(input),
            existing = ExistingBlock(block, status, calendar.currentWeek(block, today), workoutIds),
        )
        val errors = validator.validate(input, context).toMutableList()
        errors += ownershipErrors(input, storedSupersets, storedExercises)
        if (errors.isNotEmpty()) throw ValidationException(errors)

        // Rows that are no longer in the block go first; bulk deletes flush pending changes.
        val keptSupersets = input.workouts.flatMap { w -> w.supersets.map { it.id!! } }.toSet()
        val keptExercises = input.workouts.flatMap { w -> w.exercises.map { it.id!! } }.toSet()
        (storedExercises.keys - keptExercises).takeIf { it.isNotEmpty() }?.let(plannedExercises::deleteByIds)
        (storedSupersets.keys - keptSupersets).takeIf { it.isNotEmpty() }?.let(supersets::deleteByIds)

        guardOverlap {
            block.name = input.name!!.trim()
            block.startDate = input.startDate!!
            block.weeks = input.weeks!!
            block.updatedAt = clock.instant()
            val storedById = storedWorkouts.associateBy { it.id }
            input.workouts.forEachIndexed { position, w ->
                val workout = storedById[w.id]
                if (workout == null) {
                    workouts.insert(Workout(w.id!!, block.id, w.name!!.trim(), position, w.durationMinutes))
                } else {
                    workout.name = w.name!!.trim()
                    workout.position = position
                    workout.durationMinutes = w.durationMinutes
                }
                w.supersets.forEach { s ->
                    val stored = storedSupersets[s.id]
                    if (stored == null) supersets.insert(Superset(s.id!!, w.id!!, s.rounds!!)) else stored.rounds = s.rounds!!
                }
                w.exercises.forEachIndexed { index, e ->
                    val stored = storedExercises[e.id]
                    if (stored == null) plannedExercises.insert(newPlanned(e, w.id!!, index)) else apply(stored, e, index)
                }
            }
            blocks.flush()
        }
        return dto(block)
    }

    /** Existing supersets and planned exercises must stay in their workout (they cannot be moved). */
    private fun ownershipErrors(
        input: BlockInput,
        storedSupersets: Map<UUID, Superset>,
        storedExercises: Map<UUID, PlannedExercise>,
    ): List<FieldError> = buildList {
        input.workouts.forEachIndexed { w, workout ->
            workout.supersets.forEachIndexed { s, superset ->
                val stored = storedSupersets[superset.id]
                if (stored != null && stored.workoutId != workout.id) add(FieldError("workouts[$w].supersets[$s]", ProblemCode.SUPERSET_INVALID))
            }
            workout.exercises.forEachIndexed { e, exercise ->
                val stored = storedExercises[exercise.id]
                if (stored != null && stored.workoutId != workout.id) add(FieldError("workouts[$w].exercises[$e].id", ProblemCode.VALUE_OUT_OF_RANGE))
            }
        }
    }

    private fun knownExercises(input: BlockInput): Set<UUID> {
        val ids = input.workouts.flatMap { w -> w.exercises.mapNotNull { it.exerciseId } }.toSet()
        return if (ids.isEmpty()) emptySet() else exercises.findAllById(ids).map { it.id }.toSet()
    }

    private fun newPlanned(e: PlannedExerciseInput, workoutId: UUID, position: Int) = PlannedExercise(
        id = e.id!!, workoutId = workoutId, exerciseId = e.exerciseId!!, position = position, supersetId = e.supersetId,
        sets = e.sets!!, unit = e.unit!!, amountMin = e.amount!!.min!!, amountMax = e.amount.max,
        rpeMin = e.rpe?.min, rpeMax = e.rpe?.max, weightKg = e.weight?.kg, weightMode = e.weight?.mode,
        note = e.note?.trim()?.ifEmpty { null },
    )

    private fun apply(target: PlannedExercise, e: PlannedExerciseInput, position: Int) {
        target.exerciseId = e.exerciseId!!
        target.position = position
        target.supersetId = e.supersetId
        target.sets = e.sets!!
        target.unit = e.unit!!
        target.amountMin = e.amount!!.min!!
        target.amountMax = e.amount.max
        target.rpeMin = e.rpe?.min
        target.rpeMax = e.rpe?.max
        target.weightKg = e.weight?.kg
        target.weightMode = e.weight?.mode
        target.note = e.note?.trim()?.ifEmpty { null }
    }

    /** A concurrent save can still hit the database exclusion constraint (research R3). */
    private fun guardOverlap(write: () -> Unit) {
        try {
            write()
        } catch (e: DataIntegrityViolationException) {
            if (e.mostSpecificCause.message?.contains("ex_training_block_overlap") == true) {
                throw ValidationException(listOf(FieldError("startDate", ProblemCode.START_DATE_OVERLAP)))
            }
            throw e
        }
    }

    private fun dto(block: TrainingBlock): BlockDto {
        val blockWorkouts = workouts.findByBlockIdOrderByPosition(block.id)
        val ids = blockWorkouts.map { it.id }
        val blockSupersets = supersets.findByWorkoutIdIn(ids).groupBy { it.workoutId }
        val planned = plannedExercises.findByWorkoutIdInOrderByPosition(ids)
        val library = exercises.findAllById(planned.map { it.exerciseId }.toSet()).associateBy { it.id }
        val byWorkout = planned.groupBy { it.workoutId }
        val today = calendar.today()
        val done = completion.forBlocks(listOf(block.id)).getValue(block.id)
        return BlockDto(
            id = block.id,
            clientId = block.clientId,
            name = block.name,
            startDate = block.startDate,
            endDate = block.endDate,
            weeks = block.weeks,
            status = calendar.status(block, today).name,
            workouts = blockWorkouts.map { w ->
                WorkoutDto(
                    id = w.id,
                    name = w.name,
                    durationMinutes = w.durationMinutes,
                    supersets = blockSupersets[w.id].orEmpty().map { SupersetDto(it.id, it.rounds) },
                    exercises = byWorkout[w.id].orEmpty().map { p ->
                        PlannedExerciseDto(
                            id = p.id,
                            exerciseId = p.exerciseId,
                            exercise = ExerciseDto.from(library.getValue(p.exerciseId)),
                            supersetId = p.supersetId,
                            sets = p.sets,
                            unit = p.unit,
                            amount = AmountDto(p.amountMin.stripTrailingZeros(), p.amountMax?.stripTrailingZeros()),
                            rpe = p.rpeMin?.let { RpeDto(it, p.rpeMax) },
                            weight = p.weightKg?.let { WeightDto(it.stripTrailingZeros(), p.weightMode) },
                            note = p.note,
                        )
                    },
                )
            },
            weekOverview = calendar.weeks(block, today).map {
                WeekStatusDto(it.number, it.startDate, it.endDate, done.done(it.number), blockWorkouts.size, it.state.name, done.refs(it.number))
            },
        )
    }
}
