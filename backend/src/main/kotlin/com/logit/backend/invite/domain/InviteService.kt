package com.logit.backend.invite.domain

import com.logit.backend.auth.domain.EmailNormalizer
import com.logit.backend.auth.domain.NameRules
import com.logit.backend.auth.domain.SecureTokens
import com.logit.backend.auth.persistence.AccountStatus
import com.logit.backend.auth.persistence.AuthToken
import com.logit.backend.auth.persistence.AuthTokenRepository
import com.logit.backend.auth.persistence.Role
import com.logit.backend.auth.persistence.TokenType
import com.logit.backend.auth.persistence.UserAccount
import com.logit.backend.auth.persistence.UserAccountRepository
import com.logit.backend.auth.persistence.UserRoleRepository
import com.logit.backend.auth.persistence.require
import com.logit.backend.common.api.ApiException
import com.logit.backend.common.api.FieldError
import com.logit.backend.common.api.ProblemCode
import com.logit.backend.common.api.ValidationException
import com.logit.backend.invite.mail.ClientInviteEmail
import com.logit.backend.mail.MailService
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.UUID

data class InviteCommand(val firstName: String, val lastName: String, val email: String)

/** An invited account with its newest invite token. */
data class InvitedClient(val account: UserAccount, val token: AuthToken, val status: InviteStatus) {
    override fun toString() = "InvitedClient(clientId=${account.id}, status=$status)"
}

data class CoachClients(val invites: List<InvitedClient>, val active: List<UserAccount>)

/** Result of opening an invite link (contracts/invites-api.yaml `/invites/verify`). */
data class InviteLink(val state: LinkState, val coach: UserAccount?, val client: UserAccount?, val expiresAt: Instant?)

/**
 * Invites and the coach's client list (UC01 1–2, 3a; FR-001 – FR-007, FR-018 – FR-024;
 * research R1, R4, R5, R11). Every coach operation is scoped by the caller's id.
 */
@Service
class InviteService(
    private val users: UserAccountRepository,
    private val roles: UserRoleRepository,
    private val tokens: AuthTokenRepository,
    private val inviteEmail: ClientInviteEmail,
    private val mail: MailService,
    private val clock: Clock,
) {

    /** Creates an invited account, or takes over one whose invite expired (FR-003), and sends the email. */
    @Transactional
    fun invite(coach: UserAccount, command: InviteCommand): InvitedClient {
        val (firstName, lastName, email) = validated(command)
        val now = clock.instant()
        val existing = users.findByEmail(email)
        val account = if (existing != null) {
            if (!InviteState.canBeTakenOver(existing, newestToken(existing.id), now)) throw NameRules.emailTaken()
            existing.apply {
                this.firstName = firstName
                this.lastName = lastName
                this.coachId = coach.id
            }
        } else {
            val created = UserAccount(
                id = UUID.randomUUID(),
                email = email,
                passwordHash = null,
                firstName = firstName,
                lastName = lastName,
                roleRef = roles.require(Role.CLIENT),
                coachId = coach.id,
                createdAt = now,
                passwordChangedAt = null,
                status = AccountStatus.INVITED,
            )
            try {
                users.insert(created)
                users.flush() // surfaces a unique-email violation here instead of at commit
            } catch (_: DataIntegrityViolationException) {
                throw NameRules.emailTaken() // concurrent invite or signup with the same email
            }
            created
        }
        return issue(account, coach, now)
    }

    /** Sends a new invite for an expired one of the caller's client (FR-021 – FR-023). */
    @Transactional
    fun resend(coach: UserAccount, clientId: UUID, command: InviteCommand): InvitedClient {
        val account = users.findByIdAndCoachId(clientId, coach.id)?.takeIf { it.status == AccountStatus.INVITED }
            ?: throw ApiException(HttpStatus.NOT_FOUND, ProblemCode.NOT_FOUND)
        val now = clock.instant()
        if (newestToken(account.id)?.isValidAt(now) == true) {
            throw ApiException(HttpStatus.CONFLICT, ProblemCode.INVITE_STILL_PENDING)
        }
        val (firstName, lastName, email) = validated(command)
        if (email != account.email) {
            if (users.existsByEmail(email)) throw NameRules.emailTaken()
            account.email = email
        }
        account.firstName = firstName
        account.lastName = lastName
        try {
            users.flush()
        } catch (_: DataIntegrityViolationException) {
            throw NameRules.emailTaken()
        }
        return issue(account, coach, now)
    }

    /** Invites (requested first, then newest) and active clients (by name) of the caller (FR-006, FR-020, FR-024). */
    @Transactional(readOnly = true)
    fun clients(coach: UserAccount): CoachClients {
        val now = clock.instant()
        val invited = users.findByCoachIdAndStatus(coach.id, AccountStatus.INVITED).filter { it.role == Role.CLIENT }
        val newest = tokens.findByUserIdInAndType(invited.map { it.id }, TokenType.INVITE)
            .groupBy { it.userId }
            .mapValues { (_, list) -> list.maxBy { it.createdAt } }
        val invites = invited.mapNotNull { account ->
            newest[account.id]?.let { InvitedClient(account, it, InviteState.status(account, it, now)) }
        }.sortedWith(
            compareByDescending<InvitedClient> { it.status == InviteStatus.NEW_INVITE_REQUESTED }.thenByDescending { it.token.createdAt },
        )
        val active = users.findByCoachIdAndStatus(coach.id, AccountStatus.ACTIVE)
            .filter { it.id != coach.id && it.role == Role.CLIENT }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER, UserAccount::lastName).thenBy(String.CASE_INSENSITIVE_ORDER, UserAccount::firstName))
        return CoachClients(invites, active)
    }

    /** State of an opened invite link (FR-008, FR-017, FR-019). */
    @Transactional(readOnly = true)
    fun verify(rawToken: String): InviteLink {
        val token = find(rawToken)
        val client = token?.let { users.findByIdOrNull(it.userId) }
        val state = InviteState.link(client, token, clock.instant())
        val coach = client?.coachId?.let { users.findByIdOrNull(it) }
        return InviteLink(state, coach, client, token?.expiresAt)
    }

    /** Records the client's request for a new invite once; does nothing for other links (FR-018). */
    @Transactional
    fun requestNew(rawToken: String) {
        val token = find(rawToken) ?: return
        val client = users.findByIdOrNull(token.userId) ?: return
        if (InviteState.link(client, token, clock.instant()) != LinkState.EXPIRED) return
        if (client.inviteRequestedAt == null) client.inviteRequestedAt = clock.instant() // managed entity
    }

    private fun find(rawToken: String): AuthToken? =
        rawToken.takeIf { it.isNotBlank() }?.let { tokens.findByTokenHashAndType(SecureTokens.hash(it), TokenType.INVITE) }

    private fun newestToken(userId: UUID): AuthToken? =
        tokens.findFirstByUserIdAndTypeOrderByCreatedAtDesc(userId, TokenType.INVITE)

    private fun validated(command: InviteCommand): Triple<String, String, String> {
        val firstName = command.firstName.trim()
        val lastName = command.lastName.trim()
        val email = EmailNormalizer.normalize(command.email)
        val errors = buildList<FieldError> {
            NameRules.error("firstName", firstName)?.let(::add)
            NameRules.error("lastName", lastName)?.let(::add)
            if (!EmailNormalizer.isValid(email)) add(FieldError("email", ProblemCode.EMAIL_INVALID))
        }
        if (errors.isNotEmpty()) throw ValidationException(errors)
        return Triple(firstName, lastName, email)
    }

    /** Revokes older links, clears a pending request and sends a new link valid for 7 days (FR-004, FR-022). */
    private fun issue(account: UserAccount, coach: UserAccount, now: Instant): InvitedClient {
        tokens.revokeAllOpen(account.id, TokenType.INVITE, now)
        account.inviteRequestedAt = null
        val raw = SecureTokens.generate()
        val token = AuthToken(
            id = UUID.randomUUID(),
            userId = account.id,
            type = TokenType.INVITE,
            tokenHash = SecureTokens.hash(raw),
            createdAt = now,
            expiresAt = now.plus(LIFETIME),
        )
        tokens.insert(token)
        mail.send(inviteEmail.build(account, coach, raw, token.expiresAt))
        return InvitedClient(account, token, InviteStatus.PENDING)
    }

    companion object {
        val LIFETIME: Duration = Duration.ofDays(7)
    }
}
