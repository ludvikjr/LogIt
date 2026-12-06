package com.logit.app.block

import com.logit.app.core.network.ApiResult
import com.logit.app.core.network.FieldError
import com.logit.app.testing.FakeBlockApi
import com.logit.app.testing.MainDispatcherTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The block flow view model (004 US1, US3, US4, US5; FR-026, FR-027, FR-032, FR-032a; 012 FR-007). */
class BlockEditorViewModelTest : MainDispatcherTest() {
    private val today = LocalDate(2026, 11, 26)
    private val api = FakeBlockApi().apply { exercisesResult = ApiResult.Success(listOf(squat, rdl, pullUp, chinUp, deadBug)) }

    private fun vm(blockId: String? = null, copy: Boolean = false) =
        BlockEditorViewModel(api, ExerciseLibrary(api), "c1", blockId, copy, today = { today })

    @Test
    fun newBlockStartsOnTheSuggestedDateWithFourWeeks() {
        val vm = vm()
        val draft = vm.state.value.draft!!
        assertEquals(DraftMode.NEW, draft.mode)
        assertEquals(LocalDate(2026, 12, 14), draft.startDate)
        assertEquals(4, draft.weeks)
        assertEquals("Ludvik", vm.state.value.clientName)
        assertEquals(5, vm.state.value.library?.size)
        assertFalse(vm.hasUnsavedChanges)
    }

    @Test
    fun anIncompleteBlockIsNotSentAndErrorsFollowTheChanges() {
        val vm = vm()
        vm.save()
        assertEquals(BlockTexts.NAME_REQUIRED, vm.state.value.errors.name)
        assertEquals(BlockTexts.WORKOUT_REQUIRED, vm.state.value.errors.workouts)
        assertTrue(api.calls.none { it.startsWith("create") })
        vm.onName("Strength Foundations")
        assertNull(vm.state.value.errors.name)
    }

    @Test
    fun workoutIsConfirmedOnlyWithANameAndAnExercise() {
        val vm = vm()
        vm.newWorkout()
        assertFalse(vm.confirmWorkout())
        assertEquals(BlockTexts.WORKOUT_NAME_REQUIRED, vm.state.value.workoutError)
        vm.onWorkoutName("Full body")
        vm.openPicker(PickerTarget.Editor)
        vm.onSearch("dead")
        assertEquals(listOf(deadBug, rdl), vm.pickerResults()) // sorted by name
        vm.pick(rdl)
        assertTrue(vm.confirmWorkout())
        assertNull(vm.state.value.workout)
        assertEquals("Full body", vm.state.value.draft!!.workouts.single().name)
        assertTrue(vm.hasUnsavedChanges)
    }

    @Test
    fun workoutDurationAcceptsOnlyWholeMinutesInRange() {
        val vm = vm()
        vm.newWorkout(); vm.onWorkoutName("Full body"); vm.openPicker(PickerTarget.Editor); vm.pick(squat)
        vm.onWorkoutDuration("4.5")
        assertEquals(45, vm.state.value.workout!!.durationMinutes) // only digits are kept
        vm.onWorkoutDuration("3")
        assertFalse(vm.confirmWorkout())
        assertEquals(BlockTexts.DURATION_OUT_OF_RANGE, vm.state.value.workoutError)
        vm.onWorkoutDuration("")
        assertNull(vm.state.value.workout!!.durationMinutes)
        vm.onWorkoutDuration("50")
        assertTrue(vm.confirmWorkout())
        assertEquals(50, vm.state.value.draft!!.workouts.single().durationMinutes)
    }

    @Test
    fun aValidBlockIsSavedAndAFailedSaveKeepsEverything() {
        val vm = vm()
        vm.onName("Strength Foundations")
        vm.newWorkout(); vm.onWorkoutName("Full body"); vm.openPicker(PickerTarget.Editor); vm.pick(squat); vm.confirmWorkout()
        api.saveResult = ApiResult.NetworkError
        vm.save()
        assertTrue(vm.state.value.saveFailed)
        assertFalse(vm.state.value.saved)
        assertEquals("Strength Foundations", vm.state.value.draft!!.name)
        api.saveResult = null
        vm.save()
        assertTrue(vm.state.value.saved)
        assertEquals("Strength Foundations", api.lastInput?.name)
        assertEquals(squat.id, api.lastInput?.workouts?.single()?.exercises?.single()?.exerciseId)
        assertFalse(vm.hasUnsavedChanges)
    }

    @Test
    fun serverErrorsAreShownOnTheDraft() {
        val vm = vm()
        vm.onName("A")
        vm.newWorkout(); vm.onWorkoutName("W"); vm.openPicker(PickerTarget.Editor); vm.pick(squat); vm.confirmWorkout()
        api.saveResult = ApiResult.Failure(422, "VALIDATION_FAILED", listOf(FieldError("startDate", "START_DATE_OVERLAP")))
        vm.save()
        assertEquals(BlockTexts.START_DATE_TAKEN, vm.state.value.errors.startDate)
        assertFalse(vm.state.value.saved)
    }

    @Test
    fun editingLoadsTheBlockAndSavesWithPut() {
        api.blockResult = ApiResult.Success(
            Block(
                id = "b1", clientId = "c1", name = "Base", startDate = LocalDate(2026, 11, 2), endDate = LocalDate(2026, 12, 13), weeks = 6,
                status = "CURRENT",
                workouts = listOf(Workout("w1", "Upper", exercises = listOf(PlannedExercise("p1", squat.id, squat, sets = 4, unit = AmountUnit.REPS, amount = Amount(6.0))))),
                weekOverview = (1..6).map { WeekStatus(it, LocalDate(2026, 11, 2), LocalDate(2026, 11, 8), 0, 1, if (it == 4) "CURRENT" else "UPCOMING") },
            ),
        )
        val vm = vm(blockId = "b1")
        val draft = vm.state.value.draft!!
        assertEquals(DraftMode.EDIT, draft.mode)
        assertTrue(draft.startLocked)
        assertEquals(6, vm.state.value.weekOverview.size)
        vm.onWeeks(-3)
        assertEquals(4, vm.state.value.draft!!.weeks) // not below the current week (FR-029)
        vm.editWorkout("w1")
        vm.updateExercise("p1") { it.copy(sets = 5) }
        assertTrue(vm.workoutHasChanges)
        vm.confirmWorkout()
        vm.save()
        assertEquals("update:b1", api.calls.last())
        assertEquals(5, api.lastInput?.workouts?.single()?.exercises?.single()?.sets)
        assertEquals("p1", api.lastInput?.workouts?.single()?.exercises?.single()?.id)
    }

    @Test
    fun replacingAndDeletingInTheWorkoutEditor() {
        val vm = vm()
        vm.newWorkout(); vm.onWorkoutName("A")
        vm.openPicker(PickerTarget.Editor); vm.pick(squat)
        vm.openPicker(PickerTarget.Editor); vm.pick(pullUp)
        vm.linkWithNext(0)
        val pull = vm.state.value.workout!!.exercises[1]
        vm.openPicker(PickerTarget.Editor, replacing = pull)
        assertNotNull(vm.state.value.picker.replacing)
        vm.pick(chinUp)
        assertEquals(chinUp, vm.state.value.workout!!.exercises[1].exercise)
        assertEquals(pull.supersetId, vm.state.value.workout!!.exercises[1].supersetId)
        vm.deleteExercise(vm.state.value.workout!!.exercises[0].id)
        assertNull(vm.state.value.workout!!.exercises.single().supersetId)
    }

    @Test
    fun copyingAdjustsOnlyTheNewBlock() {
        api.detailResult = ApiResult.Success(
            ClientDetail(
                "c1", "Ludvik", "Novak", self = false,
                plan = PlanStatus(
                    latestBlock = BlockSummary("b1", "Base", LocalDate(2026, 11, 2), LocalDate(2026, 12, 13), 6, 1),
                    suggestedStartDate = LocalDate(2026, 12, 14),
                ),
            ),
        )
        api.blockResult = ApiResult.Success(
            Block(
                id = "b1", clientId = "c1", name = "Base", startDate = LocalDate(2026, 11, 2), endDate = LocalDate(2026, 12, 13), weeks = 6,
                status = "CURRENT",
                workouts = listOf(
                    Workout(
                        "w1", "Upper",
                        exercises = listOf(
                            PlannedExercise("p1", squat.id, squat, sets = 3, unit = AmountUnit.REPS, amount = Amount(5.0), weight = Weight(80.0, WeightMode.GOAL)),
                            PlannedExercise("p2", pullUp.id, pullUp, sets = 3, unit = AmountUnit.REPS, amount = Amount(8.0)),
                        ),
                    ),
                ),
            ),
        )
        val vm = vm(copy = true)
        val draft = vm.state.value.draft!!
        assertEquals(DraftMode.COPY, draft.mode)
        assertEquals("Base II", draft.name)
        assertEquals("Base", draft.copiedFrom)
        assertEquals(6, draft.weeks)
        assertEquals(LocalDate(2026, 12, 14), draft.startDate)
        val w = draft.workouts.single()
        vm.adjust(w.id, w.exercises[0].id, Adjustment.WEIGHT, 1)
        vm.adjust(w.id, w.exercises[0].id, Adjustment.WEIGHT, 1)
        vm.openPicker(PickerTarget.Copy(w.id), replacing = w.exercises[1]); vm.pick(chinUp)
        vm.openPicker(PickerTarget.Copy(w.id)); vm.pick(deadBug)
        val adjusted = vm.state.value.draft!!
        assertEquals(85.0, adjusted.workouts.single().exercises[0].prescription.weightKg)
        assertEquals("Pull-up", adjusted.workouts.single().exercises[1].replaces)
        assertTrue(adjusted.workouts.single().exercises[2].addedToCopy)
        assertEquals(3, adjusted.changeCount)
        vm.save()
        assertEquals("create:c1", api.calls.last())
        assertTrue(api.lastInput!!.workouts.single().exercises.none { it.id == "p1" || it.id == "p2" })
    }

    @Test
    fun theFormShowsTheClientsDetailsAndNoneForTheOwnTraining() {
        val details = com.logit.app.profile.ClientDetails("ludvik@example.com", LocalDate(1996, 3, 4), 182, 80.0, null, LocalDate(2026, 7, 14))
        val detail = (api.detailResult as ApiResult.Success).value
        api.detailResult = ApiResult.Success(detail.copy(details = details))
        val vm = vm()
        assertEquals(details, vm.state.value.clientDetails)
        assertFalse(vm.hasUnsavedChanges) // opening and closing the sheet changes nothing in the draft

        api.detailResult = ApiResult.Success(detail.copy(self = true, details = null))
        assertNull(vm().state.value.clientDetails)
    }
}
