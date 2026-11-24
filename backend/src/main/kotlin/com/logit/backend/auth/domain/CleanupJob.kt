package com.logit.backend.auth.domain

import com.logit.backend.auth.persistence.AuthTokenRepository
import com.logit.backend.mail.EmailLogRepository
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Duration

/**
 * Daily retention cleanup (data-model.md `auth_token`, `email_log`): tokens that expired, were
 * used or were revoked more than 30 days ago, and email log rows older than 90 days (FR-021a).
 */
@Component
class CleanupJob(
    private val tokens: AuthTokenRepository,
    private val emailLog: EmailLogRepository,
    private val clock: Clock,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Scheduled(cron = "0 30 3 * * *", zone = "UTC")
    @Transactional
    fun run() {
        val now = clock.instant()
        val deletedTokens = tokens.deleteFinishedBefore(now.minus(TOKEN_RETENTION))
        val deletedEmails = emailLog.deleteCreatedBefore(now.minus(EMAIL_LOG_RETENTION))
        log.info("Cleanup removed {} tokens and {} email log rows", deletedTokens, deletedEmails)
    }

    companion object {
        val TOKEN_RETENTION: Duration = Duration.ofDays(30)
        val EMAIL_LOG_RETENTION: Duration = Duration.ofDays(90)
    }
}
