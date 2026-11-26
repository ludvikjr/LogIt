package com.logit.backend.log.domain

import com.logit.backend.block.api.AmountDto
import com.logit.backend.block.api.WeightDto
import com.logit.backend.block.domain.BlockTestData.EXERCISE
import com.logit.backend.block.domain.BlockTestData.TODAY
import com.logit.backend.block.domain.BlockTestData.block
import com.logit.backend.block.domain.BlockValidator
import com.logit.backend.block.persistence.AmountUnit
import com.logit.backend.block.persistence.WeightMode
import com.logit.backend.common.api.FieldError
import com.logit.backend.log.api.CheckInDto
import com.logit.backend.log.api.LoggedExerciseInput
import com.logit.backend.log.api.LoggedSetDto
import com.logit.backend.log.api.PrescriptionDto
import com.logit.backend.log.api.WorkoutLogInput
import com.logit.backend.log.persistence.WorkoutLog
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Allowed log dates, validation of logs and completion (006 FR-002, FR-003, FR-016, FR-018; constitution VII). */
class LogRulesTest {
    private val validator = LogValidator(BlockValidator())
    private val other: UUID = UUID.fromString("00000000-0000-0000-0000-0000000000aa")
    private val planned: UUID = UUID.randomUUID()

    private fun codes(errors: List<FieldError>) = errors.map { "${it.field}:${it.code}" }

    private fun exercise(sets: List<LoggedSetDto> = listOf(LoggedSetDto(1, BigDecimal(5), BigDecimal("80.5"))), swapped: Boolean = false, weight: WeightDto? = null) =
        LoggedExerciseInput(
            plannedExerciseId = planned, originalExerciseId = EXERCISE, exerciseId = if (swapped) other else EXERCISE,
            prescription = PrescriptionDto(3, AmountUnit.REPS, AmountDto(BigDecimal(5)), weight = weight), sets = sets,
        )

    private fun input(date: LocalDate = TODAY, vararg exercises: LoggedExerciseInput = arrayOf(exercise()), sleep: String? = "7.5", duration: Int = 3600, checkIn: Boolean = true) =
        WorkoutLogInput(
            UUID.randomUUID(), date, Instant.parse("2026-11-24T09:00:00Z"), Instant.parse("2026-11-24T10:00:00Z"), duration, false,
            CheckInDto(sleep?.let(::BigDecimal), "Knee", null).takeIf { checkIn }, exercises.toList(),
        )

    private fun context(b: com.logit.backend.block.persistence.TrainingBlock, today: LocalDate = TODAY) =
        LogValidationContext(today, b, setOf(planned), setOf(EXERCISE, other))

    @Test
    fun `allowed dates are the current week, and the previous week on the first day of a week`() {
        val b = block(TODAY.minusDays(9), weeks = 3) // week 2 started 2 days ago
        assertEquals(TODAY.minusDays(2)..TODAY, LogValidator.allowedDates(b, TODAY))
        val onWeekStart = TODAY.minusDays(2)
        assertEquals(TODAY.minusDays(9)..onWeekStart, LogValidator.allowedDates(b, onWeekStart))
        assertEquals(b.endDate.minusDays(6)..b.endDate, LogValidator.allowedDates(b, b.endDate.plusDays(1)))
        assertNull(LogValidator.allowedDates(b, b.endDate.plusDays(2)))
        assertNull(LogValidator.allowedDates(b, b.startDate.minusDays(1)))
        assertEquals(TODAY..TODAY, LogValidator.allowedDates(block(TODAY), TODAY))
        assertEquals(2, LogValidator.weekOf(b, TODAY))
    }

    @Test
    fun `a valid log passes and dates outside the window are refused`() {
        val b = block(TODAY.minusDays(9), weeks = 3)
        assertEquals(emptyList(), codes(validator.validate(input(), context(b))))
        assertEquals(listOf("date:LOG_DATE_INVALID"), codes(validator.validate(input(TODAY.minusDays(3)), context(b))))
        assertEquals(listOf("date:LOG_DATE_INVALID"), codes(validator.validate(input(TODAY.plusDays(1)), context(b))))
    }

    @Test
    fun `check-in, duration, sets and feedback are validated`() {
        val b = block(TODAY)
        assertEquals(listOf("checkIn.sleepHours:CHECK_IN_INVALID"), codes(validator.validate(input(sleep = "7.3"), context(b))))
        assertEquals(listOf("checkIn.sleepHours:CHECK_IN_INVALID"), codes(validator.validate(input(sleep = "24.5"), context(b))))
        // The check-in can be skipped: no sleep, or no check-in at all (FR-005).
        assertEquals(emptyList(), codes(validator.validate(input(sleep = null), context(b))))
        assertEquals(emptyList(), codes(validator.validate(input(checkIn = false), context(b))))
        assertEquals(listOf("durationSeconds:DURATION_INVALID"), codes(validator.validate(input(duration = 59), context(b))))
        assertEquals(
            listOf("exercises[0].sets[0].number:VALUE_OUT_OF_RANGE", "exercises[0].sets[1].amount:VALUE_OUT_OF_RANGE"),
            codes(validator.validate(input(TODAY, exercise(listOf(LoggedSetDto(4, BigDecimal(5)), LoggedSetDto(2, BigDecimal("5.5"))))), context(b))),
        )
        assertEquals(listOf("exercises:NO_SETS"), codes(validator.validate(input(TODAY, exercise(emptyList())), context(b))))
        val feedback = exercise().copy(actualRpe = 11, feedbackComment = "x".repeat(1001))
        assertEquals(
            listOf("exercises[0].feedbackComment:VALUE_OUT_OF_RANGE", "exercises[0].actualRpe:VALUE_OUT_OF_RANGE"),
            codes(validator.validate(input(TODAY, feedback), context(b))),
        )
    }

    @Test
    fun `a swapped exercise has no weight target and planned exercises belong to the workout`() {
        val b = block(TODAY)
        assertEquals(emptyList(), codes(validator.validate(input(TODAY, exercise(swapped = true)), context(b))))
        assertEquals(
            listOf("exercises[0].prescription.weight:VALUE_OUT_OF_RANGE"),
            codes(validator.validate(input(TODAY, exercise(swapped = true, weight = WeightDto(BigDecimal(80), WeightMode.GOAL))), context(b))),
        )
        val foreign = exercise().copy(plannedExerciseId = UUID.randomUUID())
        assertEquals(listOf("exercises[0].plannedExerciseId:EXERCISE_NOT_IN_WORKOUT"), codes(validator.validate(input(TODAY, foreign), context(b))))
    }

    @Test
    fun `completion counts logs per week and workouts left from a week on`() {
        val b = block(TODAY.minusDays(14), weeks = 4)
        val w1 = UUID.randomUUID()
        val w2 = UUID.randomUUID()
        fun log(workout: UUID, week: Int, coach: Boolean = false) = WorkoutLog(
            UUID.randomUUID(), b.clientId, b.id, workout, week, b.startDate.plusDays(7L * (week - 1)), Instant.EPOCH, Instant.EPOCH, 60, false,
            b.clientId, coach, BigDecimal(7), null, null, Instant.EPOCH,
        )
        val c = BlockCompletion(listOf(log(w1, 1), log(w2, 1), log(w1, 3, coach = true)))
        assertEquals(2, c.done(1))
        assertEquals(0, c.done(2))
        assertEquals(1, c.done(3))
        assertEquals(w1, c.log(3, w1)?.workoutId)
        assertNull(c.log(3, w2))
        assertEquals(1, c.doneFrom(3))
        assertEquals(3, c.doneFrom(1))
        assertEquals(listOf(true), c.refs(3).map { it.loggedByCoach })
        assertEquals(0, BlockCompletion.EMPTY.done(1))
    }
}
