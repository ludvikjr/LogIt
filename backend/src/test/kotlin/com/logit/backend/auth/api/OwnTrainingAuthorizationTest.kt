package com.logit.backend.auth.api

import com.logit.backend.auth.persistence.Role
import com.logit.backend.support.IntegrationTest
import org.junit.jupiter.api.Test
import org.springframework.data.repository.findByIdOrNull
import org.springframework.test.web.servlet.put
import kotlin.test.assertNull

/** Authorization of `PUT /api/v1/coach/own-training` (003 FR-013, constitution III). */
class OwnTrainingAuthorizationTest : IntegrationTest() {

    @Test
    fun `without a session returns 401`() {
        mockMvc.put("/api/v1/coach/own-training").andExpect {
            status { isUnauthorized() }
            jsonPath("$.code") { value("UNAUTHENTICATED") }
        }
    }

    @Test
    fun `a client cannot turn own training on`() {
        val client = createUser(role = Role.CLIENT)
        mockMvc.put("/api/v1/coach/own-training") { header("Authorization", "Bearer ${createSession(client.id)}") }
            .andExpect {
                status { isForbidden() }
                jsonPath("$.code") { value("FORBIDDEN") }
            }
        assertNull(users.findByIdOrNull(client.id)!!.coachId)
    }
}
