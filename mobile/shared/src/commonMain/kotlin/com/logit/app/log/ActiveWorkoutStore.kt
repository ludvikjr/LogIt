package com.logit.app.log

import com.logit.app.core.storage.SecureTextStore
import kotlinx.serialization.json.Json

/**
 * The workout in progress on the device, encrypted because the check-in is health data (006 FR-017,
 * research R4). One workout; a workout of another user is ignored.
 */
class ActiveWorkoutStore(private val store: SecureTextStore) {
    private val json = Json { ignoreUnknownKeys = true }

    fun load(userId: String): ActiveWorkout? {
        val text = store.read() ?: return null
        val workout = try {
            json.decodeFromString(ActiveWorkout.serializer(), text)
        } catch (_: Exception) {
            store.delete()
            return null
        }
        return workout.takeIf { it.userId == userId }
    }

    fun save(workout: ActiveWorkout) = store.write(json.encodeToString(ActiveWorkout.serializer(), workout))

    fun clear() = store.delete()
}
