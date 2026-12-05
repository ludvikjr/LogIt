package com.logit.backend.invite.domain

import com.logit.backend.auth.persistence.AccountStatus
import com.logit.backend.common.api.ApiException
import com.logit.backend.common.api.ValidationException
import com.logit.backend.common.config.LogItProperties
import com.logit.backend.support.IntegrationTest
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.data.repository.findByIdOrNull
import java.math.BigDecimal
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull

/** Activation rules (FR-009 – FR-016, research R3). */
class ActivationServiceTest : IntegrationTest() {

    @Autowired lateinit var invites: InviteService
    @Autowired lateinit var activation: ActivationService
    @Autowired lateinit var properties: LogItProperties

    private fun inviteToken(): Pair<java.util.UUID, String> {
        val invited = invites.invite(createUser(), InviteCommand("Jana", "Nová", "jana@example.com"))
        return invited.account.id to tokenFrom(sentEmails(1).single())
    }

    private fun command(
        token: String,
        password: String = "a brand new passphrase",
        dob: String = "1996-03-04",
        consent: String? = properties.legal.version,
        healthDataConsent: Boolean = true,
    ) = ActivationCommand(token, password, "Jana", "Nováková", ClientDetailsInput(dob, 170, BigDecimal("64"), null), consent, healthDataConsent)

    private fun count(table: String) = jdbc.sql("SELECT count(*) FROM $table").query(Long::class.javaObjectType).single()

    @Test
    fun `activation sets the password, details and consent and uses the link`() {
        val (id, token) = inviteToken()
        val result = activation.activate(command(token))

        val account = users.findByIdOrNull(id)!!
        assertEquals(AccountStatus.ACTIVE, account.status)
        assertEquals("Nováková", account.lastName)
        assertEquals(clock.instant(), account.activatedAt)
        assertNotNull(account.passwordHash)
        assertEquals(1L, count("client_details"))
        assertEquals(1L, count("terms_consent"))
        assertNotNull(sessions.authenticate(result.sessionToken))

        val again = assertFailsWith<ApiException> { activation.activate(command(token)) }
        assertEquals("INVITE_LINK_INVALID", again.code)
    }

    @Test
    fun `validation errors store nothing and keep the link valid`() {
        val (id, token) = inviteToken()
        val ex = assertFailsWith<ValidationException> {
            activation.activate(command(token, password = "password1", dob = "2015-01-01", consent = "old", healthDataConsent = false))
        }
        assertEquals(
            setOf(
                "password" to "PASSWORD_TOO_COMMON",
                "dateOfBirth" to "TOO_YOUNG",
                "consentVersion" to "CONSENT_VERSION_OUTDATED",
                "healthDataConsent" to "HEALTH_DATA_CONSENT_REQUIRED",
            ),
            ex.errors.map { it.field to it.code }.toSet(),
        )
        assertEquals(AccountStatus.INVITED, users.findByIdOrNull(id)!!.status)
        assertEquals(0L, count("client_details"))
        assertEquals(0L, count("terms_consent"))
        assertEquals(1L, jdbc.sql("SELECT count(*) FROM auth_token WHERE type = 'INVITE' AND used_at IS NULL").query(Long::class.javaObjectType).single())

        activation.activate(command(token))
        assertEquals(AccountStatus.ACTIVE, users.findByIdOrNull(id)!!.status)
    }

    @Test
    fun `expired, replaced and unknown links cannot activate`() {
        val (_, token) = inviteToken()
        clock.advance(Duration.ofDays(7))
        assertEquals("INVITE_LINK_INVALID", assertFailsWith<ApiException> { activation.activate(command(token)) }.code)
        assertEquals("INVITE_LINK_INVALID", assertFailsWith<ApiException> { activation.activate(command("unknown-token-value-123456")) }.code)
    }
}
