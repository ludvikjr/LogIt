package com.logit.app.auth

import com.logit.app.core.network.ApiClient
import com.logit.app.core.network.ApiResult
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.http.HttpMethod
import kotlinx.serialization.Serializable

/** `CurrentUser` from contracts/auth-api.yaml. */
@Serializable
data class CurrentUser(
    val id: String,
    val email: String,
    val firstName: String,
    val lastName: String,
    val role: String,
    val ownTrainingEnabled: Boolean,
) {
    val isCoach: Boolean get() = role == "COACH"
}

@Serializable
data class SessionResponse(val token: String, val user: CurrentUser) {
    override fun toString() = "SessionResponse(token=***, user=${user.id})"
}

@Serializable
data class SignupRequest(
    val firstName: String,
    val lastName: String,
    val email: String,
    val password: String,
    val ownTrainingEnabled: Boolean,
    val consentVersion: String?,
    val healthDataConsent: Boolean,
) {
    override fun toString() = "SignupRequest(email=$email, password=***)"
}

@Serializable
data class LegalInfo(val version: String, val privacyUrl: String)

@Serializable
data class EmailResponse(val email: String)

@Serializable
private data class LoginBody(val email: String, val password: String)

@Serializable
private data class EmailBody(val email: String)

@Serializable
private data class TokenBody(val token: String)

@Serializable
private data class CompleteBody(val token: String, val newPassword: String)

/** Endpoints of contracts/auth-api.yaml. Tokens are sent only in headers or bodies, never in URLs. */
interface AuthApi {
    suspend fun legal(): ApiResult<LegalInfo>
    suspend fun signup(request: SignupRequest): ApiResult<SessionResponse>
    suspend fun login(email: String, password: String): ApiResult<SessionResponse>
    suspend fun me(sessionToken: String): ApiResult<CurrentUser>
    suspend fun logout(sessionToken: String): ApiResult<Unit>
    suspend fun requestPasswordReset(email: String): ApiResult<Unit>
    suspend fun verifyResetToken(token: String): ApiResult<EmailResponse>
    suspend fun completePasswordReset(token: String, newPassword: String): ApiResult<EmailResponse>
    suspend fun resendResetLink(token: String): ApiResult<Unit>
}

class KtorAuthApi(private val client: ApiClient) : AuthApi {
    override suspend fun legal() = client.call<LegalInfo> { method = HttpMethod.Get; url("legal") }

    override suspend fun signup(request: SignupRequest) =
        client.call<SessionResponse> { method = HttpMethod.Post; url("auth/signup"); setBody(request) }

    override suspend fun login(email: String, password: String) =
        client.call<SessionResponse> { method = HttpMethod.Post; url("auth/login"); setBody(LoginBody(email, password)) }

    override suspend fun me(sessionToken: String) =
        client.call<CurrentUser> { method = HttpMethod.Get; url("me"); bearerAuth(sessionToken) }

    override suspend fun logout(sessionToken: String) =
        client.call<Unit> { method = HttpMethod.Post; url("auth/logout"); bearerAuth(sessionToken) }

    override suspend fun requestPasswordReset(email: String) =
        client.call<Unit> { method = HttpMethod.Post; url("auth/password-reset"); setBody(EmailBody(email)) }

    override suspend fun verifyResetToken(token: String) =
        client.call<EmailResponse> { method = HttpMethod.Post; url("auth/password-reset/verify"); setBody(TokenBody(token)) }

    override suspend fun completePasswordReset(token: String, newPassword: String) =
        client.call<EmailResponse> {
            method = HttpMethod.Post
            url("auth/password-reset/complete")
            setBody(CompleteBody(token, newPassword))
        }

    override suspend fun resendResetLink(token: String) =
        client.call<Unit> { method = HttpMethod.Post; url("auth/password-reset/resend"); setBody(TokenBody(token)) }
}
