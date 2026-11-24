package com.logit.backend.auth.domain

import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Rules from data-model.md "Login throttle" (FR-007). */
class LoginThrottleTest {
    private val email = "coach@example.com"
    private val t0 = Instant.parse("2026-11-24T10:00:00Z")

    private fun failures(count: Int, start: Instant = t0, step: Duration = Duration.ofMinutes(1)): ThrottleState {
        var state: ThrottleState? = null
        repeat(count) { i -> state = LoginThrottle.afterFailure(state, email, start.plus(step.multipliedBy(i.toLong()))) }
        return state!!
    }

    @Test
    fun `counts failures within the window without locking`() {
        val state = failures(4)
        assertEquals(4, state.failedCount)
        assertNull(state.lockedUntil)
        assertNull(LoginThrottle.lockRemaining(state, t0.plus(Duration.ofMinutes(4))))
    }

    @Test
    fun `fifth failure within 15 minutes locks for 15 minutes`() {
        val state = failures(5)
        val fifthAt = t0.plus(Duration.ofMinutes(4))
        assertEquals(fifthAt.plus(Duration.ofMinutes(15)), state.lockedUntil)
        assertEquals(Duration.ofMinutes(15), LoginThrottle.lockRemaining(state, fifthAt))
        assertNotNull(LoginThrottle.lockRemaining(state, fifthAt.plus(Duration.ofMinutes(14))))
    }

    @Test
    fun `lock ends after 15 minutes and the next failure starts a new window`() {
        val state = failures(5)
        val unlockAt = state.lockedUntil!!
        assertNull(LoginThrottle.lockRemaining(state, unlockAt))
        val next = LoginThrottle.afterFailure(state, email, unlockAt)
        assertEquals(1, next.failedCount)
        assertNull(next.lockedUntil)
    }

    @Test
    fun `failures spread over more than 15 minutes do not lock`() {
        val state = failures(5, step = Duration.ofMinutes(4))
        // failures at 0, 4, 8, 12 count in one window; the one at 16 starts a new window
        assertEquals(1, state.failedCount)
        assertNull(state.lockedUntil)
    }
}
