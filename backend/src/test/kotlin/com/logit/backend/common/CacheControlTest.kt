package com.logit.backend.common

import com.logit.backend.support.IntegrationTest
import org.hamcrest.Matchers.containsString
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post

/** Every API response forbids caching, so Cloudflare and the device never store it (research R16). */
class CacheControlTest : IntegrationTest() {

    @Test
    fun `successful, failed and unauthenticated API responses carry no-store`() {
        val token = createSession(createUser().id)

        mockMvc.get("/api/v1/me") { header("Authorization", "Bearer $token") }
            .andExpect { header { string("Cache-Control", containsString("no-store")) } }
        mockMvc.get("/api/v1/legal")
            .andExpect { header { string("Cache-Control", containsString("no-store")) } }
        mockMvc.get("/api/v1/me")
            .andExpect { header { string("Cache-Control", containsString("no-store")) } }
        mockMvc.post("/api/v1/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email":"nobody@example.com","password":"wrong password here"}"""
        }.andExpect { header { string("Cache-Control", containsString("no-store")) } }
    }
}
