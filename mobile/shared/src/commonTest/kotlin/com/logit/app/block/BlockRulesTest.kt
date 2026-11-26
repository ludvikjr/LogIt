package com.logit.app.block

import com.logit.app.core.network.FieldError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Block and superset validation in the app (UC02 9a, 9b; FR-015 – FR-026; constitution VII). */
class BlockRulesTest {

    @Test
    fun aCompleteDraftIsValid() {
        assertTrue(BlockRules.validate(draftOf(BlockDraft.newWorkout("A").addExercise(squat))).isEmpty)
    }

    @Test
    fun missingNameAndWorkoutAreReported() {
        val errors = BlockRules.validate(draftOf(name = " "))
        assertEquals(BlockTexts.NAME_REQUIRED, errors.name)
        assertEquals(BlockTexts.WORKOUT_REQUIRED, errors.workouts)
    }

    @Test
    fun workoutDurationIsOptionalAndBetween5And300Minutes() {
        val w = BlockDraft.newWorkout("A").addExercise(squat)
        for (ok in listOf(null, 5, 300)) assertNull(BlockRules.validateWorkout(w.copy(durationMinutes = ok)))
        for (bad in listOf(4, 301)) assertEquals(BlockTexts.DURATION_OUT_OF_RANGE, BlockRules.validateWorkout(w.copy(durationMinutes = bad)))
        val draft = draftOf(w)
        val server = BlockRules.fromServer(draft, listOf(FieldError("workouts[0].durationMinutes", "VALUE_OUT_OF_RANGE")))
        assertEquals(BlockTexts.DURATION_OUT_OF_RANGE, server.workoutErrors[w.id])
    }

    @Test
    fun workoutNeedsANameAndAnExercise() {
        val empty = BlockDraft.newWorkout("")
        assertEquals(BlockTexts.WORKOUT_NAME_REQUIRED, BlockRules.validateWorkout(empty))
        assertEquals(BlockTexts.WORKOUT_EXERCISE_REQUIRED, BlockRules.validateWorkout(empty.copy(name = "A")))
    }

    @Test
    fun valueRanges() {
        val ok = Prescription()
        assertNull(BlockRules.valueError(ok))
        assertNotNull(BlockRules.valueError(ok.copy(sets = 0)))
        assertNotNull(BlockRules.valueError(ok.copy(sets = 21)))
        assertNotNull(BlockRules.valueError(ok.copy(amountMin = 7.5)))
        assertNull(BlockRules.valueError(ok.copy(unit = AmountUnit.KM, amountMin = 7.5)))
        assertNotNull(BlockRules.valueError(ok.copy(unit = AmountUnit.KM, amountMin = 7.555)))
        assertNotNull(BlockRules.valueError(ok.copy(amountMin = 8.0, amountMax = 6.0)))
        assertNotNull(BlockRules.valueError(ok.copy(rpeMin = 8, rpeMax = 8)))
        assertNotNull(BlockRules.valueError(ok.copy(rpeMin = 11)))
        assertNotNull(BlockRules.valueError(ok.copy(weightKg = 1000.0)))
        assertNotNull(BlockRules.valueError(ok.copy(weightKg = 80.25)))
        assertNotNull(BlockRules.valueError(ok.copy(note = "x".repeat(501))))
    }

    @Test
    fun supersetMismatchIsFoundOnTheExercise() {
        var w = BlockDraft.newWorkout("A").addExercise(squat).addExercise(pullUp).linkWithNext(0)
        w = w.updatePrescription(w.exercises[1].id) { it.copy(sets = 2) }
        val errors = BlockRules.validate(draftOf(w))
        assertEquals(BlockTexts.setsMismatch(3), errors.exerciseErrors[w.exercises[1].id])
        assertEquals(setOf(w.exercises[0].supersetId!!), errors.supersetMismatch)
    }

    @Test
    fun serverErrorsAreMappedOntoTheDraft() {
        var w = BlockDraft.newWorkout("A").addExercise(squat).addExercise(pullUp).linkWithNext(0)
        val draft = draftOf(w)
        val errors = BlockRules.fromServer(
            draft,
            listOf(
                FieldError("startDate", "START_DATE_OVERLAP"),
                FieldError("workouts[0].exercises[1].sets", "SUPERSET_SETS_MISMATCH"),
                FieldError("workouts[0].name", "WORKOUT_NAME_REQUIRED"),
            ),
        )
        assertEquals(BlockTexts.START_DATE_TAKEN, errors.startDate)
        assertEquals(BlockTexts.setsMismatch(3), errors.exerciseErrors[w.exercises[1].id])
        assertEquals(BlockTexts.WORKOUT_NAME_REQUIRED, errors.workoutErrors[w.id])
    }
}
