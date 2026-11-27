package com.logit.app.video

import com.logit.app.block.Amount
import com.logit.app.block.AmountUnit
import com.logit.app.core.network.ApiResult
import com.logit.app.log.ActiveExercise
import com.logit.app.log.ActiveSet
import com.logit.app.log.LogPrescription
import com.logit.app.testing.FakeVideoApi
import com.logit.app.testing.FakeVideoReducer
import com.logit.app.testing.MainDispatcherTest
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 010 FR-003 – FR-006, FR-020, FR-023 (research R3, R4): rules and the upload queue. */
@OptIn(ExperimentalCoroutinesApi::class)
class VideoTest : MainDispatcherTest() {
    private val scope = TestScope(UnconfinedTestDispatcher())

    private fun exercise(vararg sets: String) = ActiveExercise(
        key = "e", originalExerciseId = "x", originalName = "Squat", exerciseId = "x", exerciseName = "Squat",
        prescription = LogPrescription(sets.size, AmountUnit.REPS, Amount(6.0)), sets = sets.map { ActiveSet(it, "80") }, expanded = true,
    )

    @Test
    fun theLastFilledSetIsPreselectedAndLongVideosAreRefused() {
        assertEquals(2, VideoRules.preselectedSet(exercise("6", "6", "")))
        assertEquals(1, VideoRules.preselectedSet(exercise("", "")))
        assertTrue(VideoRules.allowed(180))
        assertFalse(VideoRules.allowed(181))
        assertEquals("Set 2 · 80 kg × 6", VideoRules.playerLabel(2, 6.0, 80.0))
        assertEquals("Set 3", VideoRules.playerLabel(3, null, null))
        assertEquals("2:05", VideoRules.duration(125))
    }

    @Test
    fun aVideoIsReducedCreatedAndUploaded() {
        val api = FakeVideoApi()
        val queue = UploadQueue(api, FakeVideoReducer(), scope)
        queue.add("v1", "gallery://1", 2, 24)
        val state = queue.states.value.getValue("v1")
        assertEquals(UploadStatus.UPLOADED, state.status)
        assertTrue(queue.created("v1"))
        assertEquals(listOf("create:v1:2", "upload:v1"), api.calls)
    }

    @Test
    fun aFailedUploadIsRetriedWithoutCreatingTheVideoAgain() {
        val api = FakeVideoApi().apply { uploadResult = ApiResult.NetworkError }
        val queue = UploadQueue(api, FakeVideoReducer(), scope)
        queue.add("v1", "gallery://1", 1, 24)
        assertEquals(UploadStatus.FAILED, queue.states.value.getValue("v1").status)
        assertTrue(queue.created("v1"))
        api.uploadResult = null
        queue.retry("v1")
        assertEquals(UploadStatus.UPLOADED, queue.states.value.getValue("v1").status)
        assertEquals(1, api.calls.count { it.startsWith("create") })
    }

    @Test
    fun aVideoThatCannotBeReducedFailsAndIsNotCreated() {
        val api = FakeVideoApi()
        val queue = UploadQueue(api, FakeVideoReducer(fail = true), scope)
        queue.add("v1", "gallery://1", 1, 24)
        assertEquals(UploadStatus.FAILED, queue.states.value.getValue("v1").status)
        assertFalse(queue.created("v1"))
        assertTrue(api.calls.isEmpty())
    }

    @Test
    fun aRemovedVideoIsDeletedOnTheServer() {
        val api = FakeVideoApi()
        val queue = UploadQueue(api, FakeVideoReducer(), scope)
        queue.add("v1", "gallery://1", 1, 24)
        queue.remove("v1")
        assertNull(queue.states.value["v1"])
        assertTrue("delete:v1" in api.calls)
    }
}
