package com.logit.backend.dev

import com.logit.backend.auth.domain.EmailNormalizer
import com.logit.backend.auth.persistence.Role
import com.logit.backend.auth.persistence.UserAccount
import com.logit.backend.auth.persistence.UserAccountRepository
import com.logit.backend.auth.persistence.UserRoleRepository
import com.logit.backend.auth.persistence.require
import com.logit.backend.common.config.LogItProperties
import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.context.annotation.Profile
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component
import java.time.Clock
import java.util.UUID

/**
 * Creates the prepared client test account (spec, Assumptions; data-model.md "Development
 * seed"). Exists only with the `dev` profile; client accounts are otherwise created by UC01.
 */
@Component
@Profile("dev")
class DevClientSeeder(
    private val properties: LogItProperties,
    private val users: UserAccountRepository,
    private val roles: UserRoleRepository,
    private val passwordEncoder: PasswordEncoder,
    private val clock: Clock,
) : ApplicationRunner {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun run(args: ApplicationArguments) {
        val email = EmailNormalizer.normalize(properties.devClient.email)
        val password = properties.devClient.password
        if (email.isEmpty() || password.isEmpty()) {
            log.info("Dev client account not configured (DEV_CLIENT_EMAIL, DEV_CLIENT_PASSWORD)")
            return
        }
        if (users.existsByEmail(email)) return

        val now = clock.instant()
        users.insert(
            UserAccount(
                id = UUID.randomUUID(),
                email = email,
                passwordHash = requireNotNull(passwordEncoder.encode(password)),
                firstName = "Test",
                lastName = "Client",
                roleRef = roles.require(Role.CLIENT),
                coachId = null,
                createdAt = now,
                passwordChangedAt = now,
            ),
        )
        log.info("Dev client account created")
    }
}
