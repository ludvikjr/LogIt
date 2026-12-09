package com.logit.app.block

import com.logit.app.core.network.ApiClient
import com.logit.app.core.network.ApiResult
import com.logit.app.core.session.SessionManager
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.http.HttpMethod
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

/** Models of 004 contracts/blocks-api.yaml. Dates are local dates (`YYYY-MM-DD`). */
enum class ExerciseType { COMPOUND, ISOLATION, CALISTHENICS, CONDITIONING, POWER, MOBILITY }

enum class MuscleGroup { CHEST, BACK, SHOULDERS, BICEPS, TRICEPS, QUADS, HAMSTRINGS, GLUTES, CALVES, CORE, FULL_BODY }

/** Unit of the amount per set (FR-015). */
enum class AmountUnit { REPS, S, MIN, M, KM, KCAL }

enum class WeightMode { GOAL, CAP }

@Serializable
data class Exercise(
    val id: String,
    val name: String,
    val type: ExerciseType,
    val equipment: String,
    val muscles: String,
    val muscleGroups: List<MuscleGroup> = emptyList(),
)

@Serializable
data class BlockSummary(
    val id: String,
    val name: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val weeks: Int,
    val workoutCount: Int,
    val currentWeek: Int? = null,
    val workoutsLeft: Int? = null,
)

/** Values of `PlanStatus.attention` (004 research R8). */
object Attention {
    const val NONE = "NONE"
    const val ENDING = "ENDING"
    const val ENDED = "ENDED"
}

@Serializable
data class PlanStatus(
    val currentBlock: BlockSummary? = null,
    val nextBlock: BlockSummary? = null,
    val latestBlock: BlockSummary? = null,
    val suggestedStartDate: LocalDate,
    val attention: String = Attention.NONE,
)

@Serializable
data class ClientDetail(
    val clientId: String,
    val firstName: String,
    val lastName: String,
    val self: Boolean,
    val plan: PlanStatus,
    val thisWeek: ThisWeek? = null,
    /** Finished blocks, newest first (008 FR-018). */
    val pastBlocks: List<com.logit.app.progress.FinishedBlock> = emptyList(),
    /** The client's details entered at activation; null for the own training (012 FR-005). */
    val details: com.logit.app.profile.ClientDetails? = null,
)

@Serializable
data class Amount(val min: Double, val max: Double? = null)

@Serializable
data class Rpe(val min: Int, val max: Int? = null)

@Serializable
data class Weight(val kg: Double, val mode: WeightMode)

@Serializable
data class PlannedExerciseInput(
    val id: String,
    val exerciseId: String,
    val supersetId: String? = null,
    val sets: Int,
    val unit: AmountUnit,
    val amount: Amount,
    val rpe: Rpe? = null,
    val weight: Weight? = null,
    val note: String? = null,
)

@Serializable
data class SupersetInput(val id: String, val rounds: Int)

@Serializable
data class WorkoutInput(
    val id: String,
    val name: String,
    val supersets: List<SupersetInput>,
    val exercises: List<PlannedExerciseInput>,
    /** Expected duration in minutes, 5–300 (005 FR-026). */
    val durationMinutes: Int? = null,
)

@Serializable
data class BlockInput(val id: String, val name: String, val startDate: LocalDate, val weeks: Int, val workouts: List<WorkoutInput>)

@Serializable
data class PlannedExercise(
    val id: String,
    val exerciseId: String,
    val exercise: Exercise,
    val supersetId: String? = null,
    val sets: Int,
    val unit: AmountUnit,
    val amount: Amount,
    val rpe: Rpe? = null,
    val weight: Weight? = null,
    val note: String? = null,
)

@Serializable
data class Workout(
    val id: String,
    val name: String,
    val supersets: List<SupersetInput> = emptyList(),
    val exercises: List<PlannedExercise> = emptyList(),
    val durationMinutes: Int? = null,
)

@Serializable
data class WeekStatus(
    val number: Int,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val done: Int,
    val planned: Int,
    val status: String,
    /** Logged workouts of the week (006). */
    val logs: List<LogRef> = emptyList(),
)

@Serializable
data class LogRef(
    val workoutId: String,
    val logId: String,
    val date: LocalDate,
    val loggedByCoach: Boolean = false,
    val hasFeedback: Boolean = false,
    /** `NONE`, `WAITING` or `REVIEWED` (007 FR-029, 008 FR-006). */
    val reviewState: String = "NONE",
) {
    /** The coach opens the review instead of the summary. */
    val hasReview: Boolean get() = reviewState != "NONE"
}

@Serializable
data class ThisWeekWorkout(
    val id: String,
    val name: String,
    val position: Int,
    val completedOn: LocalDate? = null,
    val logId: String? = null,
    val loggedByCoach: Boolean = false,
    /** `NONE`, `WAITING` or `REVIEWED`: waiting and reviewed workouts open the review (007 FR-029). */
    val reviewState: String = "NONE",
) {
    val hasReview: Boolean get() = reviewState != "NONE"
}

/** "This week" of the coach's client detail (006 FR-037). */
@Serializable
data class ThisWeek(val number: Int, val startDate: LocalDate, val endDate: LocalDate, val done: Int, val planned: Int, val workouts: List<ThisWeekWorkout> = emptyList())

@Serializable
data class Block(
    val id: String,
    val clientId: String,
    val name: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val weeks: Int,
    val status: String,
    val workouts: List<Workout> = emptyList(),
    val weekOverview: List<WeekStatus> = emptyList(),
)

/** Block endpoints of 004 contracts/blocks-api.yaml, called with the current session. */
interface BlockApi {
    suspend fun exercises(): ApiResult<List<Exercise>>
    suspend fun clientDetail(clientId: String): ApiResult<ClientDetail>
    suspend fun block(blockId: String): ApiResult<Block>
    suspend fun create(clientId: String, input: BlockInput): ApiResult<Block>
    suspend fun update(input: BlockInput): ApiResult<Block>
}

/** A `401` ends the session on this device, which shows the login screen (001 research R11). */
class KtorBlockApi(private val client: ApiClient, private val sessions: SessionManager) : BlockApi {

    override suspend fun exercises() = authorized<List<Exercise>> {
        client.call { method = HttpMethod.Get; url("exercises"); bearerAuth(it) }
    }

    override suspend fun clientDetail(clientId: String) = authorized<ClientDetail> {
        client.call { method = HttpMethod.Get; url("coach/clients/$clientId"); bearerAuth(it) }
    }

    override suspend fun block(blockId: String) = authorized<Block> {
        client.call { method = HttpMethod.Get; url("coach/blocks/$blockId"); bearerAuth(it) }
    }

    override suspend fun create(clientId: String, input: BlockInput) = authorized<Block> {
        client.call { method = HttpMethod.Post; url("coach/clients/$clientId/blocks"); bearerAuth(it); setBody(input) }
    }

    override suspend fun update(input: BlockInput) = authorized<Block> {
        client.call { method = HttpMethod.Put; url("coach/blocks/${input.id}"); bearerAuth(it); setBody(input) }
    }

    private suspend fun <T> authorized(block: suspend (String) -> ApiResult<T>): ApiResult<T> {
        val token = sessions.session.value?.token ?: return ApiResult.Failure(401, "UNAUTHENTICATED")
        return block(token).also { if (it is ApiResult.Failure && it.status == 401) sessions.clear() }
    }
}
