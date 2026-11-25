package com.logit.backend.invite.api

import com.logit.backend.auth.persistence.Role
import com.logit.backend.support.IntegrationTest
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.time.Duration

/** Expired invite, request for a new one and resend over HTTP (US3, contracts/invites-api.yaml). */
class InviteResendIntegrationTest : IntegrationTest() {

    private fun post(path: String, body: String, token: String? = null): ResultActionsDsl = mockMvc.post("/api/v1$path") {
        token?.let { header("Authorization", "Bearer $it") }
        contentType = MediaType.APPLICATION_JSON
        content = body
    }

    private val inviteBody = """{"firstName":"Jana","lastName":"Nová","email":"jana@example.com"}"""

    private fun inviteAndExpire(coachToken: String): Pair<String, String> {
        val clientId = post("/coach/invites", inviteBody, coachToken).andExpect { status { isCreated() } }
            .andReturn().response.contentAsString.substringAfter("\"clientId\":\"").substringBefore('"')
        val link = tokenFrom(sentEmails(1).single())
        clock.advance(Duration.ofDays(7))
        return clientId to link
    }

    @Test
    fun `expired link, request, resend and the new link`() {
        val coach = createUser()
        jdbc.sql("UPDATE user_account SET first_name = 'David' WHERE id = ?").param(coach.id).update()
        val coachToken = createSession(coach.id)
        val (clientId, link) = inviteAndExpire(coachToken)

        post("/invites/verify", """{"token":"$link"}""").andExpect {
            status { isOk() }
            jsonPath("$.status") { value("EXPIRED") }
            jsonPath("$.coachFirstName") { value("David") }
            jsonPath("$.invite") { doesNotExist() }
        }
        post("/invites/request-new", """{"token":"$link"}""").andExpect { status { isAccepted() } }
        mockMvc.get("/api/v1/coach/clients") { header("Authorization", "Bearer $coachToken") }.andExpect {
            jsonPath("$.invites[0].status") { value("NEW_INVITE_REQUESTED") }
            jsonPath("$.invites[0].newInviteRequestedAt") { exists() }
        }

        post("/coach/invites/$clientId/resend", inviteBody, coachToken).andExpect {
            status { isCreated() }
            jsonPath("$.status") { value("PENDING") }
        }
        mockMvc.get("/api/v1/coach/clients") { header("Authorization", "Bearer $coachToken") }.andExpect {
            jsonPath("$.invites[0].status") { value("PENDING") }
            jsonPath("$.invites[0].newInviteRequestedAt") { doesNotExist() }
        }
        post("/invites/verify", """{"token":"$link"}""").andExpect { jsonPath("$.status") { value("REPLACED") } }
        val fresh = tokenFrom(sentEmails(2).last())
        post("/invites/verify", """{"token":"$fresh"}""").andExpect { jsonPath("$.status") { value("VALID") } }
    }

    @Test
    fun `request-new answers 202 for any token`() {
        post("/invites/request-new", """{"token":"unknown-token-value-123456"}""").andExpect { status { isAccepted() } }
        post("/invites/request-new", """{}""").andExpect { status { isAccepted() } }
        val coachToken = createSession(createUser().id)
        post("/coach/invites", inviteBody, coachToken)
        val pending = tokenFrom(sentEmails(1).single())
        post("/invites/request-new", """{"token":"$pending"}""").andExpect { status { isAccepted() } }
        mockMvc.get("/api/v1/coach/clients") { header("Authorization", "Bearer $coachToken") }.andExpect {
            jsonPath("$.invites[0].status") { value("PENDING") }
        }
    }

    @Test
    fun `resend authorization and conflicts`() {
        val coachToken = createSession(createUser().id)
        val otherToken = createSession(createUser().id)
        val clientToken = createSession(createUser(role = Role.CLIENT).id)
        val clientId = post("/coach/invites", inviteBody, coachToken)
            .andReturn().response.contentAsString.substringAfter("\"clientId\":\"").substringBefore('"')

        post("/coach/invites/$clientId/resend", inviteBody).andExpect { status { isUnauthorized() } }
        post("/coach/invites/$clientId/resend", inviteBody, clientToken).andExpect {
            status { isForbidden() }
            jsonPath("$.code") { value("FORBIDDEN") }
        }
        post("/coach/invites/$clientId/resend", inviteBody, coachToken).andExpect {
            status { isConflict() }
            jsonPath("$.code") { value("INVITE_STILL_PENDING") }
        }
        clock.advance(Duration.ofDays(7))
        post("/coach/invites/$clientId/resend", inviteBody, otherToken).andExpect {
            status { isNotFound() }
            jsonPath("$.code") { value("NOT_FOUND") }
        }
        post("/coach/invites/not-a-uuid/resend", inviteBody, coachToken).andExpect { status { isNotFound() } }
        post("/coach/invites/$clientId/resend", inviteBody, coachToken).andExpect { status { isCreated() } }
    }
}
