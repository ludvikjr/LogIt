package com.logit.app.profile

import com.logit.app.core.network.ApiClient
import com.logit.app.core.network.ApiResult
import com.logit.app.core.session.SessionManager
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.url
import io.ktor.http.HttpMethod
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

// Models of 009 contracts/profile-api.yaml.

@Serializable
data class ProfileCoach(val firstName: String)

@Serializable
data class ProfileBlock(val id: String, val name: String)

@Serializable
data class ClientProfile(
    val firstName: String,
    val clientSince: LocalDate,
    val coach: ProfileCoach? = null,
    val currentBlock: ProfileBlock? = null,
    /** The details entered at activation (012 FR-001). */
    val details: ClientDetails? = null,
)

@Serializable
data class CoachProfile(
    val firstName: String,
    val lastName: String,
    val coachSince: LocalDate,
    val clients: Int = 0,
    val blocksRunning: Int = 0,
    val reviewed: Int = 0,
)

/** Endpoints of 009 contracts/profile-api.yaml, called with the current session. */
interface ProfileApi {
    suspend fun myProfile(): ApiResult<ClientProfile>
    suspend fun coachProfile(): ApiResult<CoachProfile>
}

/** A `401` ends the session on this device, which shows the login screen (001 research R11). */
class KtorProfileApi(private val client: ApiClient, private val sessions: SessionManager) : ProfileApi {

    override suspend fun myProfile() = authorized<ClientProfile> {
        client.call { method = HttpMethod.Get; url("me/profile"); bearerAuth(it) }
    }

    override suspend fun coachProfile() = authorized<CoachProfile> {
        client.call { method = HttpMethod.Get; url("coach/profile"); bearerAuth(it) }
    }

    private suspend fun <T> authorized(block: suspend (String) -> ApiResult<T>): ApiResult<T> {
        val token = sessions.session.value?.token ?: return ApiResult.Failure(401, "UNAUTHENTICATED")
        return block(token).also { if (it is ApiResult.Failure && it.status == 401) sessions.clear() }
    }
}
