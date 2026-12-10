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
    /** Sent with the saved log (007 FR-035). */
    val changeRequest: ChangeRequestInput? = null,
    /** 010 research R3: videos uploaded during the workout. */
    val videos: List<com.logit.app.video.LoggedVideoInput> = emptyList(),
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
    /** 010: videos with signed playback URLs. */
    val videos: List<com.logit.app.video.Video> = emptyList(),
    /** 013 FR-007: the change request sent with the exercise, pending or answered. */
    val changeRequest: com.logit.app.feedback.ChangeRequest? = null,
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
    /** The coach's feedback for the summary entry (007 FR-024); null without any. */
    val feedback: FeedbackSummary? = null,
    /** 013 research R1: the first name of the block's coach, for the coach note. */
    val coachFirstName: String = "",
)

/** 007 `FeedbackSummary`: `COMMENTED` before the overall feedback, `REVIEWED` with it. */
@Serializable
data class FeedbackSummary(val state: String, val coachFirstName: String, val commentCount: Int) {
    val reviewed: Boolean get() = state == "REVIEWED"
}

/** `WORKOUT_LOGGED` (006) or `WORKOUT_REVIEWED` (007 FR-022) item of recent activity. */
@Serializable
data class ActivityItem(
    val type: String,
    val logId: String,
    val date: LocalDate,
    val workoutName: String,
    val durationSeconds: Int = 0,
    val exerciseCount: Int = 0,
    val loggedByCoach: Boolean = false,
    val loggedByName: String = "",
    val coachName: String = "",
    val commentCount: Int = 0,
    val isNew: Boolean = false,
) {
    val reviewed: Boolean get() = type == REVIEWED || type == VIDEO_REVIEWED

    companion object {
        const val REVIEWED = "WORKOUT_REVIEWED"

        /** 010 FR-016: "{coach} reviewed your video". */
        const val VIDEO_REVIEWED = "VIDEO_REVIEWED"
    }
}

/** A change request sent with the log (007 contracts/feedback-api.yaml `ChangeRequestInput`). */
@Serializable
data class ChangeRequestInput(val proposedExerciseId: String, val reason: String) {
    override fun toString() = "ChangeRequestInput(proposed=$proposedExerciseId)"
}

/** Endpoints of 006 contracts/logging-api.yaml, called with the current session. */
interface LogApi {
    suspend fun saveOwn(workoutId: String, input: WorkoutLogInput): ApiResult<WorkoutLog>
    suspend fun saveForClient(clientId: String, workoutId: String, input: WorkoutLogInput): ApiResult<WorkoutLog>
    suspend fun ownLog(logId: String): ApiResult<WorkoutLog>
    suspend fun clientLog(logId: String): ApiResult<WorkoutLog>
    suspend fun activity(): ApiResult<List<ActivityItem>>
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

    private suspend fun <T> authorized(block: suspend (String) -> ApiResult<T>): ApiResult<T> {
        val token = sessions.session.value?.token ?: return ApiResult.Failure(401, "UNAUTHENTICATED")
        return block(token).also { if (it is ApiResult.Failure && it.status == 401) sessions.clear() }
    }
}
