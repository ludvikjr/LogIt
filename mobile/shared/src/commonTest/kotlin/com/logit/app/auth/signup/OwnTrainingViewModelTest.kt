package com.logit.app.auth.signup

import com.logit.app.auth.AuthMessages
import com.logit.app.core.network.ApiResult
import com.logit.app.core.session.AppMode
import com.logit.app.core.session.SessionManager
import com.logit.app.core.session.StoredSession
import com.logit.app.testing.FakeAuthApi
import com.logit.app.testing.FakeCoachApi
import com.logit.app.testing.InMemorySessionStore
import com.logit.app.testing.MainDispatcherTest
import com.logit.app.testing.coach
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** "Plan your own training" after signup (003 US3, UC09 1b and 1b.1a, FR-010, FR-011). */
class OwnTrainingViewModelTest : MainDispatcherTest() {
    private val api = FakeCoachApi()

    private fun sessions(user: com.logit.app.auth.CurrentUser = coach) =
        SessionManager(InMemorySessionStore(StoredSession("t", user)), FakeAuthApi())

    @Test
    fun alreadyEnabledSwitchesWithoutRequest() {
        val sessions = sessions(coach.copy(ownTrainingEnabled = true))
        val viewModel = OwnTrainingViewModel(api, sessions)
        viewModel.planOwnTraining()
        assertTrue(api.calls.isEmpty())
        assertTrue(viewModel.state.value.switched)
        assertEquals(AppMode.CLIENT, sessions.session.value?.effectiveMode)
    }

    @Test
    fun turnsOwnTrainingOnAndSwitches() {
        val sessions = sessions()
        val viewModel = OwnTrainingViewModel(api, sessions)
        viewModel.planOwnTraining()
        assertEquals(listOf("ownTraining"), api.calls)
        assertTrue(sessions.session.value!!.user.ownTrainingEnabled)
        assertEquals(AppMode.CLIENT, sessions.session.value?.effectiveMode)
        assertTrue(viewModel.state.value.switched)
    }

    @Test
    fun failureStaysInCoachModeAndRetrySucceeds() {
        val sessions = sessions()
        val viewModel = OwnTrainingViewModel(api, sessions)
        api.ownTrainingResult = ApiResult.NetworkError
        viewModel.planOwnTraining()
        assertEquals(AuthMessages.OWN_TRAINING_FAILED, viewModel.state.value.error)
        assertFalse(viewModel.state.value.switched)
        assertEquals(AppMode.COACH, sessions.session.value?.effectiveMode)
        assertFalse(sessions.session.value!!.user.ownTrainingEnabled)

        api.ownTrainingResult = ApiResult.Success(coach.copy(ownTrainingEnabled = true))
        viewModel.planOwnTraining()
        assertNull(viewModel.state.value.error)
        assertTrue(viewModel.state.value.switched)
        assertEquals(AppMode.CLIENT, sessions.session.value?.effectiveMode)
    }

    @Test
    fun serverErrorShowsTheSameMessage() {
        val viewModel = OwnTrainingViewModel(api, sessions())
        api.ownTrainingResult = ApiResult.Failure(500, "INTERNAL")
        viewModel.planOwnTraining()
        assertEquals(AuthMessages.OWN_TRAINING_FAILED, viewModel.state.value.error)
    }

    @Test
    fun secondTapDuringTheRequestIsIgnored() = runTest {
        val gate = CompletableDeferred<Unit>()
        val slowApi = object : com.logit.app.coach.CoachApi by api {
            var calls = 0
            override suspend fun enableOwnTraining(): ApiResult<com.logit.app.auth.CurrentUser> {
                calls++
                gate.await()
                return ApiResult.Success(coach.copy(ownTrainingEnabled = true))
            }
        }
        val viewModel = OwnTrainingViewModel(slowApi, sessions())
        viewModel.planOwnTraining()
        viewModel.planOwnTraining()
        gate.complete(Unit)
        assertEquals(1, slowApi.calls)
    }
}
