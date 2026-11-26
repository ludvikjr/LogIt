package com.logit.app.plan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logit.app.core.network.ApiResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** State of a screen that loads one value: loading, the value, or a failure with a retry (005 FR-024, FR-025). */
data class LoadState<T>(val loading: Boolean = true, val failed: Boolean = false, val value: T? = null)

/**
 * Loads one value and reloads it on every [refresh]; a value already shown stays on screen while it
 * is reloaded, and a failure keeps it (FR-007).
 */
abstract class LoadingViewModel<T>(private val load: suspend () -> ApiResult<T>) : ViewModel() {
    private val _state = MutableStateFlow(LoadState<T>())
    val state: StateFlow<LoadState<T>> = _state.asStateFlow()

    fun refresh() {
        _state.update { it.copy(loading = it.value == null, failed = false) }
        viewModelScope.launch {
            when (val result = load()) {
                is ApiResult.Success -> _state.value = LoadState(loading = false, value = result.value)
                else -> _state.update { it.copy(loading = false, failed = true) }
            }
        }
    }
}

/** The client's plan for the home screen and the Workouts tab (005 US1 – US3; research R2). */
class PlanViewModel(api: PlanApi) : LoadingViewModel<Plan>({ api.plan() })

/** The block detail of the current or next block (005 US2, US3). */
class ClientBlockViewModel(api: PlanApi, blockId: String) : LoadingViewModel<ClientBlock>({ api.block(blockId) })

/** The workout preview (005 US1, US4). */
class WorkoutPreviewViewModel(api: PlanApi, workoutId: String) : LoadingViewModel<ClientWorkout>({ api.workout(workoutId) })
