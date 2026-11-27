package com.logit.app.log

import com.logit.app.block.Exercise
import com.logit.app.block.ExerciseLibrary
import com.logit.app.block.ExerciseType
import com.logit.app.core.network.ApiResult
import com.logit.app.core.network.FieldError
import com.logit.app.core.storage.InMemoryTextStore
import com.logit.app.testing.FakeBlockApi
import com.logit.app.testing.FakeLogApi
import com.logit.app.testing.MainDispatcherTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/** The logging flow (006 US1, US3 – US6; FR-004 – FR-020, FR-017a, FR-032 – FR-036). */
class WorkoutLogViewModelTest : MainDispatcherTest() {
    private val api = FakeLogApi()
    private val text = InMemoryTextStore()
    private val store = ActiveWorkoutStore(text)
    private val front = Exercise("e-front", "Front squat", ExerciseType.COMPOUND, "Barbell", "Quads")
    private var now = startInstant
    private var today = logToday

    private fun vm(initial: ActiveWorkout = activeWorkout()) =
        WorkoutLogViewModel(initial, api, store, ExerciseLibrary(FakeBlockApi().apply { exercisesResult = ApiResult.Success(listOf(front)) }), { now }, { today }, tick = false)

    private fun started(): WorkoutLogViewModel = vm().also { assertTrue(it.start("7.5", "Knee", "", logToday)) }

    @Test
    fun theCheckInNeedsAValidSleepAndADateOfTheWeek() {
        val vm = vm()
        assertFalse(vm.start("7.3", "", "", logToday))
        assertFalse(vm.start("7.5", "", "", LogValuesTest.dayBefore(vm.state.value.workout.minDate)))
        assertNull(text.text)
        assertTrue(vm.start("7.5", " Knee ", "", logToday))
        val w = vm.state.value.workout
        assertEquals(CheckIn(7.5, "Knee", null), w.checkIn)
        assertEquals(startInstant, w.startedAt)
        assertNotNull(text.text) // stored as soon as the workout starts
    }

    @Test
    fun theCheckInCanBeSkipped() {
        val vm = vm()
        assertTrue(vm.start("", " ", "", logToday))
        assertEquals(CheckIn(), vm.state.value.workout.checkIn)
        assertTrue(CheckIn().isEmpty)
    }

    @Test
    fun everyChangeIsStoredAndASuccessfulSaveClearsIt() {
        val vm = started()
        vm.setAmount("p3", 0, "3"); vm.setWeight("p3", 0, "170"); vm.fillRemaining("p3")
        assertEquals(3, store.load("u1")!!.exercise("p3").filledCount)
        now = startInstant + 47.minutes
        vm.finish()
        assertEquals("log1", vm.state.value.savedLogId)
        assertNull(text.text)
        assertEquals(47 * 60, api.inputs.single().durationSeconds)
        assertEquals(listOf(0, 0, 3, 0), api.inputs.single().exercises.map { it.sets.size })
    }

    @Test
    fun finishingNeedsASetAndAFailedSaveRetriesWithTheSameId() {
        val vm = started()
        vm.finish()
        assertTrue(api.calls.isEmpty())
        vm.setAmount("p4", 0, "45")
        api.saveResult = ApiResult.NetworkError
        vm.finish()
        assertTrue(vm.state.value.saveFailed)
        assertNotNull(text.text) // values kept (FR-019)
        api.saveResult = null
        vm.finish()
        assertEquals("log1", vm.state.value.savedLogId)
        assertEquals(listOf("log1", "log1"), api.inputs.map { it.id })
    }

    @Test
    fun aWorkoutThatCanNoLongerBeSavedOffersOnlyDiscarding() {
        val vm = started().also { it.setAmount("p4", 0, "45") }
        api.saveResult = ApiResult.Failure(409, "WORKOUT_ALREADY_LOGGED")
        vm.finish()
        assertEquals(Blocked.ALREADY_LOGGED, vm.state.value.blocked)
        api.saveResult = ApiResult.Failure(422, "VALIDATION_FAILED", listOf(FieldError("date", "LOG_DATE_INVALID")))
        val other = started().also { it.setAmount("p4", 0, "45") }
        other.finish()
        assertEquals(Blocked.WEEK_CLOSED, other.state.value.blocked)
        val restored = store.load("u1")!!
        today = LocalDate(2026, 11, 20) // two days after the week of the log ended
        assertEquals(Blocked.WEEK_CLOSED, vm(restored).state.value.blocked)
        other.discard()
        assertNull(text.text)
        assertTrue(other.state.value.ended)
    }

    @Test
    fun theWorkoutTimeCanBeEnteredByHand() {
        val vm = started()
        assertFalse(vm.setWorkoutTime(0, 0))
        assertFalse(vm.setWorkoutTime(13, 0))
        assertTrue(vm.setWorkoutTime(0, 52))
        assertEquals(52 * 60, vm.state.value.workout.elapsedSeconds(startInstant + 5.minutes))
        assertTrue(vm.setWorkoutTime(null, null))
        assertNull(vm.state.value.workout.manualDurationSeconds)
    }

    @Test
    fun swapAndChangeRequestUseTheLibrary() {
        val vm = started()
        vm.openPicker("p1", PickerPurpose.SWAP)
        assertEquals(listOf(front), vm.state.value.picker.library)
        vm.pick(front)
        assertEquals("Front squat", vm.state.value.workout.exercise("p1").exerciseName)

        vm.openPicker("p3", PickerPurpose.REQUEST)
        vm.pick(front)
        vm.clearProposed()
        assertNull(vm.state.value.proposed) // back to the search to choose another one
        vm.pick(front)
        assertEquals(front, vm.state.value.proposed)
        assertEquals("Deadlift", vm.state.value.workout.exercise("p3").exerciseName) // the plan and today's workout stay the same
        vm.addRequest("Back")
        // 007 FR-034: the request stays with the workout; nothing is sent before the workout is saved.
        assertEquals(AddedRequest("Front squat", "Back", front.id), vm.state.value.workout.exercise("p3").request)
        assertEquals(ChangeRequestInput(front.id, "Back"), vm.state.value.workout.toInput(vm.state.value.now).exercises.first { it.plannedExerciseId == "p3" }.changeRequest)
        assertTrue(api.calls.none { it.startsWith("save") })
        vm.discard()
        assertTrue(api.calls.none { it.startsWith("save") }) // 007 FR-035: a discarded workout sends no request
    }

    @Test
    fun theCoachSavesForTheClient() {
        val coachWorkout = activeWorkout().copy(loggingFor = LoggingFor("c1", "Ludvik"))
        val vm = vm(coachWorkout)
        vm.start("8", "", "", logToday)
        vm.setAmount("p4", 0, "45")
        vm.finish()
        assertEquals("coachSave:c1:w1", api.calls.single())
    }
}

/** Date helpers for the logging tests. */
object LogValuesTest {
    fun dayBefore(date: LocalDate): LocalDate = LocalDate.fromEpochDays(date.toEpochDays() - 1)
}
