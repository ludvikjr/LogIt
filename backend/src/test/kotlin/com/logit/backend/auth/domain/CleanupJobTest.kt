package com.logit.backend.auth.domain

import com.logit.backend.auth.persistence.LoginThrottleRepository
import com.logit.backend.auth.persistence.saveState
import com.logit.backend.invite.domain.InviteCommand
import com.logit.backend.invite.domain.InviteService
import com.logit.backend.mail.EmailLog
import com.logit.backend.mail.EmailLogRepository
import com.logit.backend.mail.EmailType
import com.logit.backend.support.IntegrationTest
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import java.time.Duration
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class CleanupJobTest : IntegrationTest() {

    @Autowired lateinit var job: CleanupJob
    @Autowired lateinit var emailLog: EmailLogRepository
    @Autowired lateinit var invites: InviteService
    @Autowired lateinit var throttle: LoginThrottleRepository

    private fun count(table: String) = jdbc.sql("SELECT count(*) FROM $table").query(Long::class.javaObjectType).single()

    @Test
    fun `removes tokens finished more than 30 days ago and keeps the rest`() {
        val user = createUser()
        val revoked = createSession(user.id)
        sessions.revoke(sessions.authenticate(revoked)!!.sessionId)
        val active = createSession(user.id)

        clock.advance(Duration.ofDays(29))
        sessions.authenticate(active) // used, so its expiry moves forward
        job.run()
        assertEquals(2L, count("auth_token"))

        clock.advance(Duration.ofDays(2))
        job.run()
        assertEquals(1L, count("auth_token"))
        assertNotNull(sessions.authenticate(active))
        assertNull(sessions.authenticate(revoked))
    }

    @Test
    fun `removes email log rows older than 90 days`() {
        val user = createUser()
        emailLog.insert(EmailLog(id = UUID.randomUUID(), userId = user.id, recipient = user.email, type = EmailType.PASSWORD_RESET, createdAt = clock.instant()))
        clock.advance(Duration.ofDays(89))
        emailLog.insert(EmailLog(id = UUID.randomUUID(), userId = user.id, recipient = user.email, type = EmailType.PASSWORD_RESET, createdAt = clock.instant()))

        clock.advance(Duration.ofDays(2))
        job.run()
        assertEquals(1L, count("email_log"))
    }

    @Test
    fun `deletes an invite 30 days after it expired and keeps a resent one and active clients`() {
        val coach = createUser()
        val client = createUser()
        val expired = invites.invite(coach, InviteCommand("Eva", "Expired", "eva@example.com")).account
        val resent = invites.invite(coach, InviteCommand("Tom", "Resent", "tom@example.com")).account

        clock.advance(Duration.ofDays(7 + 29)) // both invites expired 29 days ago
        invites.resend(coach, resent.id, InviteCommand("Tom", "Resent", "tom@example.com"))
        job.run()
        assertNotNull(users.findById(expired.id).orElse(null))

        clock.advance(Duration.ofDays(2))
        job.run()
        assertNull(users.findById(expired.id).orElse(null))
        assertNotNull(users.findById(resent.id).orElse(null))
        assertNotNull(users.findById(client.id).orElse(null))
        assertNotNull(users.findById(coach.id).orElse(null))
        assertEquals(0L, jdbc.sql("SELECT count(*) FROM email_log WHERE user_id = ?").param(expired.id).query(Long::class.javaObjectType).single())
        assertEquals(0L, jdbc.sql("SELECT count(*) FROM auth_token WHERE user_id = ?").param(expired.id).query(Long::class.javaObjectType).single())

        // the email can be invited again from scratch
        assertEquals("Eva", invites.invite(coach, InviteCommand("Eva", "Again", "eva@example.com")).account.firstName)
    }

    @Test
    fun `deletes an invited account that has no invite link left`() {
        val orphan = createInvitedClient("orphan@example.com")
        clock.advance(Duration.ofDays(31))
        job.run()
        assertNull(users.findById(orphan.id).orElse(null))
    }

    @Test
    fun `deletes failed login records a day after their window started`() {
        throttle.saveState(ThrottleState("old@example.com", 3, clock.instant()))
        clock.advance(Duration.ofHours(23))
        throttle.saveState(ThrottleState("new@example.com", 5, clock.instant(), lockedUntil = clock.instant().plus(LoginThrottle.LOCK)))

        clock.advance(Duration.ofHours(2))
        job.run()
        assertEquals(listOf("new@example.com"), jdbc.sql("SELECT email FROM login_throttle").query(String::class.java).list())
    }
}
