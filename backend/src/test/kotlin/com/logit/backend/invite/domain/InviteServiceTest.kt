package com.logit.backend.invite.domain

import com.logit.backend.auth.persistence.AccountStatus
import com.logit.backend.auth.persistence.Role
import com.logit.backend.common.api.ApiException
import com.logit.backend.common.api.ValidationException
import com.logit.backend.support.IntegrationTest
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.data.repository.findByIdOrNull
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

/** Invite rules (FR-002 – FR-004, research R1, data-model.md "State transitions"). */
class InviteServiceTest : IntegrationTest() {

    @Autowired lateinit var invites: InviteService

    private fun command(email: String = "jana@example.com", first: String = "Jana", last: String = "Nová") =
        InviteCommand(first, last, email)

    private fun tokenStates(userId: java.util.UUID) = jdbc.sql(
        "SELECT revoked_at IS NOT NULL AS revoked FROM auth_token WHERE user_id = ? AND type = 'INVITE' ORDER BY created_at",
    ).param(userId).query(Boolean::class.javaObjectType).list()

    @Test
    fun `invite creates an invited client of the caller with a 7-day link`() {
        val coach = createUser()
        val invited = invites.invite(coach, command(email = "  Jana@Example.com "))

        val account = users.findByIdOrNull(invited.account.id)!!
        assertEquals(AccountStatus.INVITED, account.status)
        assertEquals(Role.CLIENT, account.role)
        assertEquals(coach.id, account.coachId)
        assertEquals("jana@example.com", account.email)
        assertNull(account.passwordHash)
        assertEquals(clock.instant().plus(Duration.ofDays(7)), invited.token.expiresAt)
        assertEquals(InviteStatus.PENDING, invited.status)
    }

    @Test
    fun `names and email are validated`() {
        val coach = createUser()
        val ex = assertFailsWith<ValidationException> { invites.invite(coach, command(email = "not-an-email", first = " ", last = "x".repeat(101))) }
        assertEquals(
            setOf("firstName" to "NAME_REQUIRED", "lastName" to "NAME_TOO_LONG", "email" to "EMAIL_INVALID"),
            ex.errors.map { it.field to it.code }.toSet(),
        )
    }

    @Test
    fun `email of an active account or of a pending invite is taken`() {
        val coach = createUser(email = "coach@example.com")
        createUser(email = "client@example.com", role = Role.CLIENT)
        invites.invite(coach, command(email = "jana@example.com"))

        listOf("client@example.com", "coach@example.com", "jana@example.com").forEach { email ->
            val ex = assertFailsWith<ApiException> { invites.invite(createUser(), command(email = email)) }
            assertEquals("EMAIL_TAKEN", ex.code)
        }
    }

    @Test
    fun `an expired invite is replaced by the same coach`() {
        val coach = createUser()
        val first = invites.invite(coach, command())
        clock.advance(Duration.ofDays(7))
        invites.requestNew(tokenFrom(sentEmails(1).single()))

        val second = invites.invite(coach, command(first = "Janička"))

        assertEquals(first.account.id, second.account.id)
        val account = users.findByIdOrNull(first.account.id)!!
        assertEquals("Janička", account.firstName)
        assertNull(account.inviteRequestedAt)
        assertEquals(listOf(true, false), tokenStates(account.id))
    }

    @Test
    fun `an expired invite is taken over by another coach`() {
        val first = createUser()
        val second = createUser()
        val invited = invites.invite(first, command())
        clock.advance(Duration.ofDays(8))

        invites.invite(second, command(last = "Nováková"))

        val account = users.findByIdOrNull(invited.account.id)!!
        assertEquals(second.id, account.coachId)
        assertEquals("Nováková", account.lastName)
        assertEquals(listOf(true, false), tokenStates(account.id))
        assertEquals(emptyList(), invites.clients(first).invites)
        assertEquals(listOf(account.id), invites.clients(second).invites.map { it.account.id })
    }

    @Test
    fun `client list derives the invite state and lists active clients by name`() {
        val coach = createUser(ownTraining = true)
        val old = invites.invite(coach, command(email = "old@example.com"))
        clock.advance(Duration.ofDays(7))
        val requested = invites.invite(coach, command(email = "requested@example.com"))
        clock.advance(Duration.ofDays(7))
        invites.requestNew(tokenFrom(sentEmails(2).single { it.recipient == "requested@example.com" }))
        val pending = invites.invite(coach, command(email = "pending@example.com"))
        createUser(email = "b@example.com", role = Role.CLIENT).also { jdbc.sql("UPDATE user_account SET coach_id = ?, last_name = 'Beta' WHERE id = ?").param(coach.id).param(it.id).update() }
        createUser(email = "a@example.com", role = Role.CLIENT).also { jdbc.sql("UPDATE user_account SET coach_id = ?, last_name = 'alpha' WHERE id = ?").param(coach.id).param(it.id).update() }

        val clients = invites.clients(coach)

        assertEquals(
            listOf(
                requested.account.id to InviteStatus.NEW_INVITE_REQUESTED,
                pending.account.id to InviteStatus.PENDING,
                old.account.id to InviteStatus.EXPIRED,
            ),
            clients.invites.map { it.account.id to it.status },
        )
        assertEquals(listOf("alpha", "Beta"), clients.active.map { it.lastName })
    }
}
