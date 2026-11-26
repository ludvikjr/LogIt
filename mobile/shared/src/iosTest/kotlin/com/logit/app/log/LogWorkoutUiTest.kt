package com.logit.app.log

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import com.logit.app.block.ExerciseLibrary
import com.logit.app.core.storage.InMemoryTextStore
import com.logit.app.designsystem.theme.LogItTheme
import com.logit.app.testing.FakeBlockApi
import com.logit.app.testing.FakeLogApi
import com.logit.app.testing.MainDispatcherTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * UI test of the main logging flow (constitution VII; 006 US1): check-in, a set, "Fill remaining sets",
 * finish. It runs on the iOS simulator; Android host tests have no UI environment.
 */
@OptIn(ExperimentalTestApi::class)
class LogWorkoutUiTest : MainDispatcherTest() {

    @Test
    fun aClientLogsAWorkout() = runComposeUiTest {
        val api = FakeLogApi()
        val vm = WorkoutLogViewModel(activeWorkout(), api, ActiveWorkoutStore(InMemoryTextStore()), ExerciseLibrary(FakeBlockApi()), { startInstant }, { logToday }, tick = false)
        var saved: String? = null
        var started by mutableStateOf(false)
        setContent {
            LogItTheme {
                if (!started) {
                    CheckInSheet(vm, "Ludvik", onClose = {}, onStarted = { started = true })
                } else {
                    WorkoutLogScreen(vm, onSaved = { saved = it }, onEnded = {}, onFeedback = {}, onSwap = {})
                }
            }
        }
        onNodeWithContentDescription("Sleep hours").performTextInput("7.5")
        onNodeWithText("Start workout").performClick()
        waitForIdle()
        // The first expanded exercise is the deadlift (3 sets); supersets start collapsed.
        onAllNodesWithContentDescription("Set 1 amount")[0].performScrollTo().performTextInput("3")
        onAllNodesWithContentDescription("Set 1 weight")[0].performTextInput("170")
        onNodeWithText("Fill remaining sets").performScrollTo().performClick()
        onNodeWithText("Finish workout").performClick()
        waitUntil { saved != null }
        assertEquals("log1", saved)
        val deadlift = api.inputs.single().exercises[2]
        assertEquals(listOf(3.0, 3.0, 3.0), deadlift.sets.map { it.amount })
        assertEquals(listOf(170.0, 170.0, 170.0), deadlift.sets.map { it.weightKg })
        assertEquals(7.5, api.inputs.single().checkIn.sleepHours)
    }
}
