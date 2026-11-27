package com.logit.app.plan

import com.logit.app.block.Amount
import com.logit.app.block.AmountUnit
import com.logit.app.block.Rpe
import com.logit.app.block.SupersetInput
import com.logit.app.block.WeekStatus
import com.logit.app.block.Weight
import com.logit.app.core.network.ApiClient
import com.logit.app.core.network.ApiResult
import com.logit.app.core.session.SessionManager
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.url
import io.ktor.http.HttpMethod
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

// Models of 005 contracts/plan-api.yaml: the caller's own plan as a client.

@Serializable
data class Coach(val firstName: String)

@Serializable
data class WorkoutSummary(
    val id: String,
    val name: String,
    val position: Int,
    val durationMinutes: Int? = null,
    val exerciseCount: Int,
    val supersetCount: Int,
    /** Logged in the current week (006 research R7). */
    val doneThisWeek: Boolean = false,
    val completedOn: LocalDate? = null,
    val logId: String? = null,
    val loggedByCoach: Boolean = false,
    /** Coach feedback on the log of the current week (007 FR-037). */
    val hasFeedback: Boolean = false,
)

/** Values of `ClientBlock.status`. */
object BlockStatus {
    const val CURRENT = "CURRENT"
    const val UPCOMING = "UPCOMING"
    const val FINISHED = "FINISHED"
}

/** Values of `WeekStatus.status`. */
object WeekState {
    const val PAST = "PAST"
    const val CURRENT = "CURRENT"
    const val UPCOMING = "UPCOMING"
    const val FINISHED = "FINISHED"
}

@Serializable
data class ClientBlock(
    val id: String,
    val name: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val weeks: Int,
    val status: String,
    val currentWeek: Int? = null,
    val weekOverview: List<WeekStatus> = emptyList(),
    val workouts: List<WorkoutSummary> = emptyList(),
)

@Serializable
data class Plan(
    val today: LocalDate,
    val coach: Coach,
    val currentBlock: ClientBlock? = null,
    val nextBlock: ClientBlock? = null,
)

@Serializable
data class BlockContext(val id: String, val name: String, val startDate: LocalDate, val status: String, val currentWeek: Int? = null, val weeks: Int = 1)

@Serializable
data class ClientExercise(
    val id: String,
    val exerciseName: String,
    val supersetId: String? = null,
    val sets: Int,
    val unit: AmountUnit,
    val amount: Amount,
    val rpe: Rpe? = null,
    val weight: Weight? = null,
    val note: String? = null,
    /** Library exercise of the plan (needed to log and swap it, 006). */
    val exerciseId: String = "",
)

@Serializable
data class ClientWorkout(
    val id: String,
    val name: String,
    val durationMinutes: Int? = null,
    val block: BlockContext,
    val coach: Coach,
    val supersets: List<SupersetInput> = emptyList(),
    val exercises: List<ClientExercise> = emptyList(),
    /** Logged in the current week; "Start workout" only when false (006 FR-001). */
    val doneThisWeek: Boolean = false,
    val logId: String? = null,
)

/** Endpoints of 005 contracts/plan-api.yaml, called with the current session. */
interface PlanApi {
    suspend fun plan(): ApiResult<Plan>
    suspend fun block(blockId: String): ApiResult<ClientBlock>
    suspend fun workout(workoutId: String): ApiResult<ClientWorkout>
}

/** A `401` ends the session on this device, which shows the login screen (001 research R11). */
class KtorPlanApi(private val client: ApiClient, private val sessions: SessionManager) : PlanApi {

    override suspend fun plan() = authorized<Plan> {
        client.call { method = HttpMethod.Get; url("me/plan"); bearerAuth(it) }
    }

    override suspend fun block(blockId: String) = authorized<ClientBlock> {
        client.call { method = HttpMethod.Get; url("me/blocks/$blockId"); bearerAuth(it) }
    }

    override suspend fun workout(workoutId: String) = authorized<ClientWorkout> {
        client.call { method = HttpMethod.Get; url("me/workouts/$workoutId"); bearerAuth(it) }
    }

    private suspend fun <T> authorized(block: suspend (String) -> ApiResult<T>): ApiResult<T> {
        val token = sessions.session.value?.token ?: return ApiResult.Failure(401, "UNAUTHENTICATED")
        return block(token).also { if (it is ApiResult.Failure && it.status == 401) sessions.clear() }
    }
}
