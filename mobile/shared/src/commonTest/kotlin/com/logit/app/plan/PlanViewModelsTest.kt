package com.logit.app.plan

import com.logit.app.core.network.ApiResult
import com.logit.app.testing.FakePlanApi
import com.logit.app.testing.MainDispatcherTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Loading, reloading and failures of the plan views (005 FR-007, FR-024, FR-025). */
class PlanViewModelsTest : MainDispatcherTest() {
    private val api = FakePlanApi()
    private val today = LocalDate(2026, 11, 12)

    @Test
    fun planLoadsAndEveryRefreshShowsTheCoachsChanges() {
        api.planResult = ApiResult.Success(Plan(today, Coach("David"), currentBlock = clientBlock()))
        val vm = PlanViewModel(api)
        vm.refresh()
        assertEquals("Full body strength", vm.state.value.value?.currentBlock?.workouts?.first()?.name)
        api.planResult = ApiResult.Success(Plan(today, Coach("David"), currentBlock = clientBlock(workouts = listOf(defaultWorkouts[1]))))
        vm.refresh()
        assertEquals("Conditioning", vm.state.value.value?.currentBlock?.workouts?.single()?.name)
        assertEquals(listOf("plan", "plan"), api.calls)
    }

    @Test
    fun noBlockAndNextBlockOnly() {
        api.planResult = ApiResult.Success(Plan(today, Coach("David")))
        val vm = PlanViewModel(api)
        vm.refresh()
        assertNull(vm.state.value.value?.currentBlock)
        assertNull(vm.state.value.value?.nextBlock)
        api.planResult = ApiResult.Success(Plan(today, Coach("David"), nextBlock = clientBlock(week = null, start = LocalDate(2026, 12, 14))))
        vm.refresh()
        assertEquals(BlockStatus.UPCOMING, vm.state.value.value?.nextBlock?.status)
    }

    @Test
    fun aFailedLoadShowsTheErrorAndRetryLoadsTheContent() {
        val vm = WorkoutPreviewViewModel(api, "w1")
        vm.refresh()
        assertTrue(vm.state.value.failed)
        assertNull(vm.state.value.value)
        assertFalse(vm.state.value.loading)
        api.workoutResult = ApiResult.Success(supersetWorkout)
        vm.refresh()
        assertFalse(vm.state.value.failed)
        assertEquals("Full body strength", vm.state.value.value?.name)
        assertEquals(listOf("workout:w1", "workout:w1"), api.calls)
    }

    @Test
    fun aFailedReloadKeepsTheShownBlock() {
        api.blockResult = ApiResult.Success(clientBlock(week = 3))
        val vm = ClientBlockViewModel(api, "b1")
        vm.refresh()
        api.blockResult = ApiResult.NetworkError
        vm.refresh()
        assertTrue(vm.state.value.failed)
        assertEquals("b1", vm.state.value.value?.id)
    }
}
