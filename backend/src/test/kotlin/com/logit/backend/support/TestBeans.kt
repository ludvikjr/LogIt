package com.logit.backend.support

import jakarta.mail.Multipart
import jakarta.mail.Part
import jakarta.mail.Session
import jakarta.mail.internet.InternetAddress
import jakarta.mail.internet.MimeMessage
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Primary
import com.logit.backend.mail.EmailDelivery
import com.logit.backend.mail.OutgoingEmail
import org.springframework.mail.SimpleMailMessage
import org.springframework.mail.javamail.JavaMailSender
import java.io.InputStream
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Properties
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList

@TestConfiguration
class TestBeans {
    @Bean
    @Primary
    fun mutableClock() = MutableClock()

    /** Integration tests send no emails: they are recorded synchronously instead (see [RecordingEmailDelivery]). */
    @Bean
    @Primary
    fun recordingEmailDelivery() = RecordingEmailDelivery()

    /** Satisfies the SMTP dispatcher's dependency; it is never used in integration tests. */
    @Bean
    fun capturingMailSender() = CapturingMailSender()
}

/**
 * Records emails instead of sending them, in the calling thread right after the transaction
 * commits. Sending itself (multipart, SMTP errors, `email_log` status) is covered by unit tests.
 */
class RecordingEmailDelivery : EmailDelivery {
    val sent = CopyOnWriteArrayList<OutgoingEmail>()

    fun clear() = sent.clear()

    override fun deliver(logId: UUID, email: OutgoingEmail) {
        sent += email
    }
}

/** A clock the tests can move forward. */
class MutableClock : Clock() {
    @Volatile private var now: Instant = START

    fun reset() { now = START }

    fun advance(duration: java.time.Duration) { now = now.plus(duration) }

    override fun instant(): Instant = now

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this

    companion object {
        val START: Instant = Instant.parse("2026-11-24T10:00:00Z")
    }
}

/** A sent email as the tests see it. */
data class CapturedMail(
    val from: String,
    val fromName: String?,
    val to: String,
    val subject: String,
    val text: String,
    val html: String?,
)

/** Records sent emails instead of talking to an SMTP server; can be told to fail. */
class CapturingMailSender : JavaMailSender {
    val sent = CopyOnWriteArrayList<CapturedMail>()

    @Volatile var failWith: RuntimeException? = null

    fun clear() {
        sent.clear()
        failWith = null
    }

    override fun send(simpleMessage: SimpleMailMessage) = throw UnsupportedOperationException("Emails are sent as MIME messages")

    override fun send(vararg simpleMessages: SimpleMailMessage) = throw UnsupportedOperationException("Emails are sent as MIME messages")

    override fun createMimeMessage(): MimeMessage = MimeMessage(Session.getInstance(Properties()))

    override fun createMimeMessage(contentStream: InputStream): MimeMessage =
        MimeMessage(Session.getInstance(Properties()), contentStream)

    override fun send(vararg mimeMessages: MimeMessage) {
        failWith?.let { throw it }
        mimeMessages.forEach { message ->
            message.saveChanges()
            val from = message.from.single() as InternetAddress
            val parts = mutableMapOf<String, String>()
            collectParts(message, parts)
            sent += CapturedMail(
                from = from.address,
                fromName = from.personal,
                to = message.allRecipients.single().toString(),
                subject = message.subject,
                text = parts.getValue("text/plain"),
                html = parts["text/html"],
            )
        }
    }

    private fun collectParts(part: Part, into: MutableMap<String, String>) {
        when (val content = part.content) {
            is Multipart -> (0 until content.count).forEach { collectParts(content.getBodyPart(it), into) }
            is String -> when {
                part.isMimeType("text/plain") -> into.putIfAbsent("text/plain", content)
                part.isMimeType("text/html") -> into.putIfAbsent("text/html", content)
            }
        }
    }
}
