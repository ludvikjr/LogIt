package com.logit.backend.invite.persistence

import com.logit.backend.common.persistence.AssignedIdEntity
import com.logit.backend.common.persistence.InsertRepository
import jakarta.persistence.AttributeOverride
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import com.logit.backend.common.persistence.SensitiveBigDecimalJavaType
import com.logit.backend.common.persistence.SensitiveIntegerJavaType
import com.logit.backend.common.persistence.SensitiveLocalDateJavaType
import com.logit.backend.common.persistence.SensitiveStringJavaType
import org.hibernate.annotations.JavaType
import org.hibernate.annotations.JdbcTypeCode
import org.springframework.data.jpa.repository.JpaRepository
import java.math.BigDecimal
import java.sql.Types
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

/**
 * `client_details` (data-model.md), 1:1 with the client's account; the id is the account id.
 * Contains health-related values: `toString()` of the base class prints only the id and the
 * column types mask the values in Hibernate's parameter logging.
 */
@Entity
@Table(name = "client_details")
@AttributeOverride(name = "id", column = Column(name = "user_id", nullable = false, updatable = false))
class ClientDetails(
    userId: UUID,

    @JavaType(SensitiveLocalDateJavaType::class)
    @Column(name = "date_of_birth", nullable = false)
    var dateOfBirth: LocalDate,

    @JavaType(SensitiveIntegerJavaType::class)
    @JdbcTypeCode(Types.SMALLINT)
    @Column(name = "height_cm", nullable = false)
    var heightCm: Int,

    @JavaType(SensitiveBigDecimalJavaType::class)
    @Column(name = "weight_kg", nullable = false, precision = 4, scale = 1)
    var weightKg: BigDecimal,

    @JavaType(SensitiveStringJavaType::class)
    @Column(name = "phone", length = 16)
    var phone: String?,

    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant,
) : AssignedIdEntity(userId)

interface ClientDetailsRepository : JpaRepository<ClientDetails, UUID>, InsertRepository<ClientDetails>
