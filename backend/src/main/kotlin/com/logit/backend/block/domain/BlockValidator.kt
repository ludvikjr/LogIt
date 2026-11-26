package com.logit.backend.block.domain

import com.logit.backend.block.api.BlockInput
import com.logit.backend.block.api.PlannedExerciseInput
import com.logit.backend.block.persistence.AmountUnit
import com.logit.backend.block.persistence.TrainingBlock
import com.logit.backend.common.api.FieldError
import com.logit.backend.common.api.ProblemCode
import org.springframework.stereotype.Component
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

/** What the validator needs to know besides the input itself. */
data class BlockValidationContext(
    val today: LocalDate,
    /** The client's other blocks (without the edited one). */
    val otherBlocks: List<TrainingBlock>,
    val knownExerciseIds: Set<UUID>,
    /** The stored block when editing (US3), with its status and current week. */
    val existing: ExistingBlock? = null,
)

data class ExistingBlock(val block: TrainingBlock, val status: BlockStatus, val currentWeek: Int?, val workoutIds: Set<UUID>)

/**
 * Rules of a block (spec FR-008, FR-009, FR-015 – FR-026, FR-029; data-model.md). Returns every
 * error at once with the field paths of contracts/blocks-api.yaml; an empty list means valid.
 */
@Component
class BlockValidator {

    fun validate(input: BlockInput, context: BlockValidationContext): List<FieldError> = buildList {
        fun err(field: String, code: String) = add(FieldError(field, code))

        // Block data (9a, FR-008, FR-009, FR-029)
        val name = input.name?.trim().orEmpty()
        when {
            name.isEmpty() -> err("name", ProblemCode.BLOCK_NAME_REQUIRED)
            name.length > NAME_MAX -> err("name", ProblemCode.NAME_TOO_LONG)
        }
        if (input.id == null) err("id", ProblemCode.VALUE_OUT_OF_RANGE)
        val weeks = input.weeks
        if (weeks == null || weeks !in WEEKS) err("weeks", ProblemCode.WEEKS_OUT_OF_RANGE)
        val start = input.startDate
        val existing = context.existing
        if (start == null) {
            err("startDate", ProblemCode.VALUE_OUT_OF_RANGE)
        } else {
            val startChanged = existing == null || existing.block.startDate != start
            if (existing != null && existing.status == BlockStatus.CURRENT && startChanged) {
                err("startDate", ProblemCode.START_DATE_LOCKED)
            } else if (startChanged && start < context.today) {
                err("startDate", ProblemCode.START_DATE_IN_PAST)
            }
            if (weeks != null && weeks in WEEKS) {
                val end = start.plusDays(weeks * 7L - 1)
                if (context.otherBlocks.any { it.startDate <= end && start <= it.endDate }) err("startDate", ProblemCode.START_DATE_OVERLAP)
            }
        }
        if (existing != null && existing.status == BlockStatus.CURRENT && weeks != null && existing.currentWeek != null && weeks < existing.currentWeek) {
            err("weeks", ProblemCode.WEEKS_BELOW_CURRENT)
        }

        // Workouts (9a, FR-020) – existing workouts cannot be removed (spec, Out of Scope)
        if (input.workouts.isEmpty()) err("workouts", ProblemCode.BLOCK_WORKOUT_REQUIRED)
        if (existing != null && !input.workouts.mapNotNull { it.id }.toSet().containsAll(existing.workoutIds)) {
            err("workouts", ProblemCode.WORKOUT_MISSING)
        }
        val allIds = mutableListOf<UUID?>()
        input.workouts.forEachIndexed { w, workout ->
            val path = "workouts[$w]"
            allIds += workout.id
            val workoutName = workout.name?.trim().orEmpty()
            when {
                workoutName.isEmpty() -> err("$path.name", ProblemCode.WORKOUT_NAME_REQUIRED)
                workoutName.length > NAME_MAX -> err("$path.name", ProblemCode.NAME_TOO_LONG)
            }
            if (workout.exercises.isEmpty()) err("$path.exercises", ProblemCode.WORKOUT_EXERCISE_REQUIRED)
            // Expected duration (005 FR-026)
            if (workout.durationMinutes != null && workout.durationMinutes !in DURATION) err("$path.durationMinutes", ProblemCode.VALUE_OUT_OF_RANGE)

            // Supersets (9b, FR-021, FR-022)
            val supersets = workout.supersets.associateBy { it.id }
            workout.supersets.forEachIndexed { s, superset ->
                allIds += superset.id
                if (superset.rounds == null || superset.rounds !in COUNT) err("$path.supersets[$s].rounds", ProblemCode.VALUE_OUT_OF_RANGE)
                val positions = workout.exercises.withIndex().filter { it.value.supersetId != null && it.value.supersetId == superset.id }.map { it.index }
                val adjacent = positions.size >= 2 && positions.last() - positions.first() == positions.size - 1
                if (superset.id == null || !adjacent) err("$path.supersets[$s]", ProblemCode.SUPERSET_INVALID)
            }

            workout.exercises.forEachIndexed { e, exercise ->
                allIds += exercise.id
                val exercisePath = "$path.exercises[$e]"
                validateExercise(exercise, exercisePath, context.knownExerciseIds) { f, c -> err(f, c) }
                val supersetId = exercise.supersetId
                if (supersetId != null) {
                    val superset = supersets[supersetId]
                    if (superset == null) {
                        err("$exercisePath.supersetId", ProblemCode.SUPERSET_INVALID)
                    } else if (superset.rounds != null && exercise.sets != null && exercise.sets != superset.rounds) {
                        err("$exercisePath.sets", ProblemCode.SUPERSET_SETS_MISMATCH)
                    }
                }
            }
        }
        if (allIds.any { it == null } || allIds.size != allIds.toSet().size) err("workouts", ProblemCode.VALUE_OUT_OF_RANGE)
    }

    /** Exercise id and value ranges of a prescription; also used for the copies in workout logs (006). */
    fun validateExercise(
        exercise: PlannedExerciseInput,
        path: String,
        knownExerciseIds: Set<UUID>,
        err: (String, String) -> Unit,
    ) {
        if (exercise.exerciseId == null || exercise.exerciseId !in knownExerciseIds) err("$path.exerciseId", ProblemCode.EXERCISE_UNKNOWN)
        if (exercise.sets == null || exercise.sets !in COUNT) err("$path.sets", ProblemCode.VALUE_OUT_OF_RANGE)
        val unit = exercise.unit
        val min = exercise.amount?.min
        val max = exercise.amount?.max
        val decimals = if (unit == AmountUnit.MIN || unit == AmountUnit.KM) 2 else 0
        fun validAmount(v: BigDecimal) = v > BigDecimal.ZERO && v <= AMOUNT_MAX && v.stripTrailingZeros().scale() <= decimals
        if (unit == null || min == null || !validAmount(min) || (max != null && (!validAmount(max) || max <= min))) {
            err("$path.amount", ProblemCode.VALUE_OUT_OF_RANGE)
        }
        exercise.rpe?.let { rpe ->
            val ok = rpe.min != null && rpe.min in RPE && (rpe.max == null || (rpe.max in RPE && rpe.max > rpe.min))
            if (!ok) err("$path.rpe", ProblemCode.VALUE_OUT_OF_RANGE)
        }
        exercise.weight?.let { weight ->
            val kg = weight.kg
            val ok = kg != null && weight.mode != null && kg >= BigDecimal.ZERO && kg <= WEIGHT_MAX && kg.stripTrailingZeros().scale() <= 1
            if (!ok) err("$path.weight", ProblemCode.VALUE_OUT_OF_RANGE)
        }
        if ((exercise.note?.length ?: 0) > NOTE_MAX) err("$path.note", ProblemCode.VALUE_OUT_OF_RANGE)
        if (exercise.id == null) err("$path.id", ProblemCode.VALUE_OUT_OF_RANGE)
    }

    companion object {
        const val NAME_MAX = 100
        const val NOTE_MAX = 500
        val WEEKS = 1..16
        val COUNT = 1..20
        val DURATION = 5..300
        val RPE = 1..10
        val AMOUNT_MAX = BigDecimal("99999.99")
        val WEIGHT_MAX = BigDecimal("999.9")
    }
}
