package com.logit.app.log

import com.logit.app.block.Amount
import com.logit.app.block.AmountUnit
import com.logit.app.block.Rpe
import com.logit.app.block.Weight
import com.logit.app.block.WeightMode
import com.logit.app.feedback.ChangeRequest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** The exercise results (013 FR-002 – FR-008, research R3). */
class ExerciseResultsRulesTest {
    private fun ex(
        unit: AmountUnit = AmountUnit.REPS,
        planned: Int = 3,
        sets: List<LoggedSet>,
        swappedFrom: String? = null,
        rpe: Rpe? = null,
        weight: Weight? = null,
        comment: String? = null,
        request: ChangeRequest? = null,
        actualRpe: Int? = null,
    ) = LoggedExercise(
        id = "x", originalExerciseId = "o", originalExerciseName = swappedFrom ?: "Barbell back squat", exerciseId = "e",
        exerciseName = if (swappedFrom != null) "Goblet squat" else "Barbell back squat", swapped = swappedFrom != null,
        prescription = LogPrescription(planned, unit, Amount(if (unit == AmountUnit.REPS) 6.0 else 45.0), rpe, weight, "Brace"),
        sets = sets, feedbackComment = comment, actualRpe = actualRpe, changeRequest = request,
    )

    private val log = WorkoutLog(
        id = "l1", clientId = "c", workoutId = "w", workoutName = "Full body strength", blockId = "b", date = LocalDate(2026, 11, 16),
        startedAt = Instant.parse("2026-11-16T08:00:00Z"), finishedAt = Instant.parse("2026-11-16T08:47:32Z"), durationSeconds = 2852,
        checkIn = CheckIn(), week = WeekProgress(3, LocalDate(2026, 11, 16), LocalDate(2026, 11, 22), 3, 4),
    )

    @Test
    fun planCaptionAndSets() {
        val e = ex(sets = listOf(LoggedSet(1, 6.0, 80.0), LoggedSet(2, 6.0, 82.5), LoggedSet(3, 5.0, 82.5)), rpe = Rpe(7, 8), weight = Weight(85.0, WeightMode.GOAL))
        assertEquals("Full body strength · Mon, Nov 16", ExerciseResultsRules.caption(log, e))
        assertEquals("3 × 6", ExerciseResultsRules.plan(e))
        assertEquals("Goal 85 kg", ExerciseResultsRules.weight(e))
        assertEquals("RPE 7–8", ExerciseResultsRules.rpe(e))
        assertEquals("Sets · 3 of 3", ExerciseResultsRules.setsTitle(e))
        assertEquals(
            listOf(ResultSetRow(1, "6 × 80 kg", false), ResultSetRow(2, "6 × 82.5 kg", true), ResultSetRow(3, "5 × 82.5 kg", false)),
            ExerciseResultsRules.sets(e),
        )
    }

    @Test
    fun missingAndExtraSets() {
        val missing = ex(planned = 4, sets = listOf(LoggedSet(1, 8.0, 24.0), LoggedSet(3, 7.0, 24.0)))
        assertEquals(listOf("8 × 24 kg", null, "7 × 24 kg", null), ExerciseResultsRules.sets(missing).map { it.value })
        assertEquals("Sets · 2 of 4", ExerciseResultsRules.setsTitle(missing))
        val extra = ex(planned = 2, sets = listOf(LoggedSet(1, 8.0, 24.0), LoggedSet(2, 8.0, 24.0), LoggedSet(3, 8.0, 24.0)))
        assertEquals(listOf(1, 2, 3), ExerciseResultsRules.sets(extra).map { it.number })
        val skipped = ex(planned = 2, sets = emptyList())
        assertEquals(listOf(null, null), ExerciseResultsRules.sets(skipped).map { it.value })
    }

    @Test
    fun topSetTiesTimedAndBodyweight() {
        // Ties on the weight: more reps wins; a full tie keeps the first set.
        val ties = ex(sets = listOf(LoggedSet(1, 6.0, 80.0), LoggedSet(2, 8.0, 80.0), LoggedSet(3, 8.0, 80.0)))
        assertEquals(listOf(false, true, false), ExerciseResultsRules.sets(ties).map { it.top })
        val timed = ex(unit = AmountUnit.S, sets = listOf(LoggedSet(1, 45.0), LoggedSet(2, 40.0)))
        assertEquals(listOf("45 s", "40 s", null), ExerciseResultsRules.sets(timed).map { it.value })
        assertTrue(ExerciseResultsRules.sets(timed).none { it.top })
        assertEquals("3 × 45 s", ExerciseResultsRules.plan(timed))
        val bodyweight = ex(sets = listOf(LoggedSet(1, 8.0), LoggedSet(2, 10.0)))
        assertEquals(listOf("8", "10", null), ExerciseResultsRules.sets(bodyweight).map { it.value })
        assertTrue(ExerciseResultsRules.sets(bodyweight).none { it.top })
    }

    @Test
    fun swappedAndFeedbackMarks() {
        val swapped = ex(sets = emptyList(), swappedFrom = "Barbell back squat")
        assertEquals("Swapped from Barbell back squat", ExerciseResultsRules.caption(log, swapped))
        assertNull(ExerciseResultsRules.weight(swapped))
        assertFalse(ExerciseResultsRules.hasFeedback(swapped))
        val request = ChangeRequest("p", "Leg press", "Knee", "PENDING")
        val withFeedback = ex(sets = emptyList(), comment = "Knee felt fine", request = request)
        assertTrue(ExerciseResultsRules.hasComment(withFeedback))
        assertTrue(ExerciseResultsRules.hasChangeRequest(withFeedback))
        assertTrue(ExerciseResultsRules.hasFeedback(ex(sets = emptyList(), actualRpe = 8)))
        assertFalse(ExerciseResultsRules.hasComment(ex(sets = emptyList(), comment = " ")))
    }
}

/** The saved log with the 013 fields (contracts/exercise-results-api.yaml). */
class ExerciseResultsParsingTest {
    @Test
    fun theLogCarriesTheChangeRequestAndTheCoachName() {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val log = json.decodeFromString<WorkoutLog>(
            """{"id":"l","clientId":"c","workoutId":"w","workoutName":"Full body","blockId":"b","date":"2026-11-16",
            "startedAt":"2026-11-16T08:00:00Z","finishedAt":"2026-11-16T09:00:00Z","durationSeconds":3600,"checkIn":{},
            "week":{"number":1,"startDate":"2026-11-16","endDate":"2026-11-22","done":1,"planned":3},"coachFirstName":"David",
            "exercises":[{"id":"x","originalExerciseId":"o","originalExerciseName":"Squat","exerciseId":"o","exerciseName":"Squat",
            "prescription":{"sets":3,"unit":"REPS","amount":{"min":6}},"sets":[],
            "changeRequest":{"proposedExerciseId":"p","proposedExerciseName":"Leg press","reason":"Knee","status":"PENDING","answeredAt":null}},
            {"id":"y","originalExerciseId":"o","originalExerciseName":"Row","exerciseId":"o","exerciseName":"Row",
            "prescription":{"sets":3,"unit":"REPS","amount":{"min":8}},"sets":[]}]}""",
        )
        assertEquals("David", log.coachFirstName)
        assertEquals("Leg press", log.exercises[0].changeRequest?.proposedExerciseName)
        assertFalse(log.exercises[0].changeRequest!!.answered)
        assertNull(log.exercises[1].changeRequest)
    }
}
