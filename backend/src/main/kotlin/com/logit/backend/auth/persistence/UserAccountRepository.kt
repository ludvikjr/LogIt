package com.logit.backend.auth.persistence

import com.logit.backend.common.persistence.AssignedIdEntity
import com.logit.backend.common.persistence.InsertRepository
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import org.springframework.data.jpa.repository.JpaRepository
import java.time.Instant
import java.util.UUID

enum class Role { COACH, CLIENT }

/** `user_account` (data-model.md `user_account`). */
@Entity
@Table(name = "user_account")
class UserAccount(
    id: UUID,

    @Column(name = "email", nullable = false, unique = true, length = 254)
    var email: String,

    @Column(name = "password_hash", nullable = false)
    var passwordHash: String,

    @Column(name = "first_name", nullable = false, length = 100)
    var firstName: String,

    @Column(name = "last_name", nullable = false, length = 100)
    var lastName: String,

    /** Small code list, always needed to route the user; loaded together with the account. */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "role_id")
    var roleRef: UserRole?,

    /** Plain id instead of an association, so loading an account never loads its coach. */
    @Column(name = "coach_id")
    var coachId: UUID?,

    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant,

    @Column(name = "password_changed_at", nullable = false)
    var passwordChangedAt: Instant,
) : AssignedIdEntity(id) {

    /** Null for an account whose role was removed; such an account has no access. */
    val role: Role? get() = roleRef?.let { Role.valueOf(it.name) }

    /** A coach with own training is their own coach (research R15). */
    val ownTrainingEnabled: Boolean get() = role == Role.COACH && coachId == id
}

interface UserAccountRepository : JpaRepository<UserAccount, UUID>, InsertRepository<UserAccount> {
    fun findByEmail(email: String): UserAccount?

    fun existsByEmail(email: String): Boolean
}
