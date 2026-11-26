package com.logit.app.log

import com.logit.app.block.Amount
import com.logit.app.block.AmountUnit
import com.logit.app.block.Rpe
import com.logit.app.block.Weight
import com.logit.app.core.network.ApiClient
import com.logit.app.core.network.ApiResult
import com.logit.app.core.session.SessionManager
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.http.HttpMethod
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import kotlin.time.Instant

// Models of 006 contracts/logging-api.yaml.

@Serializable
data class LogPrescription(
    val sets: Int,
    val unit: AmountUnit,
    val amount: Amount,
    val rpe: Rpe? = null,
    val weight: Weight? = null,
    val note: String? = null,
)

@Serializable
data class LoggedSet(val number: Int, val amount: Double, val weightKg: Double? = null)

@Serializable
data class LoggedExerciseInput(
    val plannedExerciseId: String? = null,
    val supersetKey: String? = null,
    val supersetRounds: Int? = null,
    val originalExerciseId: String,
    val exerciseId: String,
    val prescription: LogPrescription,
    val sets: List<LoggedSet>,
    val feedbackComment: String? = null,
    val actualRpe: Int? = null,
)

/** Health data (006 FR-006): never printed. Every answer is optional, the check-in can be skipped (FR-005). */
@Serializable
data class CheckIn(val sleepHours: Double? = null, val pain: String? = null, val otherFactors: String? = null) {
    val isEmpty: Boolean get() = sleepHours == null && pain == null && otherFactors == null

    override fun toString() = "CheckIn(***)"
}

@Serializable
data class WorkoutLogInput(
    val id: String,
    val date: LocalDate,
    val startedAt: Instant,
    val finishedAt: Instant,
    val durationSeconds: Int,
    val durationManual: Boolean,
    val checkIn: CheckIn,
    val exercises: List<LoggedExerciseInput>,
)

@Serializable
data class LoggedExercise(
    val id: String,
    val plannedExerciseId: String? = null,
    val supersetKey: String? = null,
    val supersetRounds: Int? = null,
    val originalExerciseId: String,
    val originalExerciseName: String,
    val exerciseId: String,
    val exerciseName: String,
    val swapped: Boolean = false,
    val prescription: LogPrescription,
    val sets: List<LoggedSet> = emptyList(),
    val feedbackComment: String? = null,
    val actualRpe: Int? = null,
)

@Serializable
data class WeekProgress(val number: Int, val startDate: LocalDate, val endDate: LocalDate, val done: Int, val planned: Int)

@Serializable
data class WorkoutLog(
    val id: String,
    val clientId: String,
    val workoutId: String,
    val workoutName: String,
    val blockId: String,
    val date: LocalDate,
    val startedAt: Instant,
    val finishedAt: Instant,
    val durationSeconds: Int,
    val durationManual: Boolean = false,
    val loggedByCoach: Boolean = false,
    val loggedByName: String = "",
    val checkIn: CheckIn,
    val exercises: List<LoggedExercise> = emptyList(),
    val week: WeekProgress,
)

@Serializable
data class ActivityItem(
    val type: String,
    val logId: String,
    val date: LocalDate,
    val workoutName: String,
    val durationSeconds: Int,
    val exerciseCount: Int,
    val loggedByCoach: Boolean = false,
    val loggedByName: String = "",
)

@Serializable
data class ChangeRequestInput(
    val id: String,
    val workoutId: String,
    val plannedExerciseId: String? = null,
    val originalExerciseId: String,
    val proposedExerciseId: String,
    val reason: String,
)

@Serializable
data class ChangeRequest(
    val id: String,
    val workoutId: String,
    val proposedExerciseId: String,
    val proposedExerciseName: String,
    val reason: String,
    val status: String,
)

/** Endpoints of 006 contracts/logging-api.yaml, called with the current session. */
interface LogApi {
    suspend fun saveOwn(workoutId: String, input: WorkoutLogInput): ApiResult<WorkoutLog>
    suspend fun saveForClient(clientId: String, workoutId: String, input: WorkoutLogInput): ApiResult<WorkoutLog>
    suspend fun ownLog(logId: String): ApiResult<WorkoutLog>
    suspend fun clientLog(logId: String): ApiResult<WorkoutLog>
    suspend fun activity(): ApiResult<List<ActivityItem>>
    suspend fun requestChange(input: ChangeRequestInput): ApiResult<ChangeRequest>
}

/** A `401` ends the session on this device, which shows the login screen (001 research R11). */
class KtorLogApi(private val client: ApiClient, private val sessions: SessionManager) : LogApi {

    override suspend fun saveOwn(workoutId: String, input: WorkoutLogInput) = authorized<WorkoutLog> {
        client.call { method = HttpMethod.Post; url("me/workouts/$workoutId/logs"); bearerAuth(it); setBody(input) }
    }

    override suspend fun saveForClient(clientId: String, workoutId: String, input: WorkoutLogInput) = authorized<WorkoutLog> {
        client.call { method = HttpMethod.Post; url("coach/clients/$clientId/workouts/$workoutId/logs"); bearerAuth(it); setBody(input) }
    }

    override suspend fun ownLog(logId: String) = authorized<WorkoutLog> {
        client.call { method = HttpMethod.Get; url("me/logs/$logId"); bearerAuth(it) }
    }

    override suspend fun clientLog(logId: String) = authorized<WorkoutLog> {
        client.call { method = HttpMethod.Get; url("coach/logs/$logId"); bearerAuth(it) }
    }

    override suspend fun activity() = authorized<List<ActivityItem>> {
        client.call { method = HttpMethod.Get; url("me/activity"); bearerAuth(it) }
    }

    override suspend fun requestChange(input: ChangeRequestInput) = authorized<ChangeRequest> {
        client.call { method = HttpMethod.Post; url("me/change-requests"); bearerAuth(it); setBody(input) }
    }

    private suspend fun <T> authorized(block: suspend (String) -> ApiResult<T>): ApiResult<T> {
        val token = sessions.session.value?.token ?: return ApiResult.Failure(401, "UNAUTHENTICATED")
        return block(token).also { if (it is ApiResult.Failure && it.status == 401) sessions.clear() }
    }
}
