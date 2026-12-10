package com.logit.backend.auth.domain

import com.logit.backend.auth.persistence.AuthTokenRepository
import com.logit.backend.auth.persistence.LoginThrottleRepository
import com.logit.backend.auth.persistence.UserAccountRepository
import com.logit.backend.mail.EmailLogRepository
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Duration

/**
 * Daily retention cleanup (data-model.md `auth_token`, `email_log`, `login_throttle`): invited
 * accounts whose invite expired more than 30 days ago (002 FR-025), tokens that expired, were used
 * or were revoked more than 30 days ago, email log rows older than 90 days (FR-021a) and failed
 * login records whose window started more than a day ago (FR-007a).
 */
@Component
class CleanupJob(
    private val users: UserAccountRepository,
    private val tokens: AuthTokenRepository,
    private val emailLog: EmailLogRepository,
    private val throttle: LoginThrottleRepository,
    private val clock: Clock,
) {
    private val log = LoggerFactory.getLogger(javaClass)

    @Scheduled(cron = "0 30 3 * * *", zone = "UTC")
    @Transactional
    fun run() {
        val now = clock.instant()
        val deletedInvites = users.deleteInvitesExpiredBefore(now.minus(INVITE_RETENTION))
        val deletedTokens = tokens.deleteFinishedBefore(now.minus(TOKEN_RETENTION))
        val deletedEmails = emailLog.deleteCreatedBefore(now.minus(EMAIL_LOG_RETENTION))
        val deletedThrottles = throttle.deleteWindowsStartedBefore(now.minus(THROTTLE_RETENTION))
        log.info(
            "Cleanup removed {} invites, {} tokens, {} email log rows and {} failed login records",
            deletedInvites, deletedTokens, deletedEmails, deletedThrottles,
        )
    }

    companion object {
        val INVITE_RETENTION: Duration = Duration.ofDays(30)
        val TOKEN_RETENTION: Duration = Duration.ofDays(30)
        val EMAIL_LOG_RETENTION: Duration = Duration.ofDays(90)
        val THROTTLE_RETENTION: Duration = Duration.ofDays(1)
    }
}
