package com.logit.app.coach

import com.logit.app.auth.CurrentUser
import com.logit.app.block.PlanStatus
import com.logit.app.core.network.ApiClient
import com.logit.app.core.network.ApiResult
import com.logit.app.core.session.SessionManager
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.http.HttpMethod
import kotlinx.serialization.Serializable

/** `InviteRequest` from contracts/invites-api.yaml. */
@Serializable
data class InviteRequest(val firstName: String, val lastName: String, val email: String)

/** Invite states of the client list (contracts/invites-api.yaml `InvitedClient.status`). */
object InviteStatus {
    const val PENDING = "PENDING"
    const val EXPIRED = "EXPIRED"
    const val NEW_INVITE_REQUESTED = "NEW_INVITE_REQUESTED"
}

/** `InvitedClient` from contracts/invites-api.yaml; timestamps are ISO-8601 strings. */
@Serializable
data class InvitedClient(
    val clientId: String,
    val firstName: String,
    val lastName: String,
    val email: String,
    val sentAt: String,
    val expiresAt: String,
    val status: String,
    val newInviteRequestedAt: String? = null,
) {
    val canResend: Boolean get() = status != InviteStatus.PENDING
}

/** 004 `ActiveClient`: 002 fields with the plan status. */
@Serializable
data class ActiveClient(val clientId: String, val firstName: String, val lastName: String, val plan: PlanStatus? = null)

/** 004 `CoachClients`: [ownTraining] is the coach themself when own training is on. */
@Serializable
data class CoachClients(
    val invites: List<InvitedClient> = emptyList(),
    val active: List<ActiveClient> = emptyList(),
    val ownTraining: ActiveClient? = null,
)

/** Coach endpoints of contracts/invites-api.yaml, called with the current session. */
interface CoachApi {
    suspend fun invite(request: InviteRequest): ApiResult<InvitedClient>
    suspend fun resend(clientId: String, request: InviteRequest): ApiResult<InvitedClient>
    suspend fun clients(): ApiResult<CoachClients>

    /** Turns own training on for the logged-in coach (003 contracts/own-training-api.yaml). */
    suspend fun enableOwnTraining(): ApiResult<CurrentUser>
}

/** A `401` ends the session on this device, which shows the login screen (001 research R11). */
class KtorCoachApi(private val client: ApiClient, private val sessions: SessionManager) : CoachApi {

    override suspend fun invite(request: InviteRequest) = authorized<InvitedClient> {
        client.call { method = HttpMethod.Post; url("coach/invites"); bearerAuth(it); setBody(request) }
    }

    override suspend fun resend(clientId: String, request: InviteRequest) = authorized<InvitedClient> {
        client.call { method = HttpMethod.Post; url("coach/invites/$clientId/resend"); bearerAuth(it); setBody(request) }
    }

    override suspend fun clients() = authorized<CoachClients> {
        client.call { method = HttpMethod.Get; url("coach/clients"); bearerAuth(it) }
    }

    override suspend fun enableOwnTraining() = authorized<CurrentUser> {
        client.call { method = HttpMethod.Put; url("coach/own-training"); bearerAuth(it) }
    }

    private suspend fun <T> authorized(block: suspend (String) -> ApiResult<T>): ApiResult<T> {
        val token = sessions.session.value?.token ?: return ApiResult.Failure(401, "UNAUTHENTICATED")
        return block(token).also { if (it is ApiResult.Failure && it.status == 401) sessions.clear() }
    }
}
