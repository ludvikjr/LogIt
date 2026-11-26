package com.logit.backend.block.domain

import com.logit.backend.block.api.AmountDto
import com.logit.backend.block.api.RpeDto
import com.logit.backend.block.api.SupersetInput
import com.logit.backend.block.api.WeightDto
import com.logit.backend.block.domain.BlockTestData.EXERCISE
import com.logit.backend.block.domain.BlockTestData.TODAY
import com.logit.backend.block.domain.BlockTestData.block
import com.logit.backend.block.domain.BlockTestData.exercise
import com.logit.backend.block.domain.BlockTestData.input
import com.logit.backend.block.domain.BlockTestData.workout
import com.logit.backend.block.persistence.AmountUnit
import com.logit.backend.block.persistence.WeightMode
import com.logit.backend.common.api.FieldError
import com.logit.backend.common.api.ProblemCode
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Block and superset validation (UC02 9a, 9b; spec FR-008 – FR-029; constitution VII). */
class BlockValidatorTest {
    private val validator = BlockValidator()
    private val context = BlockValidationContext(TODAY, emptyList(), setOf(EXERCISE))

    private fun codes(errors: List<FieldError>) = errors.map { "${it.field}:${it.code}" }

    @Test
    fun `workout duration is optional and between 5 and 300 minutes (005 FR-026)`() {
        for (ok in listOf(null, 5, 300)) {
            assertEquals(emptyList(), codes(validator.validate(input(workout(exercise()).copy(durationMinutes = ok)), context)), "$ok")
        }
        for (bad in listOf(4, 301)) {
            assertEquals(listOf("workouts[0].durationMinutes:VALUE_OUT_OF_RANGE"), codes(validator.validate(input(workout(exercise()).copy(durationMinutes = bad)), context)))
        }
    }

    @Test
    fun `a complete block is valid`() {
        assertEquals(emptyList(), validator.validate(input(workout(exercise())), context))
    }

    @Test
    fun `9a - a block without a name or a workout is refused`() {
        val errors = codes(validator.validate(input(name = "  "), context))
        assertTrue("name:${ProblemCode.BLOCK_NAME_REQUIRED}" in errors)
        assertTrue("workouts:${ProblemCode.BLOCK_WORKOUT_REQUIRED}" in errors)
    }

    @Test
    fun `a name longer than 100 characters is refused`() {
        assertEquals(listOf("name:${ProblemCode.NAME_TOO_LONG}"), codes(validator.validate(input(workout(exercise()), name = "x".repeat(101)), context)))
    }

    @Test
    fun `a workout needs a name and an exercise (FR-020)`() {
        val errors = codes(validator.validate(input(workout(name = "")), context))
        assertTrue("workouts[0].name:${ProblemCode.WORKOUT_NAME_REQUIRED}" in errors)
        assertTrue("workouts[0].exercises:${ProblemCode.WORKOUT_EXERCISE_REQUIRED}" in errors)
    }

    @Test
    fun `weeks must be 1 to 16`() {
        assertEquals(listOf("weeks:${ProblemCode.WEEKS_OUT_OF_RANGE}"), codes(validator.validate(input(workout(exercise()), weeks = 17), context)))
        assertEquals(listOf("weeks:${ProblemCode.WEEKS_OUT_OF_RANGE}"), codes(validator.validate(input(workout(exercise()), weeks = 0), context)))
    }

    @Test
    fun `a new block cannot start in the past or inside another block (FR-008)`() {
        assertEquals(
            listOf("startDate:${ProblemCode.START_DATE_IN_PAST}"),
            codes(validator.validate(input(workout(exercise()), start = TODAY.minusDays(1)), context)),
        )
        val other = block(TODAY.plusDays(14), weeks = 2)
        val overlapping = BlockValidationContext(TODAY, listOf(other), setOf(EXERCISE))
        assertEquals(listOf("startDate:${ProblemCode.START_DATE_OVERLAP}"), codes(validator.validate(input(workout(exercise()), weeks = 3), overlapping)))
        assertEquals(emptyList(), validator.validate(input(workout(exercise()), weeks = 2), overlapping))
    }

    @Test
    fun `exercise values outside the rules are refused`() {
        val bad = listOf(
            exercise(sets = 0),
            exercise(sets = 21),
            exercise(amount = "0"),
            exercise(amount = "7.5"),
            exercise(amount = "1.555", unit = AmountUnit.KM),
            exercise().copy(amount = AmountDto(BigDecimal("8"), BigDecimal("6"))),
            exercise().copy(rpe = RpeDto(11)),
            exercise().copy(rpe = RpeDto(8, 8)),
            exercise().copy(rpe = RpeDto(null, 8)),
            exercise().copy(weight = WeightDto(BigDecimal("80"), null)),
            exercise().copy(weight = WeightDto(BigDecimal("1000"), WeightMode.GOAL)),
            exercise().copy(weight = WeightDto(BigDecimal("80.25"), WeightMode.GOAL)),
            exercise().copy(note = "x".repeat(501)),
            exercise().copy(exerciseId = UUID.randomUUID()),
        )
        bad.forEachIndexed { i, e -> assertEquals(1, validator.validate(input(workout(e)), context).size, "case $i") }
        val minutes = exercise(amount = "1.5", unit = AmountUnit.MIN).copy(rpe = RpeDto(7, 8), weight = WeightDto(BigDecimal("80.5"), WeightMode.CAP))
        assertEquals(emptyList(), validator.validate(input(workout(minutes)), context))
    }

    @Test
    fun `9b - every superset exercise needs one set per round`() {
        val superset = UUID.randomUUID()
        val ok = workout(exercise(4, superset), exercise(4, superset), supersets = listOf(SupersetInput(superset, 4)))
        assertEquals(emptyList(), validator.validate(input(ok), context))
        val mismatch = workout(exercise(4, superset), exercise(3, superset), supersets = listOf(SupersetInput(superset, 4)))
        assertEquals(listOf("workouts[0].exercises[1].sets:${ProblemCode.SUPERSET_SETS_MISMATCH}"), codes(validator.validate(input(mismatch), context)))
    }

    @Test
    fun `a superset needs two adjacent exercises`() {
        val superset = UUID.randomUUID()
        val single = workout(exercise(3, superset), exercise(), supersets = listOf(SupersetInput(superset, 3)))
        assertEquals(listOf("workouts[0].supersets[0]:${ProblemCode.SUPERSET_INVALID}"), codes(validator.validate(input(single), context)))
        val gap = workout(exercise(3, superset), exercise(), exercise(3, superset), supersets = listOf(SupersetInput(superset, 3)))
        assertEquals(listOf("workouts[0].supersets[0]:${ProblemCode.SUPERSET_INVALID}"), codes(validator.validate(input(gap), context)))
        val rounds = workout(exercise(21, superset), exercise(21, superset), supersets = listOf(SupersetInput(superset, 21)))
        assertTrue("workouts[0].supersets[0].rounds:${ProblemCode.VALUE_OUT_OF_RANGE}" in codes(validator.validate(input(rounds), context)))
    }

    @Test
    fun `a current block keeps its start date and cannot end before the current week (FR-029)`() {
        val stored = block(TODAY.minusDays(14), weeks = 6)
        val existing = ExistingBlock(stored, BlockStatus.CURRENT, 3, emptySet())
        val ctx = BlockValidationContext(TODAY, emptyList(), setOf(EXERCISE), existing)
        assertEquals(emptyList(), validator.validate(input(workout(exercise()), start = stored.startDate, weeks = 3), ctx))
        assertEquals(listOf("weeks:${ProblemCode.WEEKS_BELOW_CURRENT}"), codes(validator.validate(input(workout(exercise()), start = stored.startDate, weeks = 2), ctx)))
        assertEquals(listOf("startDate:${ProblemCode.START_DATE_LOCKED}"), codes(validator.validate(input(workout(exercise()), start = TODAY, weeks = 6), ctx)))
    }

    @Test
    fun `an existing workout cannot be left out`() {
        val stored = block(TODAY.plusDays(7))
        val ctx = BlockValidationContext(TODAY, emptyList(), setOf(EXERCISE), ExistingBlock(stored, BlockStatus.UPCOMING, null, setOf(UUID.randomUUID())))
        assertTrue("workouts:${ProblemCode.WORKOUT_MISSING}" in codes(validator.validate(input(workout(exercise()), start = stored.startDate), ctx)))
    }
}
