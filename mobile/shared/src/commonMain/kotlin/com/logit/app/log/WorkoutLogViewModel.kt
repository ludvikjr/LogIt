package com.logit.app.log

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logit.app.block.Exercise
import com.logit.app.block.ExerciseLibrary
import com.logit.app.block.ExerciseType
import com.logit.app.block.MuscleGroup
import com.logit.app.block.PickerUi
import com.logit.app.core.network.ApiResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** Why a workout in progress can no longer be saved (006 FR-017a). */
enum class Blocked { WEEK_CLOSED, ALREADY_LOGGED }

/** What the library picker is used for in the workout (006 US4, US6). */
enum class PickerPurpose { SWAP, REQUEST }

data class WorkoutLogState(
    val workout: ActiveWorkout,
    val now: Instant,
    val saving: Boolean = false,
    val saveFailed: Boolean = false,
    val blocked: Blocked? = null,
    /** Set when the log was saved; the screen then opens the summary. */
    val savedLogId: String? = null,
    /** Set when the workout was discarded; the screen then leaves. */
    val ended: Boolean = false,
    val picker: PickerUi = PickerUi(),
    val pickerPurpose: PickerPurpose = PickerPurpose.SWAP,
    /** The exercise the feedback, swap or request is about. */
    val selectedKey: String? = null,
    /** The exercise proposed in the change request sheet. */
    val proposed: Exercise? = null,
    val requestSending: Boolean = false,
    val requestFailed: Boolean = false,
)

/**
 * The workout from the check-in to the save (UC04; 006 research R3 – R6). Every change is written to
 * the device store at once, so closing the app loses nothing (FR-017); saving retries with the same
 * log id (FR-020).
 */
class WorkoutLogViewModel(
    initial: ActiveWorkout,
    private val api: LogApi,
    private val store: ActiveWorkoutStore,
    private val library: ExerciseLibrary,
    private val clock: () -> Instant = { Clock.System.now() },
    private val today: () -> LocalDate = { Clock.System.todayIn(TimeZone.currentSystemDefault()) },
    tick: Boolean = true,
) : ViewModel() {
    private val _state = MutableStateFlow(WorkoutLogState(initial, clock(), blocked = if (initial.saveableOn(today())) null else Blocked.WEEK_CLOSED))
    val state: StateFlow<WorkoutLogState> = _state.asStateFlow()

    private val workout get() = _state.value.workout

    init {
        if (tick) viewModelScope.launch {
            while (isActive) {
                delay(1_000)
                _state.update { it.copy(now = clock()) }
            }
        }
    }

    // Check-in (FR-004 – FR-005)

    /** Starts the workout; every answer is optional, but a sleep entered must be valid (returns false otherwise). */
    fun start(sleep: String, pain: String, otherFactors: String, date: LocalDate): Boolean {
        val hours = if (sleep.isBlank()) null else parseSleep(sleep) ?: return false
        if (date !in workout.minDate..workout.maxDate) return false
        val checkIn = CheckIn(hours, pain.trim().take(TEXT_MAX).ifEmpty { null }, otherFactors.trim().take(TEXT_MAX).ifEmpty { null })
        change { it.start(checkIn, date, clock()) }
        return true
    }

    // Sets (FR-012 – FR-016a)

    fun setAmount(key: String, index: Int, text: String) = change { it.setAmount(key, index, text) }

    fun setWeight(key: String, index: Int, text: String) = change { it.setWeight(key, index, text) }

    fun clearSet(key: String, index: Int) = change { it.clearSet(key, index) }

    fun fillRemaining(key: String) = change { it.fillRemaining(key) }

    fun toggle(key: String) = change { it.toggle(key) }

    /** Hours and minutes entered by hand (1 min – 12 h); null clears it and the timer runs again. */
    fun setWorkoutTime(hours: Int?, minutes: Int?): Boolean {
        if (hours == null && minutes == null) {
            change { it.withManualDuration(null) }
            return true
        }
        val total = (hours ?: 0) * 3600 + (minutes ?: 0) * 60
        if (total !in ActiveWorkout.MIN_DURATION..ActiveWorkout.MAX_DURATION) return false
        change { it.withManualDuration(total) }
        return true
    }

    // Feedback (FR-025 – FR-027)

    fun select(key: String) = _state.update { it.copy(selectedKey = key, proposed = null, requestFailed = false) }

    fun feedback(key: String, comment: String, actualRpe: Int?) = change { it.feedback(key, comment, actualRpe) }

    // Library picker for swaps and change requests (FR-028 – FR-029, FR-033)

    fun openPicker(key: String, purpose: PickerPurpose) {
        _state.update { it.copy(selectedKey = key, pickerPurpose = purpose, picker = PickerUi(library = it.picker.library)) }
        loadLibrary()
    }

    fun loadLibrary() {
        if (_state.value.picker.library != null) return
        viewModelScope.launch {
            val exercises = library.load()
            _state.update { it.copy(picker = it.picker.copy(library = exercises, libraryFailed = exercises == null)) }
        }
    }

    fun onSearch(value: String) = _state.update { it.copy(picker = it.picker.copy(search = value, browsingType = null)) }

    fun browseType(type: ExerciseType?) = _state.update { it.copy(picker = it.picker.copy(browsingType = type, search = "")) }

    fun applyFilter(types: Set<ExerciseType>, groups: Set<MuscleGroup>) =
        _state.update { it.copy(picker = it.picker.copy(types = types, groups = groups, browsingType = null)) }

    /** The chosen exercise: a swap for today (FR-029) or the proposal of a change request. */
    fun pick(exercise: Exercise) {
        val key = _state.value.selectedKey ?: return
        when (_state.value.pickerPurpose) {
            PickerPurpose.SWAP -> change { it.swap(key, exercise) }
            PickerPurpose.REQUEST -> _state.update { it.copy(proposed = exercise) }
        }
    }

    /** Back to the search in the request sheet, to choose another exercise (006 FR-033). */
    fun clearProposed() = _state.update { it.copy(proposed = null) }

    /** Sends the change request immediately with the workout (FR-034 – FR-036). */
    @OptIn(ExperimentalUuidApi::class)
    fun sendRequest(reason: String) {
        val key = _state.value.selectedKey ?: return
        val proposed = _state.value.proposed ?: return
        val text = reason.trim()
        if (text.isEmpty() || text.length > TEXT_MAX || _state.value.requestSending) return
        val e = workout.exercise(key)
        _state.update { it.copy(requestSending = true, requestFailed = false) }
        viewModelScope.launch {
            val input = ChangeRequestInput(Uuid.random().toString(), workout.workoutId, e.plannedExerciseId, e.originalExerciseId, proposed.id, text)
            when (api.requestChange(input)) {
                is ApiResult.Success -> {
                    change { it.requestSent(key, SentRequest(proposed.name, text)) }
                    _state.update { it.copy(requestSending = false) }
                }
                else -> _state.update { it.copy(requestSending = false, requestFailed = true) }
            }
        }
    }

    // Finishing and discarding (FR-018 – FR-020, FR-032, FR-017a)

    fun finish() {
        val s = _state.value
        if (s.saving || s.blocked != null || !workout.anySetFilled) return
        if (!workout.saveableOn(today())) {
            _state.update { it.copy(blocked = Blocked.WEEK_CLOSED) }
            return
        }
        _state.update { it.copy(saving = true, saveFailed = false) }
        val input = workout.toInput(clock())
        viewModelScope.launch {
            val forClient = workout.loggingFor
            val result = if (forClient == null) api.saveOwn(workout.workoutId, input) else api.saveForClient(forClient.clientId, workout.workoutId, input)
            when {
                result is ApiResult.Success -> {
                    store.clear()
                    _state.update { it.copy(saving = false, savedLogId = result.value.id) }
                }
                result is ApiResult.Failure && result.status == 409 -> _state.update { it.copy(saving = false, blocked = Blocked.ALREADY_LOGGED) }
                result is ApiResult.Failure && result.fieldErrors.any { it.code == "LOG_DATE_INVALID" } ->
                    _state.update { it.copy(saving = false, blocked = Blocked.WEEK_CLOSED) }
                else -> _state.update { it.copy(saving = false, saveFailed = true) }
            }
        }
    }

    /** Ends the workout without saving anything (FR-032). */
    fun discard() {
        store.clear()
        _state.update { it.copy(ended = true) }
    }

    private fun change(update: (ActiveWorkout) -> ActiveWorkout) {
        val next = update(workout)
        _state.update { it.copy(workout = next) }
        if (!_state.value.ended && _state.value.savedLogId == null) store.save(next)
    }

    companion object {
        const val TEXT_MAX = 500

        /** A new log id for a workout started now. */
        @OptIn(ExperimentalUuidApi::class)
        fun newLogId(): String = Uuid.random().toString()
    }
}
