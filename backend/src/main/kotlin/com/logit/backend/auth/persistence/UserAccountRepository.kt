package com.logit.backend.auth.persistence

import com.logit.backend.common.persistence.AssignedIdEntity
import com.logit.backend.common.persistence.InsertRepository
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import java.time.Instant
import java.util.UUID

enum class Role { COACH, CLIENT }

/** `INVITED` accounts have no password and cannot log in (002 research R2). */
enum class AccountStatus { INVITED, ACTIVE }

/** `user_account` (data-model.md `user_account`). */
@Entity
@Table(name = "user_account")
class UserAccount(
    id: UUID,

    @Column(name = "email", nullable = false, unique = true, length = 254)
    var email: String,

    /** Null only while the account is `INVITED`. */
    @Column(name = "password_hash")
    var passwordHash: String?,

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

    @Column(name = "password_changed_at")
    var passwordChangedAt: Instant?,

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    var status: AccountStatus = AccountStatus.ACTIVE,

    /** When the client of an expired invite asked for a new one (002 FR-018). */
    @Column(name = "invite_requested_at")
    var inviteRequestedAt: Instant? = null,

    @Column(name = "activated_at")
    var activatedAt: Instant? = null,
) : AssignedIdEntity(id) {

    /** Only active accounts with a role can log in, hold sessions and reset the password. */
    val canSignIn: Boolean get() = status == AccountStatus.ACTIVE && role != null

    /** Null for an account whose role was removed; such an account has no access. */
    val role: Role? get() = roleRef?.let { Role.valueOf(it.name) }

    /** A coach with own training is their own coach (research R15). */
    val ownTrainingEnabled: Boolean get() = role == Role.COACH && coachId == id
}

interface UserAccountRepository : JpaRepository<UserAccount, UUID>, InsertRepository<UserAccount> {
    fun findByEmail(email: String): UserAccount?

    fun existsByEmail(email: String): Boolean

    fun findByCoachIdAndStatus(coachId: UUID, status: AccountStatus): List<UserAccount>

    fun findByIdAndCoachId(id: UUID, coachId: UUID): UserAccount?

    /**
     * Deletes invited accounts whose newest invite link expired before the cutoff, or that have no
     * link left (002 FR-025); their tokens and email log rows go with them (ON DELETE CASCADE).
     */
    @Modifying(flushAutomatically = true)
    @Query(
        """
        delete from UserAccount u
        where u.status = com.logit.backend.auth.persistence.AccountStatus.INVITED
          and u.createdAt < :cutoff
          and not exists (
            select t.id from AuthToken t
            where t.userId = u.id
              and t.type = com.logit.backend.auth.persistence.TokenType.INVITE
              and t.expiresAt >= :cutoff
          )
        """,
    )
    fun deleteInvitesExpiredBefore(cutoff: Instant): Int
}
