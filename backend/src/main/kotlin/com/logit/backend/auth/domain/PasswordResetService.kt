package com.logit.backend.auth.domain

import com.logit.backend.auth.mail.PasswordResetEmail
import com.logit.backend.auth.persistence.AuthToken
import com.logit.backend.auth.persistence.AuthTokenRepository
import com.logit.backend.auth.persistence.TokenType
import com.logit.backend.auth.persistence.UserAccount
import com.logit.backend.auth.persistence.UserAccountRepository
import com.logit.backend.common.api.ApiException
import com.logit.backend.common.api.FieldError
import com.logit.backend.common.api.ProblemCode
import com.logit.backend.common.api.ValidationException
import com.logit.backend.mail.MailService
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Duration
import java.util.UUID

/**
 * Password reset (UC10 3a, FR-020 – FR-023, data-model.md "Password reset token"). Responses
 * never reveal whether an account exists for an email.
 */
@Service
class PasswordResetService(
    private val users: UserAccountRepository,
    private val tokens: AuthTokenRepository,
    private val sessions: SessionService,
    private val passwordPolicy: PasswordPolicy,
    private val passwordEncoder: PasswordEncoder,
    private val resetEmail: PasswordResetEmail,
    private val mail: MailService,
    private val clock: Clock,
) {

    /** Sends a link if an account exists; otherwise does nothing (FR-021). */
    @Transactional
    fun request(rawEmail: String) {
        val email = EmailNormalizer.normalize(rawEmail)
        if (!EmailNormalizer.isValid(email)) throw ValidationException(listOf(FieldError("email", ProblemCode.EMAIL_INVALID)))
        users.findByEmail(email)?.takeIf { it.canSignIn }?.let(::issue)
    }

    /** Returns the account email for a valid token (UC10 3a.4). */
    @Transactional(readOnly = true)
    fun verify(token: String): String = users.findByIdOrNull(validToken(token).userId)?.email ?: throw linkInvalid()

    /**
     * Sets a new password (UC10 3a.5 – 3a.6). A policy violation keeps the token valid; success
     * uses the token and ends all sessions of the account. Returns the account email.
     */
    @Transactional
    fun complete(token: String, newPassword: String): String {
        val resetToken = validToken(token)
        passwordPolicy.violation(newPassword)?.let { throw ValidationException(listOf(FieldError("newPassword", it.code))) }
        val user = users.findByIdOrNull(resetToken.userId)?.takeIf { it.canSignIn } ?: throw linkInvalid()
        val now = clock.instant()
        if (tokens.markUsed(resetToken.id, now) != 1) throw linkInvalid()
        user.passwordHash = requireNotNull(passwordEncoder.encode(newPassword)) // managed entity
        user.passwordChangedAt = now
        sessions.revokeAll(user.id)
        return user.email
    }

    /** Sends a new link for the account of an expired or used token (FR-022a). */
    @Transactional
    fun resend(token: String) {
        val known = tokens.findByTokenHashAndType(SecureTokens.hash(token), TokenType.PASSWORD_RESET) ?: return
        users.findByIdOrNull(known.userId)?.takeIf { it.canSignIn }?.let(::issue)
    }

    private fun issue(user: UserAccount) {
        val now = clock.instant()
        tokens.revokeAllValid(user.id, TokenType.PASSWORD_RESET, now)
        val token = SecureTokens.generate()
        tokens.insert(
            AuthToken(
                id = UUID.randomUUID(),
                userId = user.id,
                type = TokenType.PASSWORD_RESET,
                tokenHash = SecureTokens.hash(token),
                createdAt = now,
                expiresAt = now.plus(LIFETIME),
            ),
        )
        mail.send(resetEmail.build(user, token))
    }

    private fun validToken(token: String): AuthToken =
        tokens.findByTokenHashAndType(SecureTokens.hash(token), TokenType.PASSWORD_RESET)
            ?.takeIf { it.isValidAt(clock.instant()) }
            ?: throw linkInvalid()

    private fun linkInvalid() = ApiException(HttpStatus.GONE, ProblemCode.RESET_LINK_INVALID)

    companion object {
        val LIFETIME: Duration = Duration.ofHours(1)
    }
}
