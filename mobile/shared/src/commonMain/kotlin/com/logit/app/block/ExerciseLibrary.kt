package com.logit.app.block

import com.logit.app.core.network.ApiResult
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The exercise library, loaded once per session and searched locally (004 research R2): search
 * by name ignoring case and diacritics, filter by types and muscle groups (any selected type AND
 * any selected group; an empty selection matches everything).
 */
class ExerciseLibrary(private val api: BlockApi) {
    private val mutex = Mutex()
    private var cached: List<Exercise>? = null

    /** The library, or null when it cannot be loaded (FR-011a); a later call retries. */
    suspend fun load(): List<Exercise>? = mutex.withLock {
        cached ?: when (val result = api.exercises()) {
            is ApiResult.Success -> result.value.sortedBy { it.name.lowercase() }.also { cached = it }
            else -> null
        }
    }

    /** Forgets the library, e.g. after logout. */
    fun clear() {
        cached = null
    }

    companion object {
        fun search(exercises: List<Exercise>, text: String): List<Exercise> {
            val needle = fold(text.trim())
            return if (needle.isEmpty()) exercises else exercises.filter { fold(it.name).contains(needle) }
        }

        fun filter(exercises: List<Exercise>, types: Set<ExerciseType>, groups: Set<MuscleGroup>): List<Exercise> =
            exercises.filter { e ->
                (types.isEmpty() || e.type in types) && (groups.isEmpty() || e.muscleGroups.any { it in groups })
            }

        fun countByType(exercises: List<Exercise>): Map<ExerciseType, Int> = exercises.groupingBy { it.type }.eachCount()

        /** Lowercase without diacritics, so "rumunsky" finds "Rumunský" and "Dead" finds "dead". */
        fun fold(text: String): String = buildString(text.length) {
            for (c in text.lowercase()) append(DIACRITICS[c] ?: c)
        }

        private val DIACRITICS: Map<Char, Char> = mapOf(
            'á' to 'a', 'ä' to 'a', 'à' to 'a', 'â' to 'a', 'č' to 'c', 'ç' to 'c', 'ď' to 'd', 'é' to 'e', 'ě' to 'e', 'ë' to 'e',
            'è' to 'e', 'ê' to 'e', 'í' to 'i', 'ï' to 'i', 'î' to 'i', 'ľ' to 'l', 'ĺ' to 'l', 'ň' to 'n', 'ñ' to 'n', 'ó' to 'o',
            'ö' to 'o', 'ô' to 'o', 'ř' to 'r', 'ŕ' to 'r', 'š' to 's', 'ť' to 't', 'ú' to 'u', 'ů' to 'u', 'ü' to 'u', 'ý' to 'y',
            'ž' to 'z', '’' to '\'',
        )
    }
}
