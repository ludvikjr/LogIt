package com.logit.app.block

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.logit.app.core.network.ApiResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.time.Clock

/** Where the exercise picker puts the chosen exercise. */
sealed interface PickerTarget {
    /** The workout open in the workout editor. */
    data object Editor : PickerTarget

    /** A workout of a copied block in the adjustment overview (US5). */
    data class Copy(val workoutId: String) : PickerTarget
}

data class PickerState(
    val target: PickerTarget = PickerTarget.Editor,
    /** The exercise being replaced (US4), or null when adding. */
    val replacing: DraftExercise? = null,
    val search: String = "",
    val browsingType: ExerciseType? = null,
    val types: Set<ExerciseType> = emptySet(),
    val groups: Set<MuscleGroup> = emptySet(),
)

data class BlockEditorState(
    val loading: Boolean = true,
    val loadFailed: Boolean = false,
    val clientName: String = "",
    /** The client's details for the "Client" row; null for the own training (012 FR-007). */
    val clientDetails: com.logit.app.profile.ClientDetails? = null,
    val draft: BlockDraft? = null,
    val weekOverview: List<WeekStatus> = emptyList(),
    val errors: DraftErrors = DraftErrors(),
    val saving: Boolean = false,
    val saveFailed: Boolean = false,
    /** Set once the block is saved; the screen then leaves the flow. */
    val saved: Boolean = false,
    val library: List<Exercise>? = null,
    val libraryFailed: Boolean = false,
    /** The workout open in the workout editor (a working copy until it is confirmed). */
    val workout: DraftWorkout? = null,
    val workoutIsNew: Boolean = false,
    val workoutError: String? = null,
    val workoutExerciseErrors: Map<String, String> = emptyMap(),
    val workoutMismatch: Set<String> = emptySet(),
    val picker: PickerState = PickerState(),
) {
    val canDecreaseWeeks: Boolean get() = draft != null && draft.weeks > draft.minWeeks
    val canIncreaseWeeks: Boolean get() = draft != null && draft.weeks < BlockDraft.MAX_WEEKS
}

/**
 * The block flow (UC02, 004 research R10): one view model shared by the block form, the workout
 * editor, the library sheets and the adjustment overview. The draft is saved only when the coach
 * confirms the block; nothing is lost when saving fails (FR-027, FR-032).
 */
class BlockEditorViewModel(
    private val api: BlockApi,
    private val library: ExerciseLibrary,
    val clientId: String,
    private val blockId: String? = null,
    private val copy: Boolean = false,
    private val today: () -> LocalDate = { Clock.System.todayIn(TimeZone.currentSystemDefault()) },
) : ViewModel() {
    private val _state = MutableStateFlow(BlockEditorState())
    val state: StateFlow<BlockEditorState> = _state.asStateFlow()

    private var original: BlockDraft? = null
    private var workoutOriginal: DraftWorkout? = null
    private var showErrors = false

    init {
        load()
    }

    fun load() {
        _state.update { it.copy(loading = true, loadFailed = false) }
        viewModelScope.launch {
            val detail = (api.clientDetail(clientId) as? ApiResult.Success)?.value
            val draft = detail?.let { buildDraft(it) }
            if (detail == null || draft == null) {
                _state.update { it.copy(loading = false, loadFailed = true) }
                return@launch
            }
            original = draft.first
            _state.update {
                it.copy(loading = false, clientName = detail.firstName, clientDetails = detail.details, draft = draft.first, weekOverview = draft.second)
            }
            loadLibrary()
        }
    }

    private suspend fun buildDraft(detail: ClientDetail): Pair<BlockDraft, List<WeekStatus>>? {
        val start = maxOf(detail.plan.suggestedStartDate, today())
        return when {
            blockId != null -> (api.block(blockId) as? ApiResult.Success)?.value?.let { BlockDraft.fromBlock(it, today = today()) to it.weekOverview }
            copy -> {
                val latest = detail.plan.latestBlock ?: return null
                (api.block(latest.id) as? ApiResult.Success)?.value?.let { BlockDraft.fromBlock(it).copyAsNew(clientId, start) to emptyList() }
            }
            else -> BlockDraft(id = BlockDraft.newId(), clientId = clientId, mode = DraftMode.NEW, startDate = start, minStartDate = start) to emptyList()
        }
    }

    fun loadLibrary() {
        viewModelScope.launch {
            val exercises = library.load()
            _state.update { it.copy(library = exercises, libraryFailed = exercises == null) }
        }
    }

    /** Leaving would lose changes (FR-032a). */
    val hasUnsavedChanges: Boolean get() = _state.value.draft != original && !_state.value.saved

    val workoutHasChanges: Boolean get() = _state.value.workout != workoutOriginal

    // Block data

    fun onName(value: String) = updateDraft { it.withName(value) }

    fun onStartDate(value: LocalDate) = updateDraft { it.withStartDate(value) }

    fun onWeeks(delta: Int) = updateDraft { it.withWeeks(it.weeks + delta) }

    // Workout editor

    fun newWorkout() = openWorkout(BlockDraft.newWorkout(), isNew = true)

    fun editWorkout(workoutId: String) {
        _state.value.draft?.workout(workoutId)?.let { openWorkout(it, isNew = false) }
    }

    private fun openWorkout(workout: DraftWorkout, isNew: Boolean) {
        workoutOriginal = workout
        val errors = _state.value.errors
        _state.update {
            it.copy(
                workout = workout,
                workoutIsNew = isNew,
                workoutError = null,
                workoutExerciseErrors = workout.exercises.mapNotNull { e -> errors.exerciseErrors[e.id]?.let { m -> e.id to m } }.toMap(),
                workoutMismatch = errors.supersetMismatch.filter { s -> workout.rounds.containsKey(s) }.toSet(),
            )
        }
    }

    fun onWorkoutName(value: String) = updateWorkout { it.copy(name = value) }

    /** Digits only; an empty field clears the duration (005 FR-026). */
    fun onWorkoutDuration(value: String) {
        val digits = value.filter { it.isDigit() }.take(3)
        updateWorkout { it.copy(durationMinutes = digits.toIntOrNull()) }
    }

    fun updateExercise(exerciseId: String, change: (Prescription) -> Prescription) = updateWorkout { it.updatePrescription(exerciseId, change) }

    fun linkWithNext(index: Int) = updateWorkout { it.linkWithNext(index) }

    fun setRounds(supersetId: String, rounds: Int) = updateWorkout { it.setRounds(supersetId, rounds) }

    fun unlink(supersetId: String) = updateWorkout { it.unlink(supersetId) }

    fun deleteExercise(exerciseId: String) = updateWorkout { it.deleteExercise(exerciseId) }

    /** Confirms the workout into the draft when it has a name and an exercise (FR-020). */
    fun confirmWorkout(): Boolean {
        val workout = _state.value.workout ?: return false
        val error = BlockRules.validateWorkout(workout)
        val exerciseErrors = workoutExerciseErrors(workout)
        if (error != null || exerciseErrors.first.isNotEmpty()) {
            _state.update { it.copy(workoutError = error, workoutExerciseErrors = exerciseErrors.first, workoutMismatch = exerciseErrors.second) }
            return false
        }
        updateDraft { draft -> if (_state.value.workoutIsNew) draft.addWorkout(workout) else draft.replaceWorkout(workout) }
        closeWorkout()
        return true
    }

    fun closeWorkout() {
        workoutOriginal = null
        _state.update { it.copy(workout = null, workoutError = null, workoutExerciseErrors = emptyMap(), workoutMismatch = emptySet()) }
    }

    private fun workoutExerciseErrors(workout: DraftWorkout): Pair<Map<String, String>, Set<String>> {
        val errors = BlockRules.validate(BlockDraft(id = "", clientId = "", mode = DraftMode.NEW, name = "x", startDate = today(), workouts = listOf(workout)))
        return errors.exerciseErrors to errors.supersetMismatch
    }

    // Exercise picker (FR-011 – FR-014, FR-033)

    fun openPicker(target: PickerTarget, replacing: DraftExercise? = null) =
        _state.update { it.copy(picker = PickerState(target = target, replacing = replacing)) }

    fun onSearch(value: String) = _state.update { it.copy(picker = it.picker.copy(search = value, browsingType = null)) }

    fun browseType(type: ExerciseType?) = _state.update { it.copy(picker = it.picker.copy(browsingType = type, search = "")) }

    fun applyFilter(types: Set<ExerciseType>, groups: Set<MuscleGroup>) =
        _state.update { it.copy(picker = it.picker.copy(types = types, groups = groups, browsingType = null)) }

    /** Exercises the picker lists now: search results, a browsed type or the filter result. */
    fun pickerResults(state: BlockEditorState = _state.value): List<Exercise>? {
        val all = state.library ?: return null
        val p = state.picker
        val filtered = ExerciseLibrary.filter(all, p.browsingType?.let(::setOf) ?: p.types, p.groups)
        return ExerciseLibrary.search(filtered, p.search)
    }

    val pickerShowsResults: Boolean
        get() = _state.value.picker.let { it.search.isNotBlank() || it.browsingType != null || it.types.isNotEmpty() || it.groups.isNotEmpty() }

    fun pick(exercise: Exercise) {
        val picker = _state.value.picker
        val replacing = picker.replacing
        when (val target = picker.target) {
            PickerTarget.Editor -> updateWorkout { w ->
                if (replacing != null) w.replaceExercise(replacing.id, exercise) else w.addExercise(exercise)
            }
            is PickerTarget.Copy -> updateDraftWorkout(target.workoutId) { w ->
                if (replacing != null) w.replaceExercise(replacing.id, exercise) else w.addExercise(exercise, markAsNew = true)
            }
        }
    }

    // Adjustment overview of a copy (US5)

    fun adjust(workoutId: String, exerciseId: String, what: Adjustment, direction: Int) =
        updateDraftWorkout(workoutId) { it.updatePrescription(exerciseId) { p -> p.adjust(what, direction) } }

    fun updateCopiedExercise(workoutId: String, exerciseId: String, change: (Prescription) -> Prescription) =
        updateDraftWorkout(workoutId) { it.updatePrescription(exerciseId, change) }

    fun removeFromCopy(workoutId: String, exerciseId: String) {
        val removedCopied = _state.value.draft?.workout(workoutId)?.exercises?.firstOrNull { it.id == exerciseId }?.origin != null
        updateDraft { d ->
            val w = d.workout(workoutId) ?: return@updateDraft d
            d.replaceWorkout(w.deleteExercise(exerciseId)).copy(removedFromCopy = d.removedFromCopy + if (removedCopied) 1 else 0)
        }
    }

    fun linkInCopy(workoutId: String, index: Int) = updateDraftWorkout(workoutId) { it.linkWithNext(index) }

    // Saving (FR-026, FR-027, FR-032)

    fun save() {
        val draft = _state.value.draft ?: return
        if (_state.value.saving) return
        showErrors = true
        val errors = BlockRules.validate(draft)
        if (!errors.isEmpty) {
            _state.update { it.copy(errors = errors, saveFailed = false) }
            return
        }
        _state.update { it.copy(saving = true, saveFailed = false, errors = DraftErrors()) }
        viewModelScope.launch {
            val result = if (draft.mode == DraftMode.EDIT) api.update(draft.toInput()) else api.create(clientId, draft.toInput())
            when (result) {
                is ApiResult.Success -> {
                    original = draft
                    _state.update { it.copy(saving = false, saved = true) }
                }
                is ApiResult.Failure -> _state.update {
                    val mapped = when {
                        result.status == 422 -> BlockRules.fromServer(draft, result.fieldErrors)
                        result.code == "BLOCK_FINISHED" -> DraftErrors(general = BlockTexts.BLOCK_FINISHED)
                        result.code == "BLOCK_EXISTS" -> DraftErrors()
                        else -> DraftErrors(general = BlockTexts.SOMETHING_WENT_WRONG)
                    }
                    if (result.code == "BLOCK_EXISTS") it.copy(saving = false, saved = true) else it.copy(saving = false, errors = mapped)
                }
                ApiResult.NetworkError -> _state.update { it.copy(saving = false, saveFailed = true) }
            }
        }
    }

    private fun updateDraft(change: (BlockDraft) -> BlockDraft) {
        _state.update { s ->
            val draft = s.draft?.let(change) ?: return@update s
            s.copy(draft = draft, errors = if (showErrors) BlockRules.validate(draft) else s.errors)
        }
    }

    private fun updateDraftWorkout(workoutId: String, change: (DraftWorkout) -> DraftWorkout) =
        updateDraft { d -> d.workout(workoutId)?.let { d.replaceWorkout(change(it)) } ?: d }

    private fun updateWorkout(change: (DraftWorkout) -> DraftWorkout) {
        _state.update { s ->
            val workout = s.workout?.let(change) ?: return@update s
            val refresh = s.workoutError != null || s.workoutExerciseErrors.isNotEmpty()
            if (!refresh) return@update s.copy(workout = workout)
            val (exerciseErrors, mismatch) = workoutExerciseErrors(workout)
            s.copy(workout = workout, workoutError = BlockRules.validateWorkout(workout), workoutExerciseErrors = exerciseErrors, workoutMismatch = mismatch)
        }
    }
}
