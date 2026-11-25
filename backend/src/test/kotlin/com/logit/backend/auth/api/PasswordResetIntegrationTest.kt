package com.logit.backend.auth.api

import com.logit.backend.support.IntegrationTest
import org.hamcrest.Matchers.containsString
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.time.Duration
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Password reset endpoints (UC10 3a, 3a.4a, 3a.5a; contracts/auth-api.yaml, deep-links.md). */
class PasswordResetIntegrationTest : IntegrationTest() {

    private fun post(path: String, json: String) = mockMvc.post("/api/v1/auth/password-reset$path") {
        contentType = MediaType.APPLICATION_JSON
        content = json
    }

    @Test
    fun `request answers 202 identically for existing and unknown emails`() {
        createUser(email = "coach@example.com")
        val existing = post("", """{"email":"Coach@Example.com"}""").andExpect { status { isAccepted() } }
            .andReturn().response.contentAsString
        val unknown = post("", """{"email":"nobody@example.com"}""").andExpect { status { isAccepted() } }
            .andReturn().response.contentAsString
        assertEquals(existing, unknown)
        assertEquals(1, sentEmails(1).size)
    }

    @Test
    fun `request rejects an invalid email format`() {
        post("", """{"email":"not-an-email"}""").andExpect {
            status { isUnprocessableContent() }
            jsonPath("$.errors[0].code") { value("EMAIL_INVALID") }
        }
    }

    @Test
    fun `full flow - email, verify, complete, log in with the new password`() {
        createUser(email = "coach@example.com", password = DEFAULT_PASSWORD)
        post("", """{"email":"coach@example.com"}""")
        val message = sentEmails(1).single()
        assertEquals("coach@example.com", message.recipient)
        assertTrue(message.body.contains("/r/reset-password#token="))
        val token = tokenFrom(message)

        post("/verify", """{"token":"$token"}""").andExpect {
            status { isOk() }
            jsonPath("$.email") { value("coach@example.com") }
        }
        post("/complete", """{"token":"$token","newPassword":"short"}""").andExpect {
            status { isUnprocessableContent() }
            jsonPath("$.errors[0].code") { value("PASSWORD_TOO_SHORT") }
        }
        post("/complete", """{"token":"$token","newPassword":"a brand new passphrase"}""").andExpect {
            status { isOk() }
            jsonPath("$.email") { value("coach@example.com") }
        }

        val login = { password: String ->
            mockMvc.post("/api/v1/auth/login") {
                contentType = MediaType.APPLICATION_JSON
                content = """{"email":"coach@example.com","password":"$password"}"""
            }
        }
        login("a brand new passphrase").andExpect { status { isOk() } }
        login(DEFAULT_PASSWORD).andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `used, expired and unknown tokens answer 410`() {
        createUser(email = "coach@example.com")
        post("", """{"email":"coach@example.com"}""")
        val token = tokenFrom(sentEmails(1).single())
        post("/complete", """{"token":"$token","newPassword":"a brand new passphrase"}""").andExpect { status { isOk() } }

        post("/verify", """{"token":"$token"}""").andExpect {
            status { isGone() }
            jsonPath("$.code") { value("RESET_LINK_INVALID") }
        }
        post("/verify", """{"token":"unknown"}""").andExpect { status { isGone() } }

        post("", """{"email":"coach@example.com"}""")
        val second = tokenFrom(sentEmails(2).last())
        clock.advance(Duration.ofHours(1))
        post("/complete", """{"token":"$second","newPassword":"a brand new passphrase"}""").andExpect { status { isGone() } }
    }

    @Test
    fun `resend sends a new link for an expired token`() {
        createUser(email = "coach@example.com")
        post("", """{"email":"coach@example.com"}""")
        val expired = tokenFrom(sentEmails(1).single())
        clock.advance(Duration.ofHours(2))
        post("/resend", """{"token":"$expired"}""").andExpect { status { isAccepted() } }
        val fresh = tokenFrom(sentEmails(2).last())
        post("/verify", """{"token":"$fresh"}""").andExpect { status { isOk() } }
        post("/resend", """{"token":"unknown"}""").andExpect { status { isAccepted() } }
    }

    @Test
    fun `email log records metadata only`() {
        createUser(email = "coach@example.com")
        post("", """{"email":"coach@example.com"}""")
        val token = tokenFrom(sentEmails(1).single())

        val row = jdbc.sql("SELECT * FROM email_log").query { rs, _ ->
            listOf(rs.getString("recipient"), rs.getString("type"), rs.getString("status"), rs.getString("error"))
        }.single()
        assertEquals(listOf("coach@example.com", "PASSWORD_RESET", "PENDING", null), row)
        val allColumns = jdbc.sql("SELECT row_to_json(e)::text FROM email_log e").query(String::class.java).single()
        assertFalse(allColumns.contains(token))
        assertFalse(allColumns.contains("reset-password"))
    }

    @Test
    fun `landing page and association files are public`() {
        mockMvc.get("/r/reset-password").andExpect {
            status { isOk() }
            content { string(containsString("Open in LogIt")) }
            content { string(containsString("logit://reset-password")) }
        }
        mockMvc.get("/r/invite").andExpect {
            status { isOk() }
            content { string(containsString("logit://invite")) }
        }
        mockMvc.get("/r/unknown").andExpect { status { isNotFound() } }
        mockMvc.get("/.well-known/assetlinks.json").andExpect { status { isOk() } }
        mockMvc.get("/.well-known/apple-app-site-association").andExpect {
            status { isOk() }
            jsonPath("$.applinks.details") { isArray() }
        }
    }
}
