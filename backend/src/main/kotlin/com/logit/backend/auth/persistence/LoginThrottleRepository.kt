package com.logit.backend.auth.persistence

import com.logit.backend.auth.domain.ThrottleState
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.findByIdOrNull
import org.springframework.transaction.annotation.Transactional
import java.time.Instant

/** `login_throttle` row (data-model.md `login_throttle`), keyed by the normalized email. */
@Entity
@Table(name = "login_throttle")
class LoginThrottleEntry(
    @Id
    @Column(name = "email", nullable = false, length = 254)
    var email: String,

    @Column(name = "failed_count", nullable = false)
    var failedCount: Int,

    @Column(name = "window_started_at", nullable = false)
    var windowStartedAt: Instant,

    @Column(name = "locked_until")
    var lockedUntil: Instant?,
) {
    fun toState() = ThrottleState(email, failedCount, windowStartedAt, lockedUntil)

    override fun toString() = "LoginThrottleEntry(failedCount=$failedCount, lockedUntil=$lockedUntil)"
}

interface LoginThrottleRepository : JpaRepository<LoginThrottleEntry, String> {

    /** Insert or update in one statement, safe for concurrent failed attempts. */
    @Transactional
    @Modifying(flushAutomatically = true)
    @Query(
        nativeQuery = true,
        value = """
            INSERT INTO login_throttle (email, failed_count, window_started_at, locked_until)
            VALUES (:email, :failedCount, :windowStartedAt, :lockedUntil)
            ON CONFLICT (email) DO UPDATE SET
                failed_count = EXCLUDED.failed_count,
                window_started_at = EXCLUDED.window_started_at,
                locked_until = EXCLUDED.locked_until
        """,
    )
    fun upsert(email: String, failedCount: Int, windowStartedAt: Instant, lockedUntil: Instant?): Int

    @Transactional
    @Modifying(flushAutomatically = true)
    @Query("delete from LoginThrottleEntry t where t.email = :email")
    fun deleteByEmail(email: String): Int

    /** Deletes records whose window started before the cutoff (001 FR-007a). */
    @Modifying(flushAutomatically = true)
    @Query("delete from LoginThrottleEntry t where t.windowStartedAt < :cutoff")
    fun deleteWindowsStartedBefore(cutoff: Instant): Int
}

fun LoginThrottleRepository.findState(email: String): ThrottleState? = findByIdOrNull(email)?.toState()

fun LoginThrottleRepository.saveState(state: ThrottleState) {
    upsert(state.email, state.failedCount, state.windowStartedAt, state.lockedUntil)
}
