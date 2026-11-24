package com.logit.app.testing

import com.logit.app.auth.AuthApi
import com.logit.app.auth.CurrentUser
import com.logit.app.auth.EmailResponse
import com.logit.app.auth.LegalInfo
import com.logit.app.auth.SessionResponse
import com.logit.app.auth.SignupRequest
import com.logit.app.core.network.ApiResult
import com.logit.app.core.session.SessionStore
import com.logit.app.core.session.StoredSession

val coach = CurrentUser("c1", "david@example.com", "David", "Cerny", "COACH", ownTrainingEnabled = false)
val client = CurrentUser("u1", "jana@example.com", "Jana", "Nova", "CLIENT", ownTrainingEnabled = false)

class InMemorySessionStore(var stored: StoredSession? = null) : SessionStore {
    override fun load() = stored
    override fun save(session: StoredSession) { stored = session }
    override fun clear() { stored = null }
}

/** Configurable fake of the API; every call is recorded. */
class FakeAuthApi : AuthApi {
    val calls = mutableListOf<String>()
    var lastSignup: SignupRequest? = null

    var legalResult: ApiResult<LegalInfo> = ApiResult.Success(LegalInfo("2026-11-v1", "https://x/terms", "https://x/privacy"))
    var signupResult: ApiResult<SessionResponse> = ApiResult.Success(SessionResponse("token-1", coach))
    var loginResult: ApiResult<SessionResponse> = ApiResult.Success(SessionResponse("token-1", coach))
    var meResult: ApiResult<CurrentUser> = ApiResult.Success(coach)
    var logoutResult: ApiResult<Unit> = ApiResult.Success(Unit)
    var resetRequestResult: ApiResult<Unit> = ApiResult.Success(Unit)
    var verifyResult: ApiResult<EmailResponse> = ApiResult.Success(EmailResponse("david@example.com"))
    var completeResult: ApiResult<EmailResponse> = ApiResult.Success(EmailResponse("david@example.com"))
    var resendResult: ApiResult<Unit> = ApiResult.Success(Unit)

    override suspend fun legal() = legalResult.also { calls += "legal" }
    override suspend fun signup(request: SignupRequest) = signupResult.also { calls += "signup"; lastSignup = request }
    override suspend fun login(email: String, password: String) = loginResult.also { calls += "login:$email" }
    override suspend fun me(sessionToken: String) = meResult.also { calls += "me" }
    override suspend fun logout(sessionToken: String) = logoutResult.also { calls += "logout" }
    override suspend fun requestPasswordReset(email: String) = resetRequestResult.also { calls += "reset:$email" }
    override suspend fun verifyResetToken(token: String) = verifyResult.also { calls += "verify" }
    override suspend fun completePasswordReset(token: String, newPassword: String) = completeResult.also { calls += "complete" }
    override suspend fun resendResetLink(token: String) = resendResult.also { calls += "resend" }
}
