package com.logit.backend.auth.api

import com.logit.backend.auth.persistence.Role
import com.logit.backend.support.IntegrationTest
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.post
import java.time.Duration
import kotlin.test.assertEquals

/** `POST /api/v1/auth/login` (UC10 main flow, 4a; FR-003 – FR-008; SC-004). */
class LoginIntegrationTest : IntegrationTest() {

    private fun login(email: String, password: String): ResultActionsDsl = mockMvc.post("/api/v1/auth/login") {
        contentType = MediaType.APPLICATION_JSON
        content = """{"email":"$email","password":"$password"}"""
    }

    @Test
    fun `coach and client log in with their role`() {
        createUser(email = "coach@example.com")
        createUser(email = "client@example.com", role = Role.CLIENT)

        login("coach@example.com", DEFAULT_PASSWORD).andExpect {
            status { isOk() }
            jsonPath("$.token") { isString() }
            jsonPath("$.user.role") { value("COACH") }
        }
        login("client@example.com", DEFAULT_PASSWORD).andExpect {
            status { isOk() }
            jsonPath("$.user.role") { value("CLIENT") }
        }
    }

    @Test
    fun `email is matched regardless of case and spaces`() {
        createUser(email = "coach@example.com")
        login("  Coach@Example.COM ", DEFAULT_PASSWORD).andExpect { status { isOk() } }
    }

    @Test
    fun `wrong password and unknown email get the identical response`() {
        createUser(email = "coach@example.com")
        val wrongPassword = login("coach@example.com", "wrong password here").andExpect {
            status { isUnauthorized() }
            jsonPath("$.code") { value("INVALID_CREDENTIALS") }
        }.andReturn().response.contentAsString
        val unknownEmail = login("nobody@example.com", "wrong password here").andExpect {
            status { isUnauthorized() }
        }.andReturn().response.contentAsString
        assertEquals(wrongPassword, unknownEmail)
    }

    @Test
    fun `account without a role cannot log in`() {
        createUser(email = "norole@example.com", role = null)
        login("norole@example.com", DEFAULT_PASSWORD).andExpect {
            status { isUnauthorized() }
            jsonPath("$.code") { value("INVALID_CREDENTIALS") }
        }
    }

    @Test
    fun `invited account answers like an unknown email`() {
        createInvitedClient(email = "invited@example.com")
        val invited = login("invited@example.com", DEFAULT_PASSWORD).andExpect {
            status { isUnauthorized() }
            jsonPath("$.code") { value("INVALID_CREDENTIALS") }
        }.andReturn().response.contentAsString
        val unknown = login("nobody@example.com", DEFAULT_PASSWORD).andReturn().response.contentAsString
        assertEquals(unknown, invited)
    }

    @Test
    fun `five failures lock the email for 15 minutes, even for the correct password`() {
        createUser(email = "coach@example.com")
        repeat(5) { login("coach@example.com", "wrong password here").andExpect { status { isUnauthorized() } } }

        login("coach@example.com", DEFAULT_PASSWORD).andExpect {
            status { isTooManyRequests() }
            jsonPath("$.code") { value("TOO_MANY_ATTEMPTS") }
            header { string("Retry-After", "900") }
        }

        clock.advance(Duration.ofMinutes(15))
        login("coach@example.com", DEFAULT_PASSWORD).andExpect { status { isOk() } }
    }

    @Test
    fun `unknown email is locked the same way`() {
        repeat(5) { login("nobody@example.com", "wrong password here") }
        login("nobody@example.com", "wrong password here").andExpect {
            status { isTooManyRequests() }
            jsonPath("$.code") { value("TOO_MANY_ATTEMPTS") }
        }
    }

    @Test
    fun `successful login resets the failure count`() {
        createUser(email = "coach@example.com")
        repeat(4) { login("coach@example.com", "wrong password here") }
        login("coach@example.com", DEFAULT_PASSWORD).andExpect { status { isOk() } }
        repeat(4) { login("coach@example.com", "wrong password here") }
        login("coach@example.com", DEFAULT_PASSWORD).andExpect { status { isOk() } }
    }
}
