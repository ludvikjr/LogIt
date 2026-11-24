package com.logit.backend.auth.persistence

import com.logit.backend.common.persistence.AssignedIdEntity
import com.logit.backend.common.persistence.InsertRepository
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import org.springframework.data.jpa.repository.JpaRepository
import java.time.Instant
import java.util.UUID

/** Append-only consent record (data-model.md `terms_consent`, FR-012). */
@Entity
@Table(name = "terms_consent")
class TermsConsent(
    id: UUID,

    @Column(name = "user_id", nullable = false, updatable = false)
    var userId: UUID,

    @Column(name = "terms_version", nullable = false, length = 32, updatable = false)
    var termsVersion: String,

    @Column(name = "consented_at", nullable = false, updatable = false)
    var consentedAt: Instant,
) : AssignedIdEntity(id)

interface TermsConsentRepository : JpaRepository<TermsConsent, UUID>, InsertRepository<TermsConsent> {
    fun findByUserId(userId: UUID): List<TermsConsent>
}
