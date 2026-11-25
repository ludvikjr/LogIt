package com.logit.backend.mail

import com.logit.backend.common.persistence.AssignedIdEntity
import com.logit.backend.common.persistence.InsertRepository
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Table
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

enum class EmailType { PASSWORD_RESET, CLIENT_INVITE }

enum class EmailStatus { PENDING, SENT, FAILED }

/** `email_log` row (data-model.md `email_log`, FR-021a). Metadata only, never content. */
@Entity
@Table(name = "email_log")
class EmailLog(
    id: UUID,

    @Column(name = "user_id", nullable = false, updatable = false)
    var userId: UUID,

    @Column(name = "recipient", nullable = false, length = 254, updatable = false)
    var recipient: String,

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 32, updatable = false)
    var type: EmailType,

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    var status: EmailStatus = EmailStatus.PENDING,

    @Column(name = "error", length = 500)
    var error: String? = null,

    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant,

    @Column(name = "sent_at")
    var sentAt: Instant? = null,
) : AssignedIdEntity(id)

interface EmailLogRepository : JpaRepository<EmailLog, UUID>, InsertRepository<EmailLog> {

    @Transactional
    @Modifying(flushAutomatically = true)
    @Query("update EmailLog e set e.status = com.logit.backend.mail.EmailStatus.SENT, e.sentAt = :sentAt where e.id = :id")
    fun markSent(id: UUID, sentAt: Instant): Int

    @Transactional
    @Modifying(flushAutomatically = true)
    @Query("update EmailLog e set e.status = com.logit.backend.mail.EmailStatus.FAILED, e.error = :error where e.id = :id")
    fun markFailed(id: UUID, error: String): Int

    @Transactional
    @Modifying(flushAutomatically = true)
    @Query("delete from EmailLog e where e.createdAt < :cutoff")
    fun deleteCreatedBefore(cutoff: Instant): Int
}

/** Maximum stored length of an SMTP error (data-model.md `email_log.error`). */
const val EMAIL_LOG_MAX_ERROR_LENGTH = 500
