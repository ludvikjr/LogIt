package com.logit.app.feedback

import com.logit.app.core.network.ApiClient
import com.logit.app.core.network.ApiResult
import com.logit.app.core.session.SessionManager
import com.logit.app.log.WorkoutLog
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.http.HttpMethod
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable
import kotlin.time.Instant

// Models of 007 contracts/feedback-api.yaml. Texts of comments and feedback can describe health
// (FR-010), so `toString` never prints them.

@Serializable
data class TextInput(val id: String, val text: String) {
    override fun toString() = "TextInput(id=$id)"
}

@Serializable
data class ReviewListItem(
    val logId: String,
    val clientId: String,
    val clientFirstName: String,
    val clientLastName: String,
    val workoutName: String,
    val savedAt: Instant,
    val commentCount: Int = 0,
    val firstComment: String? = null,
    val firstCommentRpe: Int? = null,
    val reviewedAt: Instant? = null,
    /** 010 FR-010. */
    val videoCount: Int = 0,
    /** 013 FR-011: change requests of the log in any state. */
    val changeRequestCount: Int = 0,
) {
    val clientName: String get() = "$clientFirstName $clientLastName"

    override fun toString() = "ReviewListItem(log=$logId)"
}

@Serializable
data class ChangeRequest(
    val proposedExerciseId: String,
    val proposedExerciseName: String,
    val reason: String,
    val status: String,
    val answeredAt: Instant? = null,
) {
    val answered: Boolean get() = status == "ANSWERED"

    override fun toString() = "ChangeRequest(status=$status)"
}

@Serializable
data class CoachComment(val id: String, val logExerciseId: String, val text: String, val sentAt: Instant) {
    override fun toString() = "CoachComment(id=$id)"
}

@Serializable
data class OverallFeedback(val id: String, val text: String, val sentAt: Instant, val coachFirstName: String) {
    override fun toString() = "OverallFeedback(id=$id)"
}

@Serializable
data class ExerciseFeedback(
    val logExerciseId: String,
    val awaitingFeedback: Boolean = false,
    val clientComment: String? = null,
    val actualRpe: Int? = null,
    val changeRequest: ChangeRequest? = null,
    val coachComment: CoachComment? = null,
    /** 010 FR-011. */
    val videos: List<com.logit.app.video.Video> = emptyList(),
) {
    override fun toString() = "ExerciseFeedback(exercise=$logExerciseId)"
}

@Serializable
data class WorkoutReview(
    val log: WorkoutLog,
    val clientFirstName: String,
    val clientLastName: String,
    val savedAt: Instant,
    val state: String,
    val exercises: List<ExerciseFeedback> = emptyList(),
    val feedback: OverallFeedback? = null,
) {
    val reviewed: Boolean get() = state == "REVIEWED"
}

@Serializable
data class ClientExerciseFeedback(
    val logExerciseId: String,
    val label: String,
    val exerciseName: String,
    val awaitingFeedback: Boolean = false,
    val clientComment: String? = null,
    val actualRpe: Int? = null,
    val changeRequest: ChangeRequest? = null,
    val coachComment: CoachComment? = null,
    /** 010 FR-015. */
    val videos: List<com.logit.app.video.Video> = emptyList(),
) {
    override fun toString() = "ClientExerciseFeedback(exercise=$logExerciseId)"
}

@Serializable
data class ClientFeedback(
    val logId: String,
    val workoutName: String,
    val date: LocalDate,
    val coachFirstName: String,
    val feedback: OverallFeedback? = null,
    val exercises: List<ClientExerciseFeedback> = emptyList(),
)

/** Endpoints of 007 contracts/feedback-api.yaml, called with the current session. */
interface FeedbackApi {
    suspend fun reviews(waiting: Boolean): ApiResult<List<ReviewListItem>>
    suspend fun review(logId: String): ApiResult<WorkoutReview>
    suspend fun sendComment(logId: String, logExerciseId: String, input: TextInput): ApiResult<CoachComment>
    suspend fun sendFeedback(logId: String, input: TextInput): ApiResult<OverallFeedback>
    suspend fun clientFeedback(logId: String): ApiResult<ClientFeedback>
    suspend fun markSeen(logId: String): ApiResult<Unit>
}

/** A `401` ends the session on this device, which shows the login screen (001 research R11). */
class KtorFeedbackApi(private val client: ApiClient, private val sessions: SessionManager) : FeedbackApi {

    override suspend fun reviews(waiting: Boolean) = authorized<List<ReviewListItem>> {
        client.call { method = HttpMethod.Get; url("coach/reviews?state=${if (waiting) "WAITING" else "REVIEWED"}"); bearerAuth(it) }
    }

    override suspend fun review(logId: String) = authorized<WorkoutReview> {
        client.call { method = HttpMethod.Get; url("coach/logs/$logId/review"); bearerAuth(it) }
    }

    override suspend fun sendComment(logId: String, logExerciseId: String, input: TextInput) = authorized<CoachComment> {
        client.call { method = HttpMethod.Post; url("coach/logs/$logId/exercises/$logExerciseId/comment"); bearerAuth(it); setBody(input) }
    }

    override suspend fun sendFeedback(logId: String, input: TextInput) = authorized<OverallFeedback> {
        client.call { method = HttpMethod.Post; url("coach/logs/$logId/feedback"); bearerAuth(it); setBody(input) }
    }

    override suspend fun clientFeedback(logId: String) = authorized<ClientFeedback> {
        client.call { method = HttpMethod.Get; url("me/logs/$logId/feedback"); bearerAuth(it) }
    }

    override suspend fun markSeen(logId: String) = authorized<Unit> {
        client.call<Unit> { method = HttpMethod.Post; url("me/logs/$logId/feedback/seen"); bearerAuth(it) }
    }

    private suspend fun <T> authorized(block: suspend (String) -> ApiResult<T>): ApiResult<T> {
        val token = sessions.session.value?.token ?: return ApiResult.Failure(401, "UNAUTHENTICATED")
        return block(token).also { if (it is ApiResult.Failure && it.status == 401) sessions.clear() }
    }
}
