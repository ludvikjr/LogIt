package com.logit.app.auth.signup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logit.app.auth.AuthMessages
import com.logit.app.coach.CoachApi
import com.logit.app.core.network.ApiResult
import com.logit.app.core.session.AppMode
import com.logit.app.core.session.SessionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OwnTrainingState(
    val running: Boolean = false,
    val error: String? = null,
    /** Set once own training is on and the app switched to client mode; the screen then opens Home. */
    val switched: Boolean = false,
)

/**
 * "Plan your own training" on the signup confirmation (003 US3, UC09 1b, research R4). Turns own
 * training on when the account does not have it yet and switches to client mode; on failure the
 * app stays in coach mode with an error and the coach can try again (1b.1a, FR-011).
 */
class OwnTrainingViewModel(private val api: CoachApi, private val sessions: SessionManager) : ViewModel() {
    private val _state = MutableStateFlow(OwnTrainingState())
    val state: StateFlow<OwnTrainingState> = _state.asStateFlow()

    fun planOwnTraining() {
        if (_state.value.running) return
        if (sessions.session.value?.user?.ownTrainingEnabled == true) {
            switchToClientMode()
            return
        }
        _state.value = OwnTrainingState(running = true)
        viewModelScope.launch {
            when (val result = api.enableOwnTraining()) {
                is ApiResult.Success -> {
                    sessions.updateUser(result.value)
                    switchToClientMode()
                }
                is ApiResult.Failure, ApiResult.NetworkError ->
                    _state.update { it.copy(running = false, error = AuthMessages.OWN_TRAINING_FAILED) }
            }
        }
    }

    private fun switchToClientMode() {
        sessions.setMode(AppMode.CLIENT)
        _state.value = OwnTrainingState(switched = true)
    }
}
