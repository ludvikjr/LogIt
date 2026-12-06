package com.logit.backend.invite.api

import com.logit.backend.support.IntegrationTest
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import kotlin.test.assertEquals

/** `/invites/verify` and `/invites/activate` (US2, contracts/invites-api.yaml). */
class InviteActivationIntegrationTest : IntegrationTest() {

    private fun post(path: String, body: String, token: String? = null): ResultActionsDsl = mockMvc.post("/api/v1$path") {
        token?.let { header("Authorization", "Bearer $it") }
        contentType = MediaType.APPLICATION_JSON
        content = body
    }

    private fun version(): String =
        mockMvc.get("/api/v1/legal").andReturn().response.contentAsString.substringAfter("\"version\":\"").substringBefore('"')

    private fun activation(token: String, password: String = "a brand new passphrase", dob: String = "1996-03-04") = """
        {"token":"$token","password":"$password","firstName":"Jana","lastName":"Nová","dateOfBirth":"$dob",
         "heightCm":170,"weightKg":64.5,"phone":"+420601234567","consentVersion":"${version()}",
         "healthDataConsent":true}
    """.trimIndent()

    private fun invite(coachToken: String, email: String = "jana@example.com") =
        post("/coach/invites", """{"firstName":"Jana","lastName":"Nová","email":"$email"}""", coachToken).andExpect { status { isCreated() } }

    @Test
    fun `client activates the account and the coach sees them as active`() {
        val coach = createUser(email = "coach@example.com")
        jdbc.sql("UPDATE user_account SET first_name = 'David' WHERE id = ?").param(coach.id).update()
        val coachToken = createSession(coach.id)
        val otherCoachToken = createSession(createUser().id)
        invite(coachToken)
        val token = tokenFrom(sentEmails(1).single())

        post("/invites/verify", """{"token":"$token"}""").andExpect {
            status { isOk() }
            jsonPath("$.status") { value("VALID") }
            jsonPath("$.invite.coachFirstName") { value("David") }
            jsonPath("$.invite.email") { value("jana@example.com") }
            jsonPath("$.invite.expiresAt") { value("2026-12-01T10:00:00Z") }
        }

        val session = post("/invites/activate", activation(token)).andExpect {
            status { isCreated() }
            jsonPath("$.user.role") { value("CLIENT") }
            jsonPath("$.user.email") { value("jana@example.com") }
        }.andReturn().response.contentAsString.substringAfter("\"token\":\"").substringBefore('"')

        mockMvc.get("/api/v1/me") { header("Authorization", "Bearer $session") }.andExpect { status { isOk() } }
        post("/auth/login", """{"email":"jana@example.com","password":"a brand new passphrase"}""").andExpect { status { isOk() } }
        assertEquals(1L, jdbc.sql("SELECT count(*) FROM terms_consent WHERE health_data_consent").query(Long::class.javaObjectType).single())
        assertEquals(1L, jdbc.sql("SELECT count(*) FROM client_details WHERE height_cm = 170").query(Long::class.javaObjectType).single())

        mockMvc.get("/api/v1/coach/clients") { header("Authorization", "Bearer $coachToken") }.andExpect {
            jsonPath("$.invites.length()") { value(0) }
            jsonPath("$.active[0].firstName") { value("Jana") }
        }
        mockMvc.get("/api/v1/coach/clients") { header("Authorization", "Bearer $otherCoachToken") }.andExpect {
            jsonPath("$.active.length()") { value(0) }
        }

        post("/invites/verify", """{"token":"$token"}""").andExpect { jsonPath("$.status") { value("USED") } }
        post("/invites/activate", activation(token)).andExpect {
            status { isGone() }
            jsonPath("$.code") { value("INVITE_LINK_INVALID") }
        }
    }

    @Test
    fun `verify reports unknown and replaced links without invite data`() {
        post("/invites/verify", """{"token":"unknown-token-value-123456"}""").andExpect {
            jsonPath("$.status") { value("UNKNOWN") }
            jsonPath("$.invite") { doesNotExist() }
            jsonPath("$.coachFirstName") { doesNotExist() }
        }
        val coach = createUser()
        val coachToken = createSession(coach.id)
        invite(coachToken)
        val first = tokenFrom(sentEmails(1).single())
        clock.advance(java.time.Duration.ofDays(8))
        invite(coachToken)
        post("/invites/verify", """{"token":"$first"}""").andExpect {
            jsonPath("$.status") { value("REPLACED") }
            jsonPath("$.invite") { doesNotExist() }
        }
    }

    @Test
    fun `invalid details answer 422 with field codes`() {
        invite(createSession(createUser().id))
        val token = tokenFrom(sentEmails(1).single())
        post("/invites/activate", activation(token, password = "short", dob = "2020-01-01")).andExpect {
            status { isUnprocessableContent() }
            jsonPath("$.errors[?(@.field == 'password')].code") { value("PASSWORD_TOO_SHORT") }
            jsonPath("$.errors[?(@.field == 'dateOfBirth')].code") { value("TOO_YOUNG") }
        }
    }
}
