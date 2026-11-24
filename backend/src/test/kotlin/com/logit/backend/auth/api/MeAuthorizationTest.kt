package com.logit.backend.auth.api

import com.logit.backend.auth.persistence.Role
import com.logit.backend.support.IntegrationTest
import org.junit.jupiter.api.Test
import org.springframework.test.web.servlet.get
import java.time.Duration

/** Authorization of `GET /api/v1/me` (constitution III, FR-009, SC-005). */
class MeAuthorizationTest : IntegrationTest() {

    @Test
    fun `without a token returns 401`() {
        mockMvc.get("/api/v1/me").andExpect {
            status { isUnauthorized() }
            jsonPath("$.code") { value("UNAUTHENTICATED") }
        }
    }

    @Test
    fun `with an unknown token returns 401`() {
        mockMvc.get("/api/v1/me") { header("Authorization", "Bearer not-a-real-token") }
            .andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `with a revoked token returns 401`() {
        val user = createUser()
        val token = createSession(user.id)
        sessions.revokeAll(user.id)
        mockMvc.get("/api/v1/me") { header("Authorization", "Bearer $token") }
            .andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `with an expired session returns 401`() {
        val token = createSession(createUser().id)
        clock.advance(Duration.ofDays(31))
        mockMvc.get("/api/v1/me") { header("Authorization", "Bearer $token") }
            .andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `returns only the user the session belongs to`() {
        val coach = createUser(email = "coach@example.com", ownTraining = true)
        val client = createUser(email = "client@example.com", role = Role.CLIENT)
        createSession(coach.id)
        val clientToken = createSession(client.id)

        mockMvc.get("/api/v1/me") { header("Authorization", "Bearer $clientToken") }.andExpect {
            status { isOk() }
            header { string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")) }
            jsonPath("$.id") { value(client.id.toString()) }
            jsonPath("$.email") { value("client@example.com") }
            jsonPath("$.role") { value("CLIENT") }
            jsonPath("$.ownTrainingEnabled") { value(false) }
        }
    }

    @Test
    fun `coach with own training is reported as such`() {
        val coach = createUser(ownTraining = true)
        mockMvc.get("/api/v1/me") { header("Authorization", "Bearer ${createSession(coach.id)}") }.andExpect {
            jsonPath("$.role") { value("COACH") }
            jsonPath("$.ownTrainingEnabled") { value(true) }
        }
    }
}
