package com.logit.backend.auth.domain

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
}
