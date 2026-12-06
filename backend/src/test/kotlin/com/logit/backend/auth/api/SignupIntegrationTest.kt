package com.logit.backend.auth.api

import com.logit.backend.auth.persistence.Role
import com.logit.backend.common.config.LogItProperties
import com.logit.backend.support.IntegrationTest
import org.hamcrest.Matchers.containsInAnyOrder
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.hasSize
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

/** `POST /api/v1/auth/signup` (UC11, FR-010 – FR-018, contracts/auth-api.yaml). */
class SignupIntegrationTest : IntegrationTest() {

    @Autowired lateinit var properties: LogItProperties

    private fun body(
        firstName: String = "David",
        lastName: String = "Černý",
        email: String = "david.cerny@example.com",
        password: String = DEFAULT_PASSWORD,
        ownTraining: Boolean = false,
        consentVersion: String? = properties.legal.version,
        healthDataConsent: Boolean = true,
    ) = """
        {"firstName":"$firstName","lastName":"$lastName","email":"$email","password":"$password",
         "ownTrainingEnabled":$ownTraining,"consentVersion":${consentVersion?.let { "\"$it\"" } ?: "null"},
         "healthDataConsent":$healthDataConsent}
    """

    private fun signup(json: String) = mockMvc.post("/api/v1/auth/signup") {
        contentType = MediaType.APPLICATION_JSON
        content = json
    }

    @Test
    fun `creates a coach account, stores consent and logs the user in`() {
        val result = signup(body()).andExpect {
            status { isCreated() }
            jsonPath("$.user.firstName") { value("David") }
            jsonPath("$.user.email") { value("david.cerny@example.com") }
            jsonPath("$.user.role") { value("COACH") }
            jsonPath("$.user.ownTrainingEnabled") { value(false) }
        }.andReturn()
        val token = Regex("\"token\":\"([^\"]+)\"").find(result.response.contentAsString)!!.groupValues[1]

        mockMvc.get("/api/v1/me") { header("Authorization", "Bearer $token") }
            .andExpect { jsonPath("$.email") { value("david.cerny@example.com") } }

        val user = users.findByEmail("david.cerny@example.com")!!
        assertEquals(Role.COACH, user.role)
        assertNull(user.coachId)
        assertNotEquals(DEFAULT_PASSWORD, user.passwordHash)
        val consent = jdbc.sql("SELECT terms_version, health_data_consent FROM terms_consent WHERE user_id = :id")
            .param("id", user.id).query { rs, _ -> rs.getString(1) to rs.getBoolean(2) }.single()
        assertEquals(properties.legal.version to true, consent)
    }

    @Test
    fun `own training makes the coach their own coach`() {
        signup(body(ownTraining = true)).andExpect {
            status { isCreated() }
            jsonPath("$.user.ownTrainingEnabled") { value(true) }
        }
        val user = users.findByEmail("david.cerny@example.com")!!
        assertEquals(user.id, user.coachId)
    }

    @Test
    fun `email is normalized`() {
        signup(body(email = "  David.Cerny@Example.com ")).andExpect { status { isCreated() } }
        assertEquals("david.cerny@example.com", users.findByEmail("david.cerny@example.com")!!.email)
    }

    @Test
    fun `email already in use is rejected, also in different case and for a client`() {
        createUser(email = "taken@example.com", role = Role.CLIENT)
        signup(body(email = " TAKEN@example.com")).andExpect {
            status { isConflict() }
            jsonPath("$.code") { value("EMAIL_TAKEN") }
            jsonPath("$.errors[0].field") { value("email") }
        }
    }

    @Test
    fun `reports every invalid field`() {
        signup(
            body(firstName = " ", lastName = "", email = "not-an-email", password = "short", consentVersion = null, healthDataConsent = false),
        )
            .andExpect {
                status { isUnprocessableContent() }
                jsonPath("$.code") { value("VALIDATION_FAILED") }
                jsonPath("$.errors", hasSize<Any>(6))
                jsonPath("$.errors[*].code") {
                    value(
                        containsInAnyOrder(
                            "NAME_REQUIRED", "NAME_REQUIRED", "EMAIL_INVALID", "PASSWORD_TOO_SHORT", "CONSENT_REQUIRED",
                            "HEALTH_DATA_CONSENT_REQUIRED",
                        ),
                    )
                }
            }
        assertEquals(0L, jdbc.sql("SELECT count(*) FROM user_account").query(Long::class.javaObjectType).single())
    }

    @Test
    fun `rejects a common password and an outdated consent version`() {
        signup(body(password = "Password1", consentVersion = "1999-01-v0")).andExpect {
            status { isUnprocessableContent() }
            jsonPath("$.errors[*].code") { value(containsInAnyOrder("PASSWORD_TOO_COMMON", "CONSENT_VERSION_OUTDATED")) }
        }
    }

    @Test
    fun `rejects names longer than 100 characters`() {
        signup(body(firstName = "a".repeat(101))).andExpect {
            status { isUnprocessableContent() }
            jsonPath("$.errors[0].code") { value("NAME_TOO_LONG") }
        }
    }

    @Test
    fun `legal endpoint returns the current version`() {
        mockMvc.get("/api/v1/legal").andExpect {
            status { isOk() }
            jsonPath("$.version") { value(properties.legal.version) }
            jsonPath("$.privacyUrl") { value(properties.privacyUrl) }
            jsonPath("$.termsUrl") { doesNotExist() }
        }
        mockMvc.get("/legal/privacy").andExpect {
            status { isOk() }
            content { string(containsString("Version ${properties.legal.version}")) }
            content { string(containsString(properties.legal.contactEmail)) }
        }
        mockMvc.get("/legal/terms").andExpect { status { isNotFound() } }
    }
}
