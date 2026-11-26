package com.logit.app.coach

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logit.app.core.network.ApiResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ClientsState(
    val loading: Boolean = true,
    val invites: List<InvitedClient> = emptyList(),
    val active: List<ActiveClient> = emptyList(),
    val ownTraining: ActiveClient? = null,
    val loadFailed: Boolean = false,
) {
    val isEmpty: Boolean get() = !loading && !loadFailed && invites.isEmpty() && active.isEmpty()

    /** Invites whose client asked for a new link; shown on the coach home (FR-020). */
    val requests: List<InvitedClient> get() = invites.filter { it.status == InviteStatus.NEW_INVITE_REQUESTED }
}

/** The coach's client list with the "Invites" and "Active" sections (FR-006, FR-020, FR-024). */
class ClientsViewModel(private val api: CoachApi) : ViewModel() {
    private val _state = MutableStateFlow(ClientsState())
    val state: StateFlow<ClientsState> = _state.asStateFlow()

    /** Loads the list; previously loaded data stays visible when reloading fails. */
    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(loading = it.invites.isEmpty() && it.active.isEmpty(), loadFailed = false) }
            when (val result = api.clients()) {
                is ApiResult.Success -> _state.value = ClientsState(
                    loading = false,
                    invites = result.value.invites,
                    active = result.value.active,
                    ownTraining = result.value.ownTraining,
                )
                else -> _state.update { it.copy(loading = false, loadFailed = true) }
            }
        }
    }
}
