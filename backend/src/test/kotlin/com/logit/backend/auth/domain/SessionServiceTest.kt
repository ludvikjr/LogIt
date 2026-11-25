package com.logit.backend.auth.domain

import com.logit.backend.auth.persistence.AuthTokenRepository
import com.logit.backend.auth.persistence.TokenType
import com.logit.backend.support.IntegrationTest
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SessionServiceTest : IntegrationTest() {

    @Autowired lateinit var tokens: AuthTokenRepository

    private fun stored(token: String) = tokens.findByTokenHashAndType(SecureTokens.hash(token), TokenType.SESSION)!!

    @Test
    fun `stores only the hash with a 30-day expiry`() {
        val user = createUser()
        val token = sessions.create(user.id)
        val row = stored(token)
        assertEquals(SecureTokens.hash(token), row.tokenHash)
        assertEquals(clock.instant().plus(Duration.ofDays(30)), row.expiresAt)
        assertEquals(user.id, sessions.authenticate(token)!!.user.id)
    }

    @Test
    fun `expires after 30 days without use`() {
        val token = sessions.create(createUser().id)
        clock.advance(Duration.ofDays(30))
        assertNull(sessions.authenticate(token))
    }

    @Test
    fun `use moves the expiry forward, at most once per hour`() {
        val token = sessions.create(createUser().id)
        val initial = stored(token).expiresAt

        clock.advance(Duration.ofMinutes(30))
        assertNotNull(sessions.authenticate(token))
        assertEquals(initial, stored(token).expiresAt, "no write within the first hour")

        clock.advance(Duration.ofMinutes(31))
        assertNotNull(sessions.authenticate(token))
        assertEquals(clock.instant().plus(Duration.ofDays(30)), stored(token).expiresAt)

        clock.advance(Duration.ofDays(29))
        assertNotNull(sessions.authenticate(token), "still valid thanks to the sliding expiry")
    }

    @Test
    fun `revoked session is rejected`() {
        val user = createUser()
        val token = sessions.create(user.id)
        sessions.revoke(sessions.authenticate(token)!!.sessionId)
        assertNull(sessions.authenticate(token))
    }

    @Test
    fun `revokeAll ends every session of the user only`() {
        val user = createUser()
        val other = createUser()
        val first = sessions.create(user.id)
        val second = sessions.create(user.id)
        val othersToken = sessions.create(other.id)

        assertEquals(2, sessions.revokeAll(user.id))

        assertNull(sessions.authenticate(first))
        assertNull(sessions.authenticate(second))
        assertNotNull(sessions.authenticate(othersToken))
    }

    @Test
    fun `account without a role cannot use its session`() {
        val user = createUser(role = null)
        assertNull(sessions.authenticate(sessions.create(user.id)))
    }

    @Test
    fun `invited account cannot use a session`() {
        val user = createInvitedClient(email = "invited@example.com")
        assertNull(sessions.authenticate(sessions.create(user.id)))
    }

    @Test
    fun `unknown token is rejected`() {
        assertNull(sessions.authenticate(SecureTokens.generate()))
    }
}
