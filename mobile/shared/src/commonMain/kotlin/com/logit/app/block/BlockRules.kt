package com.logit.app.block

import com.logit.app.core.network.FieldError

/** Errors of a draft found before saving or returned by the server (9a, 9b, FR-020). */
data class DraftErrors(
    val name: String? = null,
    val startDate: String? = null,
    val weeks: String? = null,
    val workouts: String? = null,
    /** By workout id. */
    val workoutErrors: Map<String, String> = emptyMap(),
    /** By planned exercise id. */
    val exerciseErrors: Map<String, String> = emptyMap(),
    /** Superset ids whose exercises do not match the rounds (9b). */
    val supersetMismatch: Set<String> = emptySet(),
    val general: String? = null,
) {
    val isEmpty: Boolean
        get() = name == null && startDate == null && weeks == null && workouts == null && workoutErrors.isEmpty() &&
            exerciseErrors.isEmpty() && supersetMismatch.isEmpty() && general == null
}

/**
 * The same rules as the backend validator (004 contracts/blocks-api.yaml, data-model.md), checked
 * in the app so that errors show without a request. The backend stays authoritative.
 */
object BlockRules {
    const val NAME_MAX_LENGTH = 100
    const val NOTE_MAX_LENGTH = 500

    /** 005 data-model.md `workout.duration_minutes`. */
    val DURATION_MINUTES = 5..300

    fun validate(draft: BlockDraft): DraftErrors {
        val name = draft.name.trim()
        val workoutErrors = mutableMapOf<String, String>()
        val exerciseErrors = mutableMapOf<String, String>()
        val mismatch = mutableSetOf<String>()
        for (w in draft.workouts) {
            validateWorkout(w)?.let { workoutErrors[w.id] = it }
            for (e in w.exercises) {
                valueError(e.prescription)?.let { exerciseErrors[e.id] = it }
                val rounds = e.supersetId?.let { w.rounds[it] }
                if (rounds != null && e.prescription.sets != rounds) {
                    exerciseErrors[e.id] = BlockTexts.setsMismatch(rounds)
                    mismatch += e.supersetId
                }
            }
        }
        return DraftErrors(
            name = when {
                name.isEmpty() -> BlockTexts.NAME_REQUIRED
                name.length > NAME_MAX_LENGTH -> BlockTexts.NAME_TOO_LONG
                else -> null
            },
            weeks = if (draft.weeks !in 1..BlockDraft.MAX_WEEKS) BlockTexts.WEEKS_OUT_OF_RANGE else null,
            workouts = if (draft.workouts.isEmpty()) BlockTexts.WORKOUT_REQUIRED else null,
            workoutErrors = workoutErrors,
            exerciseErrors = exerciseErrors,
            supersetMismatch = mismatch,
        )
    }

    /** FR-020: a workout needs a name and at least one exercise. */
    fun validateWorkout(w: DraftWorkout): String? = when {
        w.name.trim().isEmpty() -> BlockTexts.WORKOUT_NAME_REQUIRED
        w.name.trim().length > NAME_MAX_LENGTH -> BlockTexts.NAME_TOO_LONG
        w.exercises.isEmpty() -> BlockTexts.WORKOUT_EXERCISE_REQUIRED
        w.durationMinutes != null && w.durationMinutes !in DURATION_MINUTES -> BlockTexts.DURATION_OUT_OF_RANGE
        else -> null
    }

    /** Value ranges of data-model.md `planned_exercise`. */
    fun valueError(p: Prescription): String? {
        val decimals = if (p.unit == AmountUnit.MIN || p.unit == AmountUnit.KM) 2 else 0
        fun validAmount(v: Double) = v > 0 && v <= 99_999.99 && hasAtMostDecimals(v, decimals)
        val amountOk = validAmount(p.amountMin) && (p.amountMax == null || (validAmount(p.amountMax) && p.amountMax > p.amountMin))
        val rpeOk = p.rpeMin == null && p.rpeMax == null ||
            p.rpeMin != null && p.rpeMin in 1..10 && (p.rpeMax == null || (p.rpeMax in 1..10 && p.rpeMax > p.rpeMin))
        val weightOk = p.weightKg == null || (p.weightKg in 0.0..999.9 && hasAtMostDecimals(p.weightKg, 1))
        return when {
            p.sets !in 1..BlockDraft.MAX_COUNT -> BlockTexts.SETS_OUT_OF_RANGE
            !amountOk -> BlockTexts.amountInvalid(p.unit)
            !rpeOk -> BlockTexts.RPE_INVALID
            !weightOk -> BlockTexts.WEIGHT_INVALID
            p.note.length > NOTE_MAX_LENGTH -> BlockTexts.NOTE_TOO_LONG
            else -> null
        }
    }

    /** Maps server field errors (e.g. `workouts[1].exercises[2].sets`) onto the draft. */
    fun fromServer(draft: BlockDraft, errors: List<FieldError>): DraftErrors {
        var result = DraftErrors()
        val path = Regex("""^workouts\[(\d+)](?:\.exercises\[(\d+)])?""")
        for (error in errors) {
            val match = path.find(error.field)
            val workout = match?.groupValues?.get(1)?.toIntOrNull()?.let { draft.workouts.getOrNull(it) }
            val exercise = match?.groupValues?.get(2)?.toIntOrNull()?.let { workout?.exercises?.getOrNull(it) }
            val message = if (error.field.endsWith(".durationMinutes")) BlockTexts.DURATION_OUT_OF_RANGE else BlockTexts.forCode(error.code)
            result = when {
                exercise != null -> {
                    val mismatch = if (error.code == "SUPERSET_SETS_MISMATCH") setOfNotNull(exercise.supersetId) else emptySet()
                    val text = if (error.code == "SUPERSET_SETS_MISMATCH") BlockTexts.setsMismatch(workout!!.rounds[exercise.supersetId] ?: 0) else message
                    result.copy(exerciseErrors = result.exerciseErrors + (exercise.id to text), supersetMismatch = result.supersetMismatch + mismatch)
                }
                workout != null -> result.copy(workoutErrors = result.workoutErrors + (workout.id to message))
                error.field == "name" -> result.copy(name = message)
                error.field == "startDate" -> result.copy(startDate = message)
                error.field == "weeks" -> result.copy(weeks = message)
                error.field == "workouts" -> result.copy(workouts = message)
                else -> result.copy(general = message)
            }
        }
        return result
    }

    private fun hasAtMostDecimals(value: Double, decimals: Int): Boolean {
        var scaled = value
        repeat(decimals) { scaled *= 10 }
        return kotlin.math.abs(scaled - kotlin.math.round(scaled)) < 1e-6
    }
}
