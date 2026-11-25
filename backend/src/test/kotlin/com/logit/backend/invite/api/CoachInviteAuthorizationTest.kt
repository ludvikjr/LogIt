package com.logit.backend.invite.api

import com.logit.backend.auth.persistence.Role
import com.logit.backend.support.IntegrationTest
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post

/** Coach endpoints require a coach session and are scoped by the caller (research R11, constitution III). */
class CoachInviteAuthorizationTest : IntegrationTest() {

    private val body = """{"firstName":"Jana","lastName":"Nová","email":"jana@example.com"}"""

    @Test
    fun `no session answers 401`() {
        mockMvc.post("/api/v1/coach/invites") { contentType = MediaType.APPLICATION_JSON; content = body }
            .andExpect { status { isUnauthorized() }; jsonPath("$.code") { value("UNAUTHENTICATED") } }
        mockMvc.get("/api/v1/coach/clients").andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `client session answers 403`() {
        val token = createSession(createUser(role = Role.CLIENT).id)
        mockMvc.post("/api/v1/coach/invites") {
            header("Authorization", "Bearer $token"); contentType = MediaType.APPLICATION_JSON; content = body
        }.andExpect { status { isForbidden() }; jsonPath("$.code") { value("FORBIDDEN") } }
        mockMvc.get("/api/v1/coach/clients") { header("Authorization", "Bearer $token") }
            .andExpect { status { isForbidden() }; jsonPath("$.code") { value("FORBIDDEN") } }
    }

    @Test
    fun `another coach does not see the invite`() {
        val first = createSession(createUser().id)
        val second = createSession(createUser().id)
        mockMvc.post("/api/v1/coach/invites") {
            header("Authorization", "Bearer $first"); contentType = MediaType.APPLICATION_JSON; content = body
        }.andExpect { status { isCreated() } }

        mockMvc.get("/api/v1/coach/clients") { header("Authorization", "Bearer $first") }
            .andExpect { jsonPath("$.invites.length()") { value(1) } }
        mockMvc.get("/api/v1/coach/clients") { header("Authorization", "Bearer $second") }
            .andExpect { status { isOk() }; jsonPath("$.invites.length()") { value(0) }; jsonPath("$.active.length()") { value(0) } }
    }
}
