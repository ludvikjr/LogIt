package com.logit.backend.auth.domain

import com.logit.backend.auth.persistence.LoginThrottleRepository
import com.logit.backend.auth.persistence.UserAccount
import com.logit.backend.auth.persistence.UserAccountRepository
import com.logit.backend.auth.persistence.findState
import com.logit.backend.auth.persistence.saveState
import com.logit.backend.common.api.ApiException
import com.logit.backend.common.api.ProblemCode
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import java.time.Clock

data class LoginResult(val user: UserAccount, val sessionToken: String) {
    override fun toString() = "LoginResult(userId=${user.id}, sessionToken=***)"
}

/**
 * Login with email and password (UC10 main flow, FR-001 – FR-008). Not transactional as a
 * whole on purpose: a failed attempt must be recorded even though the request fails.
 */
@Service
class LoginService(
    private val users: UserAccountRepository,
    private val throttles: LoginThrottleRepository,
    private val sessions: SessionService,
    private val passwordEncoder: PasswordEncoder,
    private val clock: Clock,
) {
    /** Hash checked for unknown emails, so the response time does not reveal account existence. */
    private val dummyHash: String = requireNotNull(passwordEncoder.encode("logit-timing-equalizer"))

    fun login(rawEmail: String, password: String): LoginResult {
        val email = EmailNormalizer.normalize(rawEmail)
        val now = clock.instant()

        val state = throttles.findState(email)
        LoginThrottle.lockRemaining(state, now)?.let { remaining ->
            val seconds = (remaining.toMillis() + 999) / 1000
            throw ApiException(
                HttpStatus.TOO_MANY_REQUESTS,
                ProblemCode.TOO_MANY_ATTEMPTS,
                headers = mapOf("Retry-After" to seconds.toString()),
            )
        }

        val user = users.findByEmail(email)
        val passwordMatches = passwordEncoder.matches(password, user?.passwordHash ?: dummyHash)
        // An account without a role answers like invalid credentials (data-model.md user_account.role_id).
        if (user == null || !passwordMatches || user.role == null) {
            throttles.saveState(LoginThrottle.afterFailure(state, email, now))
            throw ApiException(HttpStatus.UNAUTHORIZED, ProblemCode.INVALID_CREDENTIALS)
        }

        if (state != null) throttles.deleteByEmail(email)
        return LoginResult(user, sessions.create(user.id))
    }
}
