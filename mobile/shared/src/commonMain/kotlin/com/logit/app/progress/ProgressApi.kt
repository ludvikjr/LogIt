package com.logit.app.progress

import com.logit.app.block.AmountUnit
import com.logit.app.block.WeightMode
import com.logit.app.core.network.ApiClient
import com.logit.app.core.network.ApiResult
import com.logit.app.core.session.SessionManager
import com.logit.app.plan.ClientBlock
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.url
import io.ktor.http.HttpMethod
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import kotlin.time.Instant

// Models of 008 contracts/progress-api.yaml.

@Serializable
data class FinishedBlock(
    val id: String,
    val name: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val weeks: Int,
    val done: Int,
    val planned: Int,
)

@Serializable
data class ClientProgress(
    val since: LocalDate? = null,
    val workoutsDone: Int = 0,
    val blocksFinished: Int = 0,
    val averageCompletion: Int = 0,
    val blocks: List<FinishedBlock> = emptyList(),
)

@Serializable
data class Goal(val kg: Double, val mode: WeightMode)

@Serializable
data class SessionSet(val number: Int, val amount: Double, val weightKg: Double? = null)

@Serializable
data class TopSet(val amount: Double, val weightKg: Double? = null)

@Serializable
data class Session(
    val logId: String,
    val date: LocalDate,
    val sets: List<SessionSet> = emptyList(),
    val actualRpe: Int? = null,
    val topSet: TopSet,
    val estimatedOneRepMax: Int? = null,
    val personalRecord: Boolean = false,
)

@Serializable
data class ExerciseProgress(
    val exerciseId: String,
    val exerciseName: String,
    val unit: AmountUnit,
    val goal: Goal? = null,
    val blockStarts: List<LocalDate> = emptyList(),
    val sessions: List<Session> = emptyList(),
)

@Serializable
data class WeekBar(val start: LocalDate, val workouts: Int, val current: Boolean = false)

@Serializable
data class ClientCompletion(val clientId: String, val firstName: String, val lastName: String, val done: Int, val planned: Int, val weeks: Int)

@Serializable
data class PersonalRecord(
    val clientId: String,
    val clientFirstName: String,
    val exerciseId: String,
    val exerciseName: String,
    val date: LocalDate,
    val unit: AmountUnit,
    val amount: Double,
    val weightKg: Double? = null,
    val gain: Double? = null,
)

@Serializable
data class CoachProgress(
    val month: String,
    val done: Int = 0,
    val planned: Int = 0,
    val activeClients: Int = 0,
    val newRecords: Int = 0,
    /** 010 FR-017. */
    val videosReviewed: Int = 0,
    val weeks: List<WeekBar> = emptyList(),
    val clients: List<ClientCompletion> = emptyList(),
    val records: List<PersonalRecord> = emptyList(),
)

@Serializable
data class ActivityEntry(
    val type: String,
    val logId: String,
    val clientId: String,
    val clientFirstName: String,
    val workoutName: String,
    val at: Instant,
    val exerciseName: String? = null,
    val originalExerciseName: String? = null,
    val comment: String? = null,
    val actualRpe: Int? = null,
    val exerciseCount: Int? = null,
    /** 010 FR-018: videos of an `UPLOADED` item. */
    val videoCount: Int? = null,
    val reviewState: String = "NONE",
) {
    val hasReview: Boolean get() = reviewState != "NONE"

    override fun toString() = "ActivityEntry(type=$type, log=$logId)"
}

@Serializable
data class Activity(val total: Int = 0, val items: List<ActivityEntry> = emptyList())

/** Endpoints of 008 contracts/progress-api.yaml, called with the current session. */
interface ProgressApi {
    suspend fun myProgress(): ApiResult<ClientProgress>
    suspend fun exerciseProgress(exerciseId: String, clientId: String?, plannedExerciseId: String?): ApiResult<ExerciseProgress>
    suspend fun coachProgress(): ApiResult<CoachProgress>
    suspend fun activity(limit: Int?): ApiResult<Activity>
    suspend fun blockHistory(blockId: String): ApiResult<ClientBlock>
}

/** A `401` ends the session on this device, which shows the login screen (001 research R11). */
class KtorProgressApi(private val client: ApiClient, private val sessions: SessionManager) : ProgressApi {

    override suspend fun myProgress() = authorized<ClientProgress> {
        client.call { method = HttpMethod.Get; url("me/progress"); bearerAuth(it) }
    }

    override suspend fun exerciseProgress(exerciseId: String, clientId: String?, plannedExerciseId: String?) = authorized<ExerciseProgress> {
        val base = if (clientId == null) "me/exercises/$exerciseId/progress" else "coach/clients/$clientId/exercises/$exerciseId/progress"
        client.call { method = HttpMethod.Get; url(base + (plannedExerciseId?.let { "?plannedExerciseId=$it" } ?: "")); bearerAuth(it) }
    }

    override suspend fun coachProgress() = authorized<CoachProgress> {
        client.call { method = HttpMethod.Get; url("coach/progress"); bearerAuth(it) }
    }

    override suspend fun activity(limit: Int?) = authorized<Activity> {
        client.call { method = HttpMethod.Get; url("coach/activity" + (limit?.let { "?limit=$it" } ?: "")); bearerAuth(it) }
    }

    override suspend fun blockHistory(blockId: String) = authorized<ClientBlock> {
        client.call { method = HttpMethod.Get; url("coach/blocks/$blockId/history"); bearerAuth(it) }
    }

    private suspend fun <T> authorized(block: suspend (String) -> ApiResult<T>): ApiResult<T> {
        val token = sessions.session.value?.token ?: return ApiResult.Failure(401, "UNAUTHENTICATED")
        return block(token).also { if (it is ApiResult.Failure && it.status == 401) sessions.clear() }
    }
}
