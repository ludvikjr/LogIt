package com.logit.backend.common

import com.logit.backend.common.config.LogItProperties
import com.logit.backend.support.IntegrationTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.http.MediaType
import org.springframework.test.context.TestPropertySource
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import kotlin.test.assertFalse

/**
 * FR-019: no password, session token or reset token appears in the logs, even with debug
 * logging of the web layer, the application and Hibernate (SQL and bound parameters) turned on.
 */
@ExtendWith(OutputCaptureExtension::class)
@TestPropertySource(
    properties = [
        "logging.level.org.springframework.web=DEBUG",
        "logging.level.org.springframework.security=DEBUG",
        "logging.level.com.logit=DEBUG",
        "logging.level.org.hibernate.SQL=DEBUG",
        "logging.level.org.hibernate.orm.jdbc.bind=TRACE",
    ],
)
class LogSafetyTest : IntegrationTest() {

    @Autowired lateinit var properties: LogItProperties

    private fun post(path: String, json: String, token: String? = null) = mockMvc.post(path) {
        contentType = MediaType.APPLICATION_JSON
        content = json
        token?.let { header("Authorization", "Bearer $it") }
    }

    @Test
    fun `signup, login, reset and logout never log secrets`(output: CapturedOutput) {
        val signupPassword = "first secret passphrase"
        val newPassword = "second secret passphrase"
        val wrongPassword = "wrong secret passphrase"

        val signupToken = post(
            "/api/v1/auth/signup",
            """{"firstName":"David","lastName":"Cerny","email":"david@example.com","password":"$signupPassword",
               "ownTrainingEnabled":false,"consentVersion":"${properties.legal.version}"}""",
        ).andReturn().response.contentAsString.let { Regex("\"token\":\"([^\"]+)\"").find(it)!!.groupValues[1] }

        post("/api/v1/auth/login", """{"email":"david@example.com","password":"$wrongPassword"}""")
        mockMvc.get("/api/v1/me") { header("Authorization", "Bearer $signupToken") }

        post("/api/v1/auth/password-reset", """{"email":"david@example.com"}""")
        val resetToken = tokenFrom(awaitMails(1).single())
        awaitEmailLogSettled()
        post("/api/v1/auth/password-reset/verify", """{"token":"$resetToken"}""")
        post("/api/v1/auth/password-reset/complete", """{"token":"$resetToken","newPassword":"$newPassword"}""")

        val loginToken = post("/api/v1/auth/login", """{"email":"david@example.com","password":"$newPassword"}""")
            .andReturn().response.contentAsString.let { Regex("\"token\":\"([^\"]+)\"").find(it)!!.groupValues[1] }
        post("/api/v1/auth/logout", "{}", loginToken)

        val logs = output.all
        listOf(signupPassword, newPassword, wrongPassword, signupToken, resetToken, loginToken).forEach { secret ->
            assertFalse(logs.contains(secret), "A secret value appeared in the logs")
        }
    }

    @Test
    fun `invite and activation never log secrets or health data`(output: CapturedOutput) {
        val coachToken = createSession(createUser().id)
        post("/api/v1/coach/invites", """{"firstName":"Jana","lastName":"Nova","email":"jana@example.com"}""", coachToken)
        val inviteToken = tokenFrom(awaitMails(1).single())
        awaitEmailLogSettled()
        post("/api/v1/invites/verify", """{"token":"$inviteToken"}""")
        val password = "client secret passphrase"
        val sessionToken = post(
            "/api/v1/invites/activate",
            """{"token":"$inviteToken","password":"$password","firstName":"Jana","lastName":"Nova",
               "dateOfBirth":"1987-06-13","heightCm":173,"weightKg":71.3,"phone":"+420777888999",
               "consentVersion":"${properties.legal.version}"}""",
        ).andReturn().response.contentAsString.let { Regex("\"token\":\"([^\"]+)\"").find(it)!!.groupValues[1] }

        val logs = output.all
        listOf(password, inviteToken, sessionToken, "1987-06-13", "71.3", "+420777888999").forEach { secret ->
            assertFalse(logs.contains(secret), "A secret or health value appeared in the logs: ${secret.take(4)}…")
        }
        assertFalse(Regex("\\b173\\b").containsMatchIn(logs.replace(Regex("\\d{4}-\\d{2}-\\d{2}T[\\d:.+]+"), "")), "Height appeared in the logs")
    }
}
