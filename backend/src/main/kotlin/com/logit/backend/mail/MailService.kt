package com.logit.backend.mail

import com.logit.backend.common.config.LogItProperties
import org.slf4j.LoggerFactory
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.mail.javamail.MimeMessageHelper
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Component
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionSynchronization
import org.springframework.transaction.support.TransactionSynchronizationManager
import java.time.Clock
import java.util.UUID

/**
 * An email to send. The bodies live only in memory; they are never stored or logged. [htmlBody]
 * is optional; [body] is always sent as the plain-text part. [fromName] is the display name of
 * the sender address.
 */
data class OutgoingEmail(
    val userId: UUID,
    val recipient: String,
    val type: EmailType,
    val subject: String,
    val body: String,
    val htmlBody: String? = null,
    val fromName: String? = null,
) {
    /** The bodies contain links with tokens; they must never appear in logs. */
    override fun toString() = "OutgoingEmail(userId=$userId, type=$type, body=***)"
}

/** Hands an email over for delivery; [logId] is its `email_log` row. */
interface EmailDelivery {
    fun deliver(logId: UUID, email: OutgoingEmail)
}

/**
 * Records every email in `email_log` and hands it over for delivery after the surrounding
 * transaction commits (FR-021a, research R7).
 */
@Service
class MailService(
    private val emailLog: EmailLogRepository,
    private val delivery: EmailDelivery,
    private val clock: Clock,
) {
    fun send(email: OutgoingEmail) {
        val logId = UUID.randomUUID()
        emailLog.insert(
            EmailLog(id = logId, userId = email.userId, recipient = email.recipient, type = email.type, createdAt = clock.instant()),
        )
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                object : TransactionSynchronization {
                    override fun afterCommit() = delivery.deliver(logId, email)
                },
            )
        } else {
            delivery.deliver(logId, email)
        }
    }
}

/** Talks to the SMTP server on a background thread and records the result. */
@Component
class MailDispatcher(
    private val mailSender: JavaMailSender,
    private val emailLog: EmailLogRepository,
    private val properties: LogItProperties,
    private val clock: Clock,
) : EmailDelivery {
    private val log = LoggerFactory.getLogger(javaClass)

    @Async
    override fun deliver(logId: UUID, email: OutgoingEmail) {
        try {
            val message = mailSender.createMimeMessage()
            MimeMessageHelper(message, email.htmlBody != null, Charsets.UTF_8.name()).apply {
                if (email.fromName != null) setFrom(properties.mailFrom, email.fromName) else setFrom(properties.mailFrom)
                setTo(email.recipient)
                setSubject(email.subject)
                if (email.htmlBody != null) setText(email.body, email.htmlBody) else setText(email.body)
            }
            mailSender.send(message)
            emailLog.markSent(logId, clock.instant())
        } catch (ex: Exception) {
            emailLog.markFailed(logId, "${ex.javaClass.simpleName}: ${ex.message.orEmpty()}".take(EMAIL_LOG_MAX_ERROR_LENGTH))
            // Only the log id is logged, never the recipient or the content.
            log.warn("Sending email {} failed: {}", logId, ex.javaClass.simpleName)
        }
    }
}
