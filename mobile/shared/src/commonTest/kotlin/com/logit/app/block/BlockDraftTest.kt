package com.logit.app.block

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

val squat = Exercise("e1", "Barbell back squat", ExerciseType.COMPOUND, "Barbell", "Quads, glutes", listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES))
val rdl = Exercise("e2", "Romanian deadlift", ExerciseType.COMPOUND, "Barbell", "Hamstrings, glutes", listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES))
val pullUp = Exercise("e3", "Pull-up", ExerciseType.CALISTHENICS, "Bodyweight", "Lats, biceps", listOf(MuscleGroup.BACK, MuscleGroup.BICEPS))
val chinUp = Exercise("e4", "Chin-up", ExerciseType.CALISTHENICS, "Bodyweight", "Lats, biceps", listOf(MuscleGroup.BACK, MuscleGroup.BICEPS))
val deadBug = Exercise("e5", "Dead bug", ExerciseType.CALISTHENICS, "Bodyweight", "Core", listOf(MuscleGroup.CORE))

val day: LocalDate = LocalDate(2026, 12, 14)

fun draftOf(vararg workouts: DraftWorkout, name: String = "Strength Foundations") =
    BlockDraft(id = "b1", clientId = "c1", mode = DraftMode.NEW, name = name, startDate = day, workouts = workouts.toList())

/** Draft operations of 004 (FR-014, FR-019, FR-021 – FR-023, FR-033 – FR-039; research R7, R10). */
class BlockDraftTest {

    @Test
    fun durationIsConvertedCopiedAndShownInTheWorkoutRow() {
        val w = BlockDraft.newWorkout("Full body").addExercise(squat).addExercise(rdl).linkWithNext(0).addExercise(pullUp)
        val draft = draftOf(w.copy(durationMinutes = 45), BlockDraft.newWorkout("Conditioning").addExercise(deadBug))
        val input = draft.toInput()
        assertEquals(listOf(45, null), input.workouts.map { it.durationMinutes })
        assertEquals(listOf(45, null), draft.copyAsNew("c1", day).workouts.map { it.durationMinutes })
        val block = Block(
            id = "b1", clientId = "c1", name = "A", startDate = day, endDate = day, weeks = 1, status = "UPCOMING",
            workouts = listOf(Workout("w1", "Full body", durationMinutes = 45)),
        )
        assertEquals(45, BlockDraft.fromBlock(block).workouts.single().durationMinutes)
        assertEquals("45 min · 3 exercises · 1 superset", BlockTexts.workoutCounts(draft.workouts[0]))
        assertEquals("1 exercise", BlockTexts.workoutCounts(draft.workouts[1]))
    }

    @Test
    fun addedExerciseHasDefaultsAndSummary() {
        val w = BlockDraft.newWorkout("Full body").addExercise(squat)
        val p = w.exercises.single().prescription
        assertEquals(Prescription(), p)
        assertEquals("3 × 10 reps", BlockTexts.summary(p))
        val deadlift = p.copy(amountMin = 1.0, amountMax = 3.0, rpeMin = 7, rpeMax = 9, weightKg = 180.0, weightMode = WeightMode.CAP, note = "Reset")
        assertEquals("3 × 1–3 reps · RPE 7–9 · Cap 180 kg · note", BlockTexts.summary(deadlift))
        assertEquals("3 × 45 s · RPE 8", BlockTexts.summary(Prescription(unit = AmountUnit.S, amountMin = 45.0, rpeMin = 8)))
        assertEquals("4 × 10 · RPE 7–8 · Goal 82.5 kg", BlockTexts.adjusted(Prescription(4, rpeMin = 7, rpeMax = 8, weightKg = 82.5)))
    }

    @Test
    fun linkingCreatesASupersetWithRoundsFromTheFirstExercise() {
        var w = BlockDraft.newWorkout("A").addExercise(squat).addExercise(rdl).addExercise(pullUp).addExercise(deadBug)
        w = w.updatePrescription(w.exercises[0].id) { it.copy(sets = 4) }
        w = w.linkWithNext(0)
        val superset = w.exercises[0].supersetId!!
        assertEquals(4, w.rounds[superset])
        assertEquals(4, w.exercises[1].prescription.sets)
        assertEquals(listOf("1a", "1b", "2", "3"), w.labels())
        w = w.linkWithNext(1) // the next exercise joins the superset
        assertEquals(superset, w.exercises[2].supersetId)
        assertEquals(4, w.exercises[2].prescription.sets)
        assertEquals(listOf("1a", "1b", "1c", "2"), w.labels())
        assertFalse(w.canLinkWithNext(0))
        assertTrue(w.canLinkWithNext(2))
        assertEquals(1, w.supersetCount)
    }

    @Test
    fun changingRoundsSetsEveryExerciseAndUnlinkKeepsValues() {
        var w = BlockDraft.newWorkout("A").addExercise(squat).addExercise(rdl).linkWithNext(0)
        val superset = w.exercises[0].supersetId!!
        w = w.setRounds(superset, 3)
        assertEquals(listOf(3, 3), w.exercises.map { it.prescription.sets })
        w = w.unlink(superset)
        assertEquals(listOf(null, null), w.exercises.map { it.supersetId })
        assertEquals(listOf(3, 3), w.exercises.map { it.prescription.sets })
        assertTrue(w.rounds.isEmpty())
        assertEquals(listOf("1", "2"), w.labels())
    }

    @Test
    fun replaceKeepsValuesAndSupersetDeleteDissolvesASupersetOfOne() {
        var w = BlockDraft.newWorkout("A").addExercise(squat).addExercise(pullUp).linkWithNext(0)
        w = w.updatePrescription(w.exercises[1].id) { it.copy(rpeMin = 8, note = "Slow") }
        val before = w.exercises[1]
        w = w.replaceExercise(before.id, chinUp)
        assertEquals(chinUp, w.exercises[1].exercise)
        assertEquals(before.prescription, w.exercises[1].prescription)
        assertEquals(before.supersetId, w.exercises[1].supersetId)
        assertNull(w.exercises[1].replaces) // only a copy remembers what was replaced
        w = w.deleteExercise(w.exercises[0].id)
        assertNull(w.exercises.single().supersetId)
        assertTrue(w.rounds.isEmpty())
    }

    @Test
    fun copyGetsNewIdsAContinuedNameAndTracksChanges() {
        val source = BlockDraft.newWorkout("Full body").addExercise(squat).addExercise(rdl).addExercise(pullUp).linkWithNext(0)
        val original = draftOf(source).copy(weeks = 6)
        val copy = original.copyAsNew("c1", day)
        assertEquals(DraftMode.COPY, copy.mode)
        assertEquals("Strength Foundations II", copy.name)
        assertEquals("Strength Foundations", copy.copiedFrom)
        assertEquals(6, copy.weeks)
        assertNotEquals(original.id, copy.id)
        val w = copy.workouts.single()
        assertNotEquals(source.id, w.id)
        assertTrue(w.exercises.none { e -> source.exercises.any { it.id == e.id } })
        assertEquals(w.exercises[0].supersetId, w.exercises[1].supersetId)
        assertTrue(w.exercises[0].supersetId!! in w.rounds)
        assertEquals(0, copy.changeCount)

        var changed = w.updatePrescription(w.exercises[0].id) { it.adjust(Adjustment.WEIGHT, 1).adjust(Adjustment.WEIGHT, 1) }
        assertEquals(5.0, changed.exercises[0].prescription.delta(changed.exercises[0].origin!!, Adjustment.WEIGHT))
        changed = changed.replaceExercise(changed.exercises[2].id, chinUp)
        assertEquals("Pull-up", changed.exercises[2].replaces)
        changed = changed.addExercise(deadBug, markAsNew = true)
        var adjusted = copy.replaceWorkout(changed)
        assertEquals(3, adjusted.changeCount)
        adjusted = adjusted.replaceWorkout(changed.deleteExercise(changed.exercises[1].id)).copy(removedFromCopy = 1)
        assertEquals(4, adjusted.changeCount)
        // The source block is untouched (FR-039).
        assertEquals(listOf(squat, rdl, pullUp), original.workouts.single().exercises.map { it.exercise })
    }

    @Test
    fun continuedNames() {
        assertEquals("Hypertrophy II", BlockDraft.continuedName("Hypertrophy"))
        assertEquals("Hypertrophy III", BlockDraft.continuedName("Hypertrophy II"))
        assertEquals("Base IV", BlockDraft.continuedName("Base III"))
        assertEquals("Block I II", BlockDraft.continuedName("Block I"))
    }

    @Test
    fun adjustmentSteps() {
        val p = Prescription(sets = 3, unit = AmountUnit.S, amountMin = 45.0, rpeMin = 7, rpeMax = 8, weightKg = 80.0)
        assertEquals(82.5, p.adjust(Adjustment.WEIGHT, 1).weightKg)
        assertEquals(Prescription().copy(weightKg = 2.5), Prescription().adjust(Adjustment.WEIGHT, 1))
        assertEquals(Prescription(), Prescription().adjust(Adjustment.WEIGHT, -1))
        assertEquals(8 to 9, p.adjust(Adjustment.RPE, 1).let { it.rpeMin to it.rpeMax })
        assertEquals(9 to 10, p.adjust(Adjustment.RPE, 1).adjust(Adjustment.RPE, 1).adjust(Adjustment.RPE, 1).let { it.rpeMin to it.rpeMax })
        assertEquals(4, p.adjust(Adjustment.SETS, 1).sets)
        assertEquals(50.0, p.adjust(Adjustment.AMOUNT, 1).amountMin)
        assertEquals(1.0, Prescription(amountMin = 1.0).adjust(Adjustment.AMOUNT, -1).amountMin)
    }

    @Test
    fun editDraftOfARunningBlockLocksTheStartDate() {
        val block = Block(
            id = "b1", clientId = "c1", name = "Base", startDate = LocalDate(2026, 11, 2), endDate = LocalDate(2026, 12, 13),
            weeks = 6, status = "CURRENT",
            workouts = listOf(Workout("w1", "Upper", exercises = listOf(PlannedExercise("p1", "e1", squat, sets = 4, unit = AmountUnit.REPS, amount = Amount(6.0))))),
            weekOverview = (1..6).map { WeekStatus(it, LocalDate(2026, 11, 2), LocalDate(2026, 11, 8), 0, 1, if (it == 3) "CURRENT" else if (it < 3) "PAST" else "UPCOMING") },
        )
        val draft = BlockDraft.fromBlock(block)
        assertTrue(draft.startLocked)
        assertEquals(3, draft.minWeeks)
        assertEquals(3, draft.withWeeks(1).weeks)
        assertEquals(block.startDate, draft.withStartDate(LocalDate(2026, 12, 1)).startDate)
        assertEquals(block.workouts.single().exercises.single().id, draft.toInput().workouts.single().exercises.single().id)
    }
}
