package com.logit.backend.auth.api

import com.logit.backend.support.IntegrationTest
import org.junit.jupiter.api.Test
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post

/** Authorization of `POST /api/v1/auth/logout` (UC10 5a, FR-024, constitution III). */
class LogoutAuthorizationTest : IntegrationTest() {

    private fun me(token: String) = mockMvc.get("/api/v1/me") { header("Authorization", "Bearer $token") }

    @Test
    fun `without a token returns 401`() {
        mockMvc.post("/api/v1/auth/logout").andExpect {
            status { isUnauthorized() }
            jsonPath("$.code") { value("UNAUTHENTICATED") }
        }
    }

    @Test
    fun `revokes only the caller's session`() {
        val user = createUser()
        val other = createUser()
        val phone = createSession(user.id)
        val tablet = createSession(user.id)
        val othersSession = createSession(other.id)

        mockMvc.post("/api/v1/auth/logout") { header("Authorization", "Bearer $phone") }
            .andExpect { status { isNoContent() } }

        me(phone).andExpect { status { isUnauthorized() } }
        me(tablet).andExpect { status { isOk() } }
        me(othersSession).andExpect { status { isOk() } }
    }

    @Test
    fun `a logged-out token cannot log out again`() {
        val token = createSession(createUser().id)
        mockMvc.post("/api/v1/auth/logout") { header("Authorization", "Bearer $token") }
            .andExpect { status { isNoContent() } }
        mockMvc.post("/api/v1/auth/logout") { header("Authorization", "Bearer $token") }
            .andExpect { status { isUnauthorized() } }
    }
}
