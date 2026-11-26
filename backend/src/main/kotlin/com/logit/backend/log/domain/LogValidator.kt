package com.logit.backend.log.domain

import com.logit.backend.block.api.PlannedExerciseInput
import com.logit.backend.block.domain.BlockValidator
import com.logit.backend.block.persistence.AmountUnit
import com.logit.backend.block.persistence.TrainingBlock
import com.logit.backend.common.api.FieldError
import com.logit.backend.common.api.ProblemCode
import com.logit.backend.log.api.WorkoutLogInput
import org.springframework.stereotype.Component
import java.math.BigDecimal
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

/** What a log is validated against: today, its block, the workout's planned exercises and the library. */
data class LogValidationContext(
    val today: LocalDate,
    val block: TrainingBlock,
    val plannedExerciseIds: Set<UUID>,
    val knownExerciseIds: Set<UUID>,
)

/**
 * Validation of a workout log (006 research R2, R3; contract ValidationFailed). Prescription copies
 * are checked with the ranges of `004` ([BlockValidator.validateExercise]).
 */
@Component
class LogValidator(private val blockValidator: BlockValidator) {

    fun validate(input: WorkoutLogInput, context: LogValidationContext): List<FieldError> = buildList {
        fun err(field: String, code: String) = add(FieldError(field, code))
        if (input.id == null) err("id", ProblemCode.VALUE_OUT_OF_RANGE)

        val date = input.date
        val allowed = allowedDates(context.block, context.today)
        if (date == null || allowed == null || date !in allowed) err("date", ProblemCode.LOG_DATE_INVALID)

        val checkIn = input.checkIn
        val sleep = checkIn?.sleepHours
        // Every check-in answer is optional, the check-in can be skipped (006 FR-005).
        val sleepOk = sleep == null || sleep >= BigDecimal.ZERO && sleep <= SLEEP_MAX &&
            sleep.multiply(BigDecimal(2)).stripTrailingZeros().scale() <= 0
        if (!sleepOk) err("checkIn.sleepHours", ProblemCode.CHECK_IN_INVALID)
        if ((checkIn?.pain?.length ?: 0) > TEXT_MAX) err("checkIn.pain", ProblemCode.CHECK_IN_INVALID)
        if ((checkIn?.otherFactors?.length ?: 0) > TEXT_MAX) err("checkIn.otherFactors", ProblemCode.CHECK_IN_INVALID)

        val started = input.startedAt
        val finished = input.finishedAt
        val duration = input.durationSeconds
        if (started == null || finished == null || finished < started || duration == null || duration !in DURATION || input.durationManual == null) {
            err("durationSeconds", ProblemCode.DURATION_INVALID)
        }

        if (input.exercises.isEmpty()) err("exercises", ProblemCode.VALUE_OUT_OF_RANGE)
        input.exercises.forEachIndexed { i, e ->
            val path = "exercises[$i]"
            if (e.plannedExerciseId != null && e.plannedExerciseId !in context.plannedExerciseIds) err("$path.plannedExerciseId", ProblemCode.EXERCISE_NOT_IN_WORKOUT)
            if (e.originalExerciseId == null || e.originalExerciseId !in context.knownExerciseIds) err("$path.originalExerciseId", ProblemCode.EXERCISE_UNKNOWN)
            if ((e.supersetKey == null) != (e.supersetRounds == null) || (e.supersetRounds != null && e.supersetRounds !in COUNT)) {
                err("$path.supersetRounds", ProblemCode.VALUE_OUT_OF_RANGE)
            }
            val p = e.prescription
            if (p == null) {
                err("$path.prescription", ProblemCode.VALUE_OUT_OF_RANGE)
            } else {
                val asPlanned = PlannedExerciseInput(UUID(0, 0), e.exerciseId, null, p.sets, p.unit, p.amount, p.rpe, p.weight, p.note)
                blockValidator.validateExercise(asPlanned, path, context.knownExerciseIds) { f, c ->
                    err(if (f == "$path.exerciseId") f else f.replace(path, "$path.prescription"), c)
                }
                val swapped = e.exerciseId != null && e.exerciseId != e.originalExerciseId
                if (swapped && p.weight != null) err("$path.prescription.weight", ProblemCode.VALUE_OUT_OF_RANGE)
            }
            val numbers = e.sets.map { it.number }
            if (numbers.size != numbers.toSet().size) err("$path.sets", ProblemCode.VALUE_OUT_OF_RANGE)
            e.sets.forEachIndexed { s, set ->
                val setPath = "$path.sets[$s]"
                if (set.number == null || set.number < 1 || (p?.sets != null && set.number > p.sets)) err("$setPath.number", ProblemCode.VALUE_OUT_OF_RANGE)
                val amount = set.amount
                val decimals = if (p?.unit == AmountUnit.MIN || p?.unit == AmountUnit.KM) 2 else 0
                if (amount == null || amount <= BigDecimal.ZERO || amount > AMOUNT_MAX || amount.stripTrailingZeros().scale() > decimals) {
                    err("$setPath.amount", ProblemCode.VALUE_OUT_OF_RANGE)
                }
                val kg = set.weightKg
                if (kg != null && (kg < BigDecimal.ZERO || kg > WEIGHT_MAX || kg.stripTrailingZeros().scale() > 1)) err("$setPath.weightKg", ProblemCode.VALUE_OUT_OF_RANGE)
            }
            if ((e.feedbackComment?.length ?: 0) > COMMENT_MAX) err("$path.feedbackComment", ProblemCode.VALUE_OUT_OF_RANGE)
            if (e.actualRpe != null && e.actualRpe !in RPE) err("$path.actualRpe", ProblemCode.VALUE_OUT_OF_RANGE)
            e.changeRequest?.let { r ->
                // 007 FR-035: only for an exercise of the plan that was not swapped (006 FR-033).
                val requestPath = "$path.changeRequest"
                val swapped = e.exerciseId != null && e.exerciseId != e.originalExerciseId
                if (e.plannedExerciseId == null || swapped) err(requestPath, ProblemCode.REQUEST_NOT_ALLOWED)
                if (r.proposedExerciseId == null || r.proposedExerciseId !in context.knownExerciseIds) err("$requestPath.proposedExerciseId", ProblemCode.EXERCISE_UNKNOWN)
                else if (r.proposedExerciseId == e.originalExerciseId) err("$requestPath.proposedExerciseId", ProblemCode.SAME_EXERCISE)
                val reason = r.reason?.trim().orEmpty()
                if (reason.isEmpty() || reason.length > TEXT_MAX) err("$requestPath.reason", ProblemCode.VALUE_OUT_OF_RANGE)
            }
        }
        if (input.exercises.none { it.sets.isNotEmpty() }) err("exercises", ProblemCode.NO_SETS)
    }

    companion object {
        val SLEEP_MAX = BigDecimal(24)
        const val TEXT_MAX = 500
        const val COMMENT_MAX = 1000
        val DURATION = 60..43_200
        val COUNT = 1..20
        val RPE = 1..10
        val AMOUNT_MAX = BigDecimal("99999.99")
        val WEIGHT_MAX = BigDecimal("999.9")

        /**
         * Days a log can have (006 FR-003): from the start of the current block week to today; on the
         * first day of a week (including the day after the block's last day) also the previous week.
         * Null when no day is allowed.
         */
        fun allowedDates(block: TrainingBlock, today: LocalDate): ClosedRange<LocalDate>? {
            if (today < block.startDate || today > block.endDate.plusDays(1)) return null
            val daysFromStart = ChronoUnit.DAYS.between(block.startDate, today)
            val weekStart = block.startDate.plusDays(daysFromStart / 7 * 7)
            val from = if (today == weekStart && today > block.startDate) weekStart.minusDays(7) else weekStart
            val to = minOf(today, block.endDate)
            return if (from > to) null else from..to
        }

        /** Week number of [date] in [block] (`004` research R4). */
        fun weekOf(block: TrainingBlock, date: LocalDate): Int = (ChronoUnit.DAYS.between(block.startDate, date) / 7).toInt() + 1
    }
}
