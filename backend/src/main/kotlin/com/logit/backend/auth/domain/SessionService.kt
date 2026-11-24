package com.logit.backend.auth.domain

import com.logit.backend.auth.persistence.AuthToken
import com.logit.backend.auth.persistence.AuthTokenRepository
import com.logit.backend.auth.persistence.TokenType
import com.logit.backend.auth.persistence.UserAccount
import com.logit.backend.auth.persistence.UserAccountRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Duration
import java.util.UUID

/** A resolved session: who is logged in and with which session token. */
data class AuthenticatedSession(val user: UserAccount, val sessionId: UUID)

/**
 * Device logins as opaque bearer tokens with a sliding 30-day expiry (FR-005, FR-024,
 * research R2, data-model.md `auth_token`).
 */
@Service
class SessionService(
    private val tokens: AuthTokenRepository,
    private val users: UserAccountRepository,
    private val clock: Clock,
) {
    /** Creates a session and returns the token; only its hash is stored. */
    @Transactional
    fun create(userId: UUID): String {
        val now = clock.instant()
        val token = SecureTokens.generate()
        tokens.insert(
            AuthToken(
                id = UUID.randomUUID(),
                userId = userId,
                type = TokenType.SESSION,
                tokenHash = SecureTokens.hash(token),
                createdAt = now,
                expiresAt = now.plus(LIFETIME),
            ),
        )
        return token
    }

    /**
     * Resolves a bearer token to a session if it is valid and the account is active with a role
     * (data-model.md `user_account.role_id`, 002 `user_account.status`). Moves the expiry forward at most once per hour.
     */
    @Transactional
    fun authenticate(token: String): AuthenticatedSession? {
        val now = clock.instant()
        val session = tokens.findByTokenHashAndType(SecureTokens.hash(token), TokenType.SESSION) ?: return null
        if (!session.isValidAt(now)) return null
        val user = users.findByIdOrNull(session.userId)?.takeIf { it.canSignIn } ?: return null
        if (Duration.between(now, session.expiresAt) < LIFETIME.minus(REFRESH_INTERVAL)) {
            session.expiresAt = now.plus(LIFETIME) // managed entity, flushed on commit
        }
        return AuthenticatedSession(user, session.id)
    }

    @Transactional
    fun revoke(sessionId: UUID) = tokens.revoke(sessionId, clock.instant())

    @Transactional
    fun revokeAll(userId: UUID) = tokens.revokeAllValid(userId, TokenType.SESSION, clock.instant())

    companion object {
        val LIFETIME: Duration = Duration.ofDays(30)
        val REFRESH_INTERVAL: Duration = Duration.ofHours(1)
    }
}
