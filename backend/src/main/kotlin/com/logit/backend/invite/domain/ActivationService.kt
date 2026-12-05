package com.logit.backend.invite.domain

import com.logit.backend.auth.domain.NameRules
import com.logit.backend.auth.domain.PasswordPolicy
import com.logit.backend.auth.domain.SecureTokens
import com.logit.backend.auth.domain.SessionService
import com.logit.backend.auth.persistence.AccountStatus
import com.logit.backend.auth.persistence.AuthTokenRepository
import com.logit.backend.auth.persistence.TermsConsent
import com.logit.backend.auth.persistence.TermsConsentRepository
import com.logit.backend.auth.persistence.TokenType
import com.logit.backend.auth.persistence.UserAccount
import com.logit.backend.auth.persistence.UserAccountRepository
import com.logit.backend.common.api.ApiException
import com.logit.backend.common.api.FieldError
import com.logit.backend.common.api.ProblemCode
import com.logit.backend.common.api.ValidationException
import com.logit.backend.common.config.LogItProperties
import com.logit.backend.invite.persistence.ClientDetails
import com.logit.backend.invite.persistence.ClientDetailsRepository
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.ZoneOffset
import java.util.UUID

data class ActivationCommand(
    val token: String,
    val password: String,
    val firstName: String,
    val lastName: String,
    val details: ClientDetailsInput,
    val consentVersion: String?,
    val healthDataConsent: Boolean,
) {
    override fun toString() = "ActivationCommand(token=***, password=***, details=***)"
}

data class ActivationResult(val user: UserAccount, val sessionToken: String) {
    override fun toString() = "ActivationResult(userId=${user.id}, sessionToken=***)"
}

/**
 * Activation of an invited client account in one transaction (UC01 4–6, FR-009 – FR-016,
 * research R3). Nothing is stored unless every value is valid; the link is used exactly once.
 */
@Service
class ActivationService(
    private val users: UserAccountRepository,
    private val tokens: AuthTokenRepository,
    private val details: ClientDetailsRepository,
    private val consents: TermsConsentRepository,
    private val sessions: SessionService,
    private val passwordPolicy: PasswordPolicy,
    private val passwordEncoder: PasswordEncoder,
    private val properties: LogItProperties,
    private val clock: Clock,
) {

    @Transactional
    fun activate(command: ActivationCommand): ActivationResult {
        val now = clock.instant()
        val token = command.token.takeIf { it.isNotBlank() }
            ?.let { tokens.findByTokenHashAndType(SecureTokens.hash(it), TokenType.INVITE) }
        val client = token?.let { users.findByIdOrNull(it.userId) }
        if (InviteState.link(client, token, now) != LinkState.VALID) throw linkInvalid()
        checkNotNull(client)

        val firstName = command.firstName.trim()
        val lastName = command.lastName.trim()
        val (valid, detailErrors) = ClientDetailsValidator.validate(command.details, now.atZone(ZoneOffset.UTC).toLocalDate())
        val errors = buildList<FieldError> {
            NameRules.error("firstName", firstName)?.let(::add)
            NameRules.error("lastName", lastName)?.let(::add)
            passwordPolicy.violation(command.password)?.let { add(FieldError("password", it.code)) }
            addAll(detailErrors)
            when (command.consentVersion) {
                null -> add(FieldError("consentVersion", ProblemCode.CONSENT_REQUIRED))
                properties.legal.version -> Unit
                else -> add(FieldError("consentVersion", ProblemCode.CONSENT_VERSION_OUTDATED))
            }
            if (!command.healthDataConsent) add(FieldError("healthDataConsent", ProblemCode.HEALTH_DATA_CONSENT_REQUIRED))
        }
        if (errors.isNotEmpty() || valid == null) throw ValidationException(errors)

        if (tokens.markUsed(token.id, now) != 1) throw linkInvalid() // concurrent activation
        client.apply {
            this.firstName = firstName
            this.lastName = lastName
            passwordHash = requireNotNull(passwordEncoder.encode(command.password))
            passwordChangedAt = now
            status = AccountStatus.ACTIVE
            activatedAt = now
            inviteRequestedAt = null
        }
        details.insert(ClientDetails(client.id, valid.dateOfBirth, valid.heightCm, valid.weightKg, valid.phone, now))
        consents.insert(TermsConsent(UUID.randomUUID(), client.id, properties.legal.version, now, healthDataConsent = true))
        return ActivationResult(client, sessions.create(client.id))
    }

    private fun linkInvalid() = ApiException(HttpStatus.GONE, ProblemCode.INVITE_LINK_INVALID)
}
