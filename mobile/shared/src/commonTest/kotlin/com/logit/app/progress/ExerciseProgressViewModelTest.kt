package com.logit.app.progress

import com.logit.app.block.AmountUnit
import com.logit.app.core.network.ApiResult
import com.logit.app.testing.FakeProgressApi
import com.logit.app.testing.MainDispatcherTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Loading the progress of an exercise, the period and the selected session (008 FR-009 – FR-012, FR-029). */
class ExerciseProgressViewModelTest : MainDispatcherTest() {
    private val progress = ExerciseProgress("e1", "Barbell back squat", AmountUnit.REPS)

    @Test
    fun aFailureOffersARetry() {
        val api = FakeProgressApi()
        val vm = ExerciseProgressViewModel(api, "e1", null, "p1")
        vm.refresh()
        assertTrue(vm.state.value.failed)
        api.exerciseResult = ApiResult.Success(progress)
        vm.refresh()
        assertEquals(progress, vm.state.value.progress)
        assertEquals(false, vm.state.value.failed)
    }

    @Test
    fun theCoachReadsTheClientsProgress() {
        val api = FakeProgressApi().apply { exerciseResult = ApiResult.Success(progress) }
        ExerciseProgressViewModel(api, "e1", null, null).refresh()
        ExerciseProgressViewModel(api, "e1", "c1", null).refresh()
        assertEquals(listOf("exercise:e1:null", "exercise:e1:c1"), api.calls)
    }

    @Test
    fun threeMonthsAreSelectedAndChangingThePeriodClearsTheSelectedSession() {
        val vm = ExerciseProgressViewModel(FakeProgressApi(), "e1", null, null)
        assertEquals(Period.M3, vm.state.value.period)
        vm.select("l1")
        assertEquals("l1", vm.state.value.selectedLogId)
        vm.period(Period.ALL)
        assertEquals(Period.ALL, vm.state.value.period)
        assertNull(vm.state.value.selectedLogId)
    }
}
