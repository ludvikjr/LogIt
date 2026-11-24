package com.logit.backend.auth.domain

import com.logit.backend.common.api.ApiException
import com.logit.backend.common.api.ValidationException
import com.logit.backend.support.IntegrationTest
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.data.repository.findByIdOrNull
import org.springframework.security.crypto.password.PasswordEncoder
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Rules from data-model.md "Password reset token" and FR-021a, FR-022, FR-022a, FR-023. */
class PasswordResetServiceTest : IntegrationTest() {

    @Autowired lateinit var resets: PasswordResetService
    @Autowired lateinit var encoder: PasswordEncoder

    private val newPassword = "a brand new passphrase"

    private fun requestToken(email: String, expectedMails: Int = 1): String {
        resets.request(email)
        return tokenFrom(awaitMails(expectedMails).last())
    }

    private fun gone(block: () -> Unit) {
        val ex = assertFailsWith<ApiException> { block() }
        assertEquals("RESET_LINK_INVALID", ex.code)
    }

    @Test
    fun `issued link is valid for 1 hour`() {
        createUser(email = "coach@example.com")
        val token = requestToken("coach@example.com")
        assertEquals("coach@example.com", resets.verify(token))
        clock.advance(Duration.ofMinutes(59))
        assertEquals("coach@example.com", resets.verify(token))
        clock.advance(Duration.ofMinutes(1))
        gone { resets.verify(token) }
    }

    @Test
    fun `a new link revokes the previous one`() {
        createUser(email = "coach@example.com")
        val first = requestToken("coach@example.com", 1)
        val second = requestToken("coach@example.com", 2)
        gone { resets.verify(first) }
        assertEquals("coach@example.com", resets.verify(second))
    }

    @Test
    fun `completing changes the password, uses the link and ends all sessions`() {
        val user = createUser(email = "coach@example.com")
        val session = createSession(user.id)
        val token = requestToken("coach@example.com")
        clock.advance(Duration.ofMinutes(5))

        assertEquals("coach@example.com", resets.complete(token, newPassword))

        val updated = users.findByIdOrNull(user.id)!!
        assertTrue(encoder.matches(newPassword, updated.passwordHash))
        assertEquals(clock.instant(), updated.passwordChangedAt)
        assertNull(sessions.authenticate(session))
        gone { resets.complete(token, "another new passphrase") }
    }

    @Test
    fun `a password that breaks the rules keeps the link valid`() {
        createUser(email = "coach@example.com")
        val token = requestToken("coach@example.com")
        val ex = assertFailsWith<ValidationException> { resets.complete(token, "password1") }
        assertEquals("PASSWORD_TOO_COMMON", ex.errors.single().code)
        assertEquals("coach@example.com", resets.complete(token, newPassword))
    }

    @Test
    fun `resend works for expired and used links`() {
        createUser(email = "coach@example.com")
        val expired = requestToken("coach@example.com", 1)
        clock.advance(Duration.ofHours(2))
        resets.resend(expired)
        val fresh = tokenFrom(awaitMails(2).last())
        assertEquals("coach@example.com", resets.verify(fresh))

        resets.complete(fresh, newPassword)
        resets.resend(fresh)
        assertNotNull(tokenFrom(awaitMails(3).last()))
    }

    @Test
    fun `unknown email creates no token and no email log`() {
        resets.request("nobody@example.com")
        Thread.sleep(200)
        assertTrue(mail.sent.isEmpty())
        assertEquals(0L, jdbc.sql("SELECT count(*) FROM auth_token").query(Long::class.javaObjectType).single())
        assertEquals(0L, jdbc.sql("SELECT count(*) FROM email_log").query(Long::class.javaObjectType).single())
    }

    @Test
    fun `invited account gets no reset email`() {
        createInvitedClient(email = "invited@example.com")
        resets.request("invited@example.com")
        Thread.sleep(200)
        assertTrue(mail.sent.isEmpty())
        assertEquals(0L, jdbc.sql("SELECT count(*) FROM auth_token").query(Long::class.javaObjectType).single())
    }

    @Test
    fun `unknown token for resend does nothing`() {
        resets.resend(SecureTokens.generate())
        Thread.sleep(200)
        assertTrue(mail.sent.isEmpty())
    }
}
