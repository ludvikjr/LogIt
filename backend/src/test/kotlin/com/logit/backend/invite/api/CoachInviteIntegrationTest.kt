package com.logit.backend.invite.api

import com.logit.backend.support.IntegrationTest
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** `POST /coach/invites` and `GET /coach/clients` (US1, contracts/invites-api.yaml, contracts/invite-link.md). */
class CoachInviteIntegrationTest : IntegrationTest() {

    private fun invite(token: String, body: String): ResultActionsDsl = mockMvc.post("/api/v1/coach/invites") {
        header("Authorization", "Bearer $token")
        contentType = MediaType.APPLICATION_JSON
        content = body
    }

    @Test
    fun `invite is created, emailed and listed as pending`() {
        val coach = createUser(email = "coach@example.com")
        jdbc.sql("UPDATE user_account SET first_name = 'David' WHERE id = ?").param(coach.id).update()
        val token = createSession(coach.id)

        invite(token, """{"firstName":"Jana","lastName":"Nová","email":"Jana.Nova@Example.com"}""").andExpect {
            status { isCreated() }
            jsonPath("$.email") { value("jana.nova@example.com") }
            jsonPath("$.status") { value("PENDING") }
            jsonPath("$.expiresAt") { value("2026-12-01T10:00:00Z") }
        }

        val message = awaitMails(1).single()
        assertEquals("jana.nova@example.com", message.to)
        assertEquals("David invited you to train together", message.subject)
        assertEquals("David via LogIt", message.fromName)
        assertTrue(message.text.contains("Hi Jana,"))
        assertTrue(message.text.contains("/r/invite#token="))
        assertTrue(message.text.contains("expires on Dec 1, 2026"))
        val html = assertNotNull(message.html)
        assertTrue(html.contains("Accept invite"))
        assertTrue(html.contains("/r/invite#token=${tokenFrom(message)}"))

        awaitEmailLogSettled()
        val log = jdbc.sql("SELECT row_to_json(e)::text FROM email_log e").query(String::class.java).single()
        assertTrue(log.contains("CLIENT_INVITE"))
        assertTrue(log.contains("SENT"))
        assertFalse(log.contains(tokenFrom(message)))
        assertFalse(log.contains("/r/invite"))

        mockMvc.get("/api/v1/coach/clients") { header("Authorization", "Bearer $token") }.andExpect {
            status { isOk() }
            jsonPath("$.invites[0].firstName") { value("Jana") }
            jsonPath("$.invites[0].status") { value("PENDING") }
            jsonPath("$.invites[0].newInviteRequestedAt") { doesNotExist() }
            jsonPath("$.active.length()") { value(0) }
        }
    }

    @Test
    fun `taken email answers 409 at the email field and sends nothing`() {
        val token = createSession(createUser(email = "coach@example.com").id)
        invite(token, """{"firstName":"Jana","lastName":"Nová","email":"coach@example.com"}""").andExpect {
            status { isConflict() }
            jsonPath("$.code") { value("EMAIL_TAKEN") }
            jsonPath("$.errors[0].field") { value("email") }
        }
        Thread.sleep(200)
        assertTrue(mail.sent.isEmpty())
    }

    @Test
    fun `invalid input answers 422`() {
        val token = createSession(createUser().id)
        invite(token, """{"firstName":"","lastName":"Nová","email":"nope"}""").andExpect {
            status { isUnprocessableContent() }
            jsonPath("$.code") { value("VALIDATION_FAILED") }
            jsonPath("$.errors[?(@.field == 'firstName')].code") { value("NAME_REQUIRED") }
            jsonPath("$.errors[?(@.field == 'email')].code") { value("EMAIL_INVALID") }
        }
    }

    @Test
    fun `email assets are public`() {
        mockMvc.get("/email/logit-icon.png").andExpect { status { isOk() } }
    }

    @Test
    fun `control characters in the coach name cannot add email headers`() {
        val coach = createUser()
        jdbc.sql("UPDATE user_account SET first_name = ? WHERE id = ?").param("David\r\nBcc: evil@example.com").param(coach.id).update()
        invite(createSession(coach.id), """{"firstName":"Jana","lastName":"Nová","email":"jana@example.com"}""").andExpect { status { isCreated() } }
        val message = awaitMails(1).single()
        assertFalse(message.subject.contains('\n') || message.subject.contains('\r'))
        assertFalse(message.fromName.orEmpty().contains('\n'))
        assertEquals("jana@example.com", message.to)
    }
}
