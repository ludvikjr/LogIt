package com.logit.backend.auth.persistence

import com.logit.backend.common.persistence.AssignedIdEntity
import com.logit.backend.common.persistence.InsertRepository
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Table
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

enum class TokenType { SESSION, PASSWORD_RESET, INVITE }

/** `auth_token` (data-model.md `auth_token`). Only the hash of a token is stored. */
@Entity
@Table(name = "auth_token")
class AuthToken(
    id: UUID,

    @Column(name = "user_id", nullable = false, updatable = false)
    var userId: UUID,

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 32, updatable = false)
    var type: TokenType,

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "token_hash", nullable = false, unique = true, length = 64, updatable = false)
    var tokenHash: String,

    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant,

    @Column(name = "expires_at", nullable = false)
    var expiresAt: Instant,

    @Column(name = "used_at")
    var usedAt: Instant? = null,

    @Column(name = "revoked_at")
    var revokedAt: Instant? = null,
) : AssignedIdEntity(id) {
    fun isValidAt(now: Instant): Boolean = usedAt == null && revokedAt == null && now.isBefore(expiresAt)
}

/**
 * Bulk updates flush pending changes first (`flushAutomatically`). They bypass the persistence
 * context, so callers must not rely on token entities loaded before the update.
 */
interface AuthTokenRepository : JpaRepository<AuthToken, UUID>, InsertRepository<AuthToken> {

    fun findByTokenHashAndType(tokenHash: String, type: TokenType): AuthToken?

    fun findFirstByUserIdAndTypeOrderByCreatedAtDesc(userId: UUID, type: TokenType): AuthToken?

    fun findByUserIdInAndType(userIds: Collection<UUID>, type: TokenType): List<AuthToken>

    @Transactional
    @Modifying(flushAutomatically = true)
    @Query("update AuthToken t set t.revokedAt = :at where t.id = :id and t.revokedAt is null")
    fun revoke(id: UUID, at: Instant): Int

    /** Revokes every still valid token of the given type for the user. */
    @Transactional
    @Modifying(flushAutomatically = true)
    @Query(
        """
        update AuthToken t set t.revokedAt = :at
        where t.userId = :userId and t.type = :type
          and t.revokedAt is null and t.usedAt is null and t.expiresAt > :at
        """,
    )
    fun revokeAllValid(userId: UUID, type: TokenType, at: Instant): Int

    /** Revokes every token of the given type that was neither used nor revoked, expired or not. */
    @Transactional
    @Modifying(flushAutomatically = true)
    @Query(
        """
        update AuthToken t set t.revokedAt = :at
        where t.userId = :userId and t.type = :type and t.revokedAt is null and t.usedAt is null
        """,
    )
    fun revokeAllOpen(userId: UUID, type: TokenType, at: Instant): Int

    /** Marks the token used if it is still valid; returns 0 when it was not. */
    @Transactional
    @Modifying(flushAutomatically = true)
    @Query(
        """
        update AuthToken t set t.usedAt = :at
        where t.id = :id and t.usedAt is null and t.revokedAt is null and t.expiresAt > :at
        """,
    )
    fun markUsed(id: UUID, at: Instant): Int

    /** Deletes tokens that expired, were used or were revoked before [cutoff]. */
    @Transactional
    @Modifying(flushAutomatically = true)
    @Query("delete from AuthToken t where t.expiresAt < :cutoff or t.usedAt < :cutoff or t.revokedAt < :cutoff")
    fun deleteFinishedBefore(cutoff: Instant): Int
}
