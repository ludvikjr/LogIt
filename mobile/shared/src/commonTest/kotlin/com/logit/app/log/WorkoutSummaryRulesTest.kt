package com.logit.app.log

import com.logit.app.block.Amount
import com.logit.app.block.AmountUnit
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

/** The workout summary (006 FR-021, research R8). */
class WorkoutSummaryRulesTest {
    private fun ex(name: String, unit: AmountUnit, planned: Int, sets: List<LoggedSet>, superset: String? = null, swappedFrom: String? = null) = LoggedExercise(
        id = name, supersetKey = superset, originalExerciseId = "o", originalExerciseName = swappedFrom ?: name, exerciseId = "e",
        exerciseName = name, swapped = swappedFrom != null, prescription = LogPrescription(planned, unit, Amount(6.0, if (unit == AmountUnit.REPS) 8.0 else null)), sets = sets,
    )

    private val log = WorkoutLog(
        id = "l1", clientId = "c", workoutId = "w", workoutName = "Full body strength", blockId = "b", date = LocalDate(2026, 11, 16),
        startedAt = Instant.parse("2026-11-16T08:00:00Z"), finishedAt = Instant.parse("2026-11-16T08:47:32Z"), durationSeconds = 2852,
        checkIn = CheckIn(7.5), week = WeekProgress(3, LocalDate(2026, 11, 16), LocalDate(2026, 11, 22), 3, 4),
        exercises = listOf(
            ex("Squat", AmountUnit.REPS, 2, listOf(LoggedSet(1, 6.0, 80.0), LoggedSet(2, 8.0, 80.0)), superset = "s", swappedFrom = "Back squat"),
            ex("Pull-up", AmountUnit.REPS, 2, listOf(LoggedSet(1, 8.0)), superset = "s"),
            ex("Deadlift", AmountUnit.REPS, 3, listOf(LoggedSet(1, 3.0, 170.0), LoggedSet(2, 1.0, 180.0), LoggedSet(3, 2.0, 175.0))),
            ex("Plank", AmountUnit.S, 3, listOf(LoggedSet(1, 45.0))),
            ex("Row", AmountUnit.REPS, 3, emptyList()),
        ),
    )

    @Test
    fun summaryValues() {
        val s = WorkoutSummaryRules.summary(log)
        assertEquals("47:32", s.duration)
        assertEquals("2,160 kg", s.volume) // 480 + 640 + 510 + 180 + 350
        assertEquals(7, s.setsDone)
        assertEquals(13, s.setsPlanned)
        assertEquals(2, s.exercisesDone)
        assertEquals(5, s.exercisesPlanned)
        assertEquals(listOf("1a", "1b", "2", "3", "4"), s.topSets.map { it.label })
        assertEquals(listOf("80 kg", "Bodyweight", "180 kg", "Done", "Skipped"), s.topSets.map { it.value })
        assertEquals("Back squat", s.topSets[0].swappedFrom)
        assertEquals("2 × 6–8", s.topSets[0].prescription)
        assertEquals("3 × 6 s", s.topSets[3].prescription)
    }

    @Test
    fun durationsAndThousands() {
        assertEquals("0:59", WorkoutSummaryRules.duration(59))
        assertEquals("1:05:12", WorkoutSummaryRules.duration(3912))
        assertEquals("7,045", WorkoutSummaryRules.thousands(7045))
        assertEquals("1,234,567", WorkoutSummaryRules.thousands(1234567))
        assertEquals("980", WorkoutSummaryRules.thousands(980))
    }
}
