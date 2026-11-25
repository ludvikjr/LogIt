package com.logit.backend.auth.api

import com.logit.backend.auth.persistence.Role
import com.logit.backend.support.IntegrationTest
import org.junit.jupiter.api.Test
import org.springframework.data.repository.findByIdOrNull
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.put
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Turning own training on after signup (003 US3, FR-010, FR-012, research R2). */
class OwnTrainingIntegrationTest : IntegrationTest() {

    @Test
    fun `turns own training on for the caller`() {
        val coach = createUser()
        val token = createSession(coach.id)

        mockMvc.put("/api/v1/coach/own-training") { header("Authorization", "Bearer $token") }.andExpect {
            status { isOk() }
            jsonPath("$.id") { value(coach.id.toString()) }
            jsonPath("$.role") { value("COACH") }
            jsonPath("$.ownTrainingEnabled") { value(true) }
        }
        mockMvc.get("/api/v1/me") { header("Authorization", "Bearer $token") }
            .andExpect { jsonPath("$.ownTrainingEnabled") { value(true) } }
        assertEquals(coach.id, users.findByIdOrNull(coach.id)!!.coachId)
    }

    @Test
    fun `a repeated call keeps own training on`() {
        val coach = createUser(ownTraining = true)
        val token = createSession(coach.id)
        repeat(2) {
            mockMvc.put("/api/v1/coach/own-training") { header("Authorization", "Bearer $token") }.andExpect {
                status { isOk() }
                jsonPath("$.ownTrainingEnabled") { value(true) }
            }
        }
        assertEquals(coach.id, users.findByIdOrNull(coach.id)!!.coachId)
    }

    @Test
    fun `no other account changes`() {
        val coach = createUser()
        val otherCoach = createUser()
        val client = createUser(email = "client@example.com", role = Role.CLIENT)
        jdbc.sql("UPDATE user_account SET coach_id = ? WHERE id = ?").param(coach.id).param(client.id).update()

        mockMvc.put("/api/v1/coach/own-training") { header("Authorization", "Bearer ${createSession(coach.id)}") }
            .andExpect { status { isOk() } }
        assertNull(users.findByIdOrNull(otherCoach.id)!!.coachId)
        assertEquals(coach.id, users.findByIdOrNull(client.id)!!.coachId)
    }

    @Test
    fun `the coach does not appear among their own active clients`() {
        val coach = createUser()
        val token = createSession(coach.id)
        mockMvc.put("/api/v1/coach/own-training") { header("Authorization", "Bearer $token") }
            .andExpect { status { isOk() } }
        mockMvc.get("/api/v1/coach/clients") { header("Authorization", "Bearer $token") }.andExpect {
            status { isOk() }
            jsonPath("$.active.length()") { value(0) }
        }
    }
}
