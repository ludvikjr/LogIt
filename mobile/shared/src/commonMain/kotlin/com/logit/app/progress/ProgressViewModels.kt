package com.logit.app.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logit.app.core.network.ApiResult
import com.logit.app.plan.ClientBlock
import com.logit.app.plan.LoadingViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The client's Progress tab (008 US1). */
class ClientProgressViewModel(api: ProgressApi) : LoadingViewModel<ClientProgress>({ api.myProgress() })

/** The coach's Progress tab (008 US3). */
class CoachProgressViewModel(api: ProgressApi) : LoadingViewModel<CoachProgress>({ api.coachProgress() })

/** Recent activity on the coach's home (4 items) or the whole overview (008 US4). */
class ActivityFeedViewModel(api: ProgressApi, limit: Int?) : LoadingViewModel<Activity>({ api.activity(limit) })

/** A client's block for the coach, also finished (008 FR-018). */
class BlockHistoryViewModel(api: ProgressApi, blockId: String) : LoadingViewModel<ClientBlock>({ api.blockHistory(blockId) }) {
    /** A log that awaits or had a review opens the review for the coach (008 FR-006, 007 FR-029). */
    fun opensReview(logId: String): Boolean =
        state.value.value?.weekOverview.orEmpty().flatMap { it.logs }.firstOrNull { it.logId == logId }?.hasReview == true
}

data class ExerciseProgressState(
    val progress: ExerciseProgress? = null,
    val failed: Boolean = false,
    val period: Period = Period.M3,
    /** The session shown in the header; the latest when null (FR-012). */
    val selectedLogId: String? = null,
)

/** The progress of an exercise (008 US2; research R3): one request, the period is filtered in the app. */
class ExerciseProgressViewModel(
    private val api: ProgressApi,
    private val exerciseId: String,
    private val clientId: String?,
    private val plannedExerciseId: String?,
) : ViewModel() {
    private val _state = MutableStateFlow(ExerciseProgressState())
    val state: StateFlow<ExerciseProgressState> = _state.asStateFlow()

    fun refresh() {
        _state.update { it.copy(failed = false) }
        viewModelScope.launch {
            when (val r = api.exerciseProgress(exerciseId, clientId, plannedExerciseId)) {
                is ApiResult.Success -> _state.update { it.copy(progress = r.value) }
                else -> _state.update { it.copy(failed = true) }
            }
        }
    }

    fun period(period: Period) = _state.update { it.copy(period = period, selectedLogId = null) }

    fun select(logId: String) = _state.update { it.copy(selectedLogId = logId) }
}
