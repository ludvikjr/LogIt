package com.logit.app.invite

import com.logit.app.auth.SessionResponse
import com.logit.app.core.network.ApiClient
import com.logit.app.core.network.ApiResult
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.http.HttpMethod
import kotlinx.serialization.Serializable

/** Link states of `/invites/verify` (contracts/invites-api.yaml, FR-017). */
object LinkState {
    const val VALID = "VALID"
    const val EXPIRED = "EXPIRED"
    const val USED = "USED"
    const val REPLACED = "REPLACED"
    const val UNKNOWN = "UNKNOWN"
}

@Serializable
data class InviteInfo(
    val coachFirstName: String,
    val firstName: String,
    val lastName: String,
    val email: String,
    val expiresAt: String,
)

@Serializable
data class VerifyResponse(val status: String, val coachFirstName: String? = null, val invite: InviteInfo? = null)

/** `ActivationRequest` from contracts/invites-api.yaml. Never logged. */
@Serializable
data class ActivationRequest(
    val token: String,
    val password: String,
    val firstName: String,
    val lastName: String,
    val dateOfBirth: String,
    val heightCm: Int,
    val weightKg: Double,
    val phone: String?,
    val consentVersion: String,
    val healthDataConsent: Boolean,
) {
    override fun toString() = "ActivationRequest(token=***, password=***, details=***)"
}

@Serializable
private data class TokenBody(val token: String)

/** Public invite endpoints of contracts/invites-api.yaml. Tokens are sent only in bodies. */
interface InviteApi {
    suspend fun verify(token: String): ApiResult<VerifyResponse>
    suspend fun activate(request: ActivationRequest): ApiResult<SessionResponse>
    suspend fun requestNew(token: String): ApiResult<Unit>
}

class KtorInviteApi(private val client: ApiClient) : InviteApi {
    override suspend fun verify(token: String) =
        client.call<VerifyResponse> { method = HttpMethod.Post; url("invites/verify"); setBody(TokenBody(token)) }

    override suspend fun activate(request: ActivationRequest) =
        client.call<SessionResponse> { method = HttpMethod.Post; url("invites/activate"); setBody(request) }

    override suspend fun requestNew(token: String) =
        client.call<Unit> { method = HttpMethod.Post; url("invites/request-new"); setBody(TokenBody(token)) }
}
