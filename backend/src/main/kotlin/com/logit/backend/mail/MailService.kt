package com.logit.backend.mail

import com.logit.backend.common.config.LogItProperties
import org.slf4j.LoggerFactory
import org.springframework.mail.SimpleMailMessage
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Component
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionSynchronization
import org.springframework.transaction.support.TransactionSynchronizationManager
import java.time.Clock
import java.util.UUID

/** An email to send. The body lives only in memory; it is never stored or logged. */
data class OutgoingEmail(
    val userId: UUID,
    val recipient: String,
    val type: EmailType,
    val subject: String,
    val body: String,
) {
    /** The body contains the reset link; it must never appear in logs. */
    override fun toString() = "OutgoingEmail(userId=$userId, type=$type, body=***)"
}

/**
 * Records every email in `email_log` and sends it asynchronously after the surrounding
 * transaction commits (FR-021a, research R7).
 */
@Service
class MailService(
    private val emailLog: EmailLogRepository,
    private val dispatcher: MailDispatcher,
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
                    override fun afterCommit() = dispatcher.dispatch(logId, email)
                },
            )
        } else {
            dispatcher.dispatch(logId, email)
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
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Async
    fun dispatch(logId: UUID, email: OutgoingEmail) {
        try {
            mailSender.send(
                SimpleMailMessage().apply {
                    from = properties.mailFrom
                    setTo(email.recipient)
                    subject = email.subject
                    text = email.body
                },
            )
            emailLog.markSent(logId, clock.instant())
        } catch (ex: Exception) {
            emailLog.markFailed(logId, "${ex.javaClass.simpleName}: ${ex.message.orEmpty()}".take(EMAIL_LOG_MAX_ERROR_LENGTH))
            // Only the log id is logged, never the recipient or the content.
            log.warn("Sending email {} failed: {}", logId, ex.javaClass.simpleName)
        }
    }
}
