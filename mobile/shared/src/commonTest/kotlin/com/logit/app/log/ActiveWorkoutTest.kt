package com.logit.app.log

import com.logit.app.block.Exercise
import com.logit.app.block.ExerciseType
import com.logit.app.core.storage.InMemoryTextStore
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/** The workout in progress (006 FR-011 – FR-018, FR-029; research R4 – R6). */
class ActiveWorkoutTest {

    @Test
    fun startsFromThePreviewWithSupersetsCollapsedAndEmptySets() {
        val w = activeWorkout()
        assertEquals(listOf("1a", "1b", "2", "3"), w.labels)
        assertEquals(listOf(false, false, true, true), w.exercises.map { it.expanded })
        assertEquals(listOf(4, 4, 3, 3), w.exercises.map { it.sets.size })
        assertTrue(w.exercises.all { e -> e.sets.none { it.filled } })
        assertEquals(LocalDate(2026, 11, 11), w.minDate) // week 2 starts on Wed Nov 11
        assertEquals(logToday, w.maxDate)
        assertEquals(4, w.exercises[0].supersetRounds)
    }

    @Test
    fun allowedDatesIncludeThePreviousWeekOnlyOnTheFirstDayOfAWeek() {
        val start = LocalDate(2026, 11, 4)
        assertEquals(LocalDate(2026, 11, 11)..LocalDate(2026, 11, 13), allowedLogDates(start, 4, LocalDate(2026, 11, 13)))
        assertEquals(LocalDate(2026, 11, 4)..LocalDate(2026, 11, 11), allowedLogDates(start, 4, LocalDate(2026, 11, 11)))
        assertEquals(LocalDate(2026, 11, 25)..LocalDate(2026, 12, 1), allowedLogDates(start, 4, LocalDate(2026, 12, 2)))
        assertNull(allowedLogDates(start, 4, LocalDate(2026, 12, 3)))
    }

    @Test
    fun fillRemainingCopiesTheFirstSetIntoEmptySets() {
        var w = activeWorkout()
        assertFalse(w.exercise("p3").canFillRemaining)
        w = w.setAmount("p3", 0, "3").setWeight("p3", 0, "170").setAmount("p3", 2, "1")
        assertTrue(w.exercise("p3").canFillRemaining)
        w = w.fillRemaining("p3")
        assertEquals(listOf("3", "3", "1"), w.exercise("p3").sets.map { it.amount })
        assertEquals(listOf("170", "170", ""), w.exercise("p3").sets.map { it.weight })
        assertTrue(w.exercise("p3").completed)
        assertFalse(w.exercise("p3").canFillRemaining)
    }

    @Test
    fun emptySetsAreSkippedAndAWeightIsOptional() {
        val w = activeWorkout().setAmount("p4", 0, "45").setAmount("p1", 0, "6").setWeight("p1", 0, "80")
        val input = w.start(CheckIn(7.5), logToday, startInstant).toInput(startInstant + 47.minutes)
        assertEquals(listOf(1, 0, 0, 1), input.exercises.map { it.sets.size })
        assertNull(input.exercises[3].sets.single().weightKg)
        assertEquals(80.0, input.exercises[0].sets.single().weightKg)
        assertEquals(47 * 60, input.durationSeconds)
        assertFalse(input.durationManual)
    }

    @Test
    fun valuesAreNumbersAndTheTimeCanBeEnteredByHand() {
        assertEquals("82.5", ActiveWorkout.numeric("82,5"))
        assertEquals("82.55", ActiveWorkout.numeric("8a2.5.5"))
        var w = activeWorkout().start(CheckIn(7.5), logToday, startInstant)
        assertEquals(600, w.elapsedSeconds(startInstant + 10.minutes))
        w = w.withManualDuration(52 * 60)
        assertEquals(52 * 60, w.elapsedSeconds(startInstant + 3.minutes))
        assertTrue(w.toInput(startInstant + 3.minutes).durationManual)
        assertEquals(60, activeWorkout().start(CheckIn(7.5), logToday, startInstant).toInput(startInstant).durationSeconds)
    }

    @Test
    fun aSwapKeepsThePlaceAndValuesButNotTheWeightTarget() {
        val front = Exercise("e-front", "Front squat", ExerciseType.COMPOUND, "Barbell", "Quads")
        var w = activeWorkout().setAmount("p1", 0, "6")
        w = w.swap("p1", front)
        val e = w.exercise("p1")
        assertEquals("Front squat", e.exerciseName)
        assertTrue(e.swapped)
        assertNull(e.prescription.weight)
        assertEquals(4, e.prescription.sets)
        assertEquals("s1", e.supersetKey)
        assertEquals(0, e.filledCount)
        assertEquals("1a", w.labels[0])
    }

    @Test
    fun swappingBackRestoresTheOriginalExerciseWithItsWeightTarget() {
        val original = activeWorkout().exercise("p1")
        assertNotNull(original.prescription.weight)
        val front = Exercise("e-front", "Front squat", ExerciseType.COMPOUND, "Barbell", "Quads")
        val back = Exercise(original.originalExerciseId, original.originalName, ExerciseType.COMPOUND, "Barbell", "Quads")
        val e = activeWorkout().swap("p1", front).swap("p1", back).exercise("p1")
        assertFalse(e.swapped)
        assertEquals(original.originalName, e.exerciseName)
        assertEquals(original.prescription, e.prescription)
    }

    @Test
    fun feedbackAndActualRpeBands() {
        val w = activeWorkout().feedback("p1", "Grind", 8)
        assertTrue(w.exercise("p1").hasFeedback)
        assertEquals(listOf("Easy", "Moderate", "Hard", "Very hard"), listOf(3, 6, 8, 9).map(::rpeBand))
        assertEquals(7.5, parseSleep("7,5"))
        assertNull(parseSleep("7.3"))
        assertNull(parseSleep("25"))
    }

    @Test
    fun theStoreKeepsTheWorkoutOfTheUserOnly() {
        val text = InMemoryTextStore()
        val store = ActiveWorkoutStore(text)
        val w = activeWorkout().start(CheckIn(7.5, "Knee"), logToday, startInstant).setAmount("p3", 0, "3")
        store.save(w)
        assertEquals(w, store.load("u1"))
        assertNull(store.load("someone else"))
        text.text = "not json"
        assertNull(store.load("u1"))
        assertNull(text.text)
    }
}
