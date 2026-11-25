package com.logit.backend.invite.domain

import com.logit.backend.common.api.ApiException
import com.logit.backend.support.IntegrationTest
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.data.repository.findByIdOrNull
import java.time.Duration
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Request for a new invite and resending (UC01 3a, FR-018, FR-021 – FR-023, data-model.md). */
class InviteResendTest : IntegrationTest() {

    @Autowired lateinit var invites: InviteService

    private val command = InviteCommand("Jana", "Nová", "jana@example.com")

    @Test
    fun `a request is recorded once and only for an expired invite`() {
        val coach = createUser()
        val id = invites.invite(coach, command).account.id
        val token = tokenFrom(sentEmails(1).single())

        invites.requestNew(token)
        assertNull(users.findByIdOrNull(id)!!.inviteRequestedAt)

        clock.advance(Duration.ofDays(7))
        invites.requestNew(token)
        val first = assertNotNull(users.findByIdOrNull(id)!!.inviteRequestedAt)
        clock.advance(Duration.ofHours(3))
        invites.requestNew(token)
        assertEquals(first, users.findByIdOrNull(id)!!.inviteRequestedAt)
        invites.requestNew("unknown-token-value-123456")
    }

    @Test
    fun `resend revokes the old link, clears the request and can change names and email`() {
        val coach = createUser()
        val id = invites.invite(coach, command).account.id
        val old = tokenFrom(sentEmails(1).single())
        clock.advance(Duration.ofDays(8))
        invites.requestNew(old)

        val resent = invites.resend(coach, id, InviteCommand("Janička", "Nová", "jana.nova@example.com"))

        assertEquals(InviteStatus.PENDING, resent.status)
        val account = users.findByIdOrNull(id)!!
        assertEquals("jana.nova@example.com", account.email)
        assertEquals("Janička", account.firstName)
        assertNull(account.inviteRequestedAt)
        assertEquals(LinkState.REPLACED, invites.verify(old).state)
        val mail = sentEmails(2).single { it.recipient == "jana.nova@example.com" }
        assertEquals(LinkState.VALID, invites.verify(tokenFrom(mail)).state)
    }

    @Test
    fun `resend only for an expired invite of the caller`() {
        val coach = createUser()
        val other = createUser()
        val id = invites.invite(coach, command).account.id

        assertEquals("INVITE_STILL_PENDING", assertFailsWith<ApiException> { invites.resend(coach, id, command) }.code)
        clock.advance(Duration.ofDays(7))
        assertEquals("NOT_FOUND", assertFailsWith<ApiException> { invites.resend(other, id, command) }.code)
        assertEquals("NOT_FOUND", assertFailsWith<ApiException> { invites.resend(coach, UUID.randomUUID(), command) }.code)
        val active = createUser(email = "taken@example.com")
        assertEquals(
            "EMAIL_TAKEN",
            assertFailsWith<ApiException> { invites.resend(coach, id, InviteCommand("Jana", "Nová", active.email)) }.code,
        )
        invites.resend(coach, id, command)
    }
}
