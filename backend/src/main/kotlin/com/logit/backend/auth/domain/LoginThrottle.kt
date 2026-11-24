package com.logit.backend.auth.domain

import java.time.Duration
import java.time.Instant

/** State of `login_throttle` for one normalized email (data-model.md `login_throttle`). */
data class ThrottleState(
    val email: String,
    val failedCount: Int,
    val windowStartedAt: Instant,
    val lockedUntil: Instant? = null,
)

/**
 * Login throttling rules (FR-007, research R5, data-model.md "Login throttle"): 5 failures
 * within 15 minutes lock the email for 15 minutes.
 */
object LoginThrottle {
    const val MAX_FAILURES = 5
    val WINDOW: Duration = Duration.ofMinutes(15)
    val LOCK: Duration = Duration.ofMinutes(15)

    /** Remaining lock time, or null when login attempts are accepted. */
    fun lockRemaining(state: ThrottleState?, now: Instant): Duration? {
        val until = state?.lockedUntil ?: return null
        return if (now.isBefore(until)) Duration.between(now, until) else null
    }

    /** The state after one more failed attempt. */
    fun afterFailure(state: ThrottleState?, email: String, now: Instant): ThrottleState {
        val startNewWindow = state == null ||
            state.lockedUntil?.let { !now.isBefore(it) } == true ||
            !now.isBefore(state.windowStartedAt.plus(WINDOW))
        if (startNewWindow) return ThrottleState(email, 1, now)

        val count = state!!.failedCount + 1
        return state.copy(
            failedCount = count,
            lockedUntil = if (count >= MAX_FAILURES) now.plus(LOCK) else null,
        )
    }
}
