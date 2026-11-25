package com.logit.backend.mail

import com.logit.backend.common.config.LogItProperties
import com.logit.backend.support.CapturingMailSender
import org.junit.jupiter.api.Test
import org.springframework.mail.MailSendException
import java.lang.reflect.Proxy
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Sending over SMTP and recording the result in `email_log` (FR-021a, 002 research R8). */
class MailDispatcherTest {
    private val now = Instant.parse("2026-11-24T10:00:00Z")
    private val sender = CapturingMailSender()
    private val calls = mutableListOf<Pair<String, List<Any?>>>()

    /** Records the update calls of the log repository; nothing else is used by the dispatcher. */
    private val emailLog = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(EmailLogRepository::class.java)) { _, method, args ->
        when (method.name) {
            "toString" -> "EmailLogRepository(fake)"
            "hashCode" -> 0
            "equals" -> false
            else -> {
                calls += method.name to args.orEmpty().toList()
                if (method.returnType == Int::class.javaPrimitiveType) 1 else null
            }
        }
    } as EmailLogRepository

    private val dispatcher = MailDispatcher(
        sender,
        emailLog,
        LogItProperties(publicBaseUrl = "https://logit.example", mailFrom = "no-reply@logit.example", legal = LogItProperties.Legal("v1")),
        Clock.fixed(now, ZoneOffset.UTC),
    )

    private fun email(html: String? = null, fromName: String? = null, subject: String = "Subject") = OutgoingEmail(
        userId = UUID.randomUUID(),
        recipient = "jana@example.com",
        type = EmailType.CLIENT_INVITE,
        subject = subject,
        body = "Plain text",
        htmlBody = html,
        fromName = fromName,
    )

    @Test
    fun `plain text email is sent and recorded as sent`() {
        val logId = UUID.randomUUID()
        dispatcher.deliver(logId, email())

        val mail = sender.sent.single()
        assertEquals("no-reply@logit.example", mail.from)
        assertNull(mail.fromName)
        assertEquals("jana@example.com", mail.to)
        assertEquals("Plain text", mail.text)
        assertNull(mail.html)
        assertEquals(listOf("markSent" to listOf<Any?>(logId, now)), calls)
    }

    @Test
    fun `html email has a text alternative and the sender name`() {
        dispatcher.deliver(UUID.randomUUID(), email(html = "<p>Hello</p>", fromName = "David via LogIt"))

        val mail = sender.sent.single()
        assertEquals("David via LogIt", mail.fromName)
        assertEquals("Plain text", mail.text)
        assertEquals("<p>Hello</p>", mail.html)
    }

    @Test
    fun `smtp failure is recorded as failed`() {
        sender.failWith = MailSendException("SMTP server unavailable")
        val logId = UUID.randomUUID()
        dispatcher.deliver(logId, email())

        val (name, args) = calls.single()
        assertEquals("markFailed", name)
        assertEquals(logId, args[0])
        assertTrue((args[1] as String).contains("SMTP server unavailable"))
    }

    @Test
    fun `control characters in the subject and sender name cannot add headers`() {
        dispatcher.deliver(
            UUID.randomUUID(),
            email(subject = "David\r\nBcc: evil@example.com invited you", fromName = "David\r\nBcc: evil@example.com via LogIt"),
        )

        val mail = sender.sent.single()
        assertEquals("jana@example.com", mail.to)
        assertFalse(mail.subject.contains('\n') || mail.subject.contains('\r'))
        assertFalse(mail.fromName.orEmpty().contains('\n'))
    }
}
