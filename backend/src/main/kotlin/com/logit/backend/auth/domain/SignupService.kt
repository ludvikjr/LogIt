package com.logit.backend.auth.domain

import com.logit.backend.auth.persistence.Role
import com.logit.backend.auth.persistence.TermsConsent
import com.logit.backend.auth.persistence.TermsConsentRepository
import com.logit.backend.auth.persistence.UserAccount
import com.logit.backend.auth.persistence.UserAccountRepository
import com.logit.backend.auth.persistence.UserRoleRepository
import com.logit.backend.auth.persistence.require
import com.logit.backend.common.api.ApiException
import com.logit.backend.common.api.FieldError
import com.logit.backend.common.api.ProblemCode
import com.logit.backend.common.api.ValidationException
import com.logit.backend.common.config.LogItProperties
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.util.UUID

data class SignupCommand(
    val firstName: String,
    val lastName: String,
    val email: String,
    val password: String,
    val ownTrainingEnabled: Boolean,
    val consentVersion: String?,
) {
    override fun toString() = "SignupCommand(email=$email, ownTrainingEnabled=$ownTrainingEnabled, password=***)"
}

data class SignupResult(val user: UserAccount, val sessionToken: String) {
    override fun toString() = "SignupResult(userId=${user.id}, sessionToken=***)"
}

/** Coach account creation (UC11, FR-010 – FR-018). */
@Service
class SignupService(
    private val users: UserAccountRepository,
    private val roles: UserRoleRepository,
    private val consents: TermsConsentRepository,
    private val sessions: SessionService,
    private val passwordPolicy: PasswordPolicy,
    private val passwordEncoder: PasswordEncoder,
    private val properties: LogItProperties,
    private val clock: Clock,
) {

    @Transactional
    fun signup(command: SignupCommand): SignupResult {
        val firstName = command.firstName.trim()
        val lastName = command.lastName.trim()
        val email = EmailNormalizer.normalize(command.email)

        val errors = buildList {
            nameError("firstName", firstName)?.let(::add)
            nameError("lastName", lastName)?.let(::add)
            if (!EmailNormalizer.isValid(email)) add(FieldError("email", ProblemCode.EMAIL_INVALID))
            passwordPolicy.violation(command.password)?.let { add(FieldError("password", it.code)) }
            when (command.consentVersion) {
                null -> add(FieldError("consentVersion", ProblemCode.CONSENT_REQUIRED))
                properties.legal.version -> Unit
                else -> add(FieldError("consentVersion", ProblemCode.CONSENT_VERSION_OUTDATED))
            }
        }
        if (errors.isNotEmpty()) throw ValidationException(errors)
        if (users.existsByEmail(email)) throw emailTaken()

        val now = clock.instant()
        val id = UUID.randomUUID()
        val account = UserAccount(
            id = id,
            email = email,
            passwordHash = requireNotNull(passwordEncoder.encode(command.password)),
            firstName = firstName,
            lastName = lastName,
            roleRef = roles.require(Role.COACH), // self-service signup creates only coach accounts (FR-015)
            coachId = if (command.ownTrainingEnabled) id else null, // own training (FR-018)
            createdAt = now,
            passwordChangedAt = now,
        )
        try {
            users.insert(account)
            users.flush() // surfaces a unique-email violation here instead of at commit
        } catch (_: DataIntegrityViolationException) {
            throw emailTaken() // concurrent signup with the same email
        }
        consents.insert(TermsConsent(UUID.randomUUID(), id, properties.legal.version, now))
        return SignupResult(account, sessions.create(id))
    }

    private fun nameError(field: String, value: String): FieldError? = when {
        value.isEmpty() -> FieldError(field, ProblemCode.NAME_REQUIRED)
        value.length > MAX_NAME_LENGTH -> FieldError(field, ProblemCode.NAME_TOO_LONG)
        else -> null
    }

    private fun emailTaken() = ApiException(
        HttpStatus.CONFLICT,
        ProblemCode.EMAIL_TAKEN,
        listOf(FieldError("email", ProblemCode.EMAIL_TAKEN)),
    )

    private companion object {
        const val MAX_NAME_LENGTH = 100
    }
}
