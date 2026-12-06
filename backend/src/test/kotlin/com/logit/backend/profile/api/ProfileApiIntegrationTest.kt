package com.logit.backend.profile.api

import com.logit.backend.feedback.api.FeedbackTestSupport
import org.junit.jupiter.api.Test
import java.time.Instant

/**
 * 009 FR-001 – FR-005 (research R1 – R3): the profile of the client and the totals of the coach;
 * 012 FR-001: the client's details.
 */
class ProfileApiIntegrationTest : FeedbackTestSupport() {

    @Test
    fun `the client sees the activation month, the coach and the current block`() {
        val f = fixture()
        jdbc.sql("UPDATE user_account SET first_name = 'David' WHERE id = ?").param(f.coach.id).update()
        jdbc.sql("UPDATE user_account SET activated_at = ? WHERE id = ?").param(java.sql.Timestamp.from(Instant.parse("2026-07-15T10:00:00Z"))).param(f.client.id).update()

        get("/api/v1/me/profile", f.clientToken).andExpect {
            status { isOk() }
            jsonPath("$.firstName") { value("Test") }
            jsonPath("$.clientSince") { value("2026-07-15") }
            jsonPath("$.coach.firstName") { value("David") }
            jsonPath("$.currentBlock.id") { value(f.blockId.toString()) }
            jsonPath("$.currentBlock.name") { exists() }
        }
    }

    @Test
    fun `without a block and an activation date the profile has no plan and uses the creation date`() {
        val coach = createUser()
        val client = activeClient(coach)

        get("/api/v1/me/profile", createSession(client.id)).andExpect {
            status { isOk() }
            jsonPath("$.clientSince") { value(TODAY.toString()) }
            jsonPath("$.currentBlock") { doesNotExist() }
            jsonPath("$.coach.firstName") { value("Test") }
        }
    }

    @Test
    fun `the coach's totals count active clients, running blocks and workouts with sent feedback`() {
        val f = fixture()
        jdbc.sql("UPDATE user_account SET coach_id = id WHERE id = ?").param(f.coach.id).update() // own training
        activeClient(f.coach) // without a block
        createInvitedClient("invited-${f.coach.id}@example.com", f.coach.id)
        val reviewed = commentedLog(f)
        sendFeedback(f.coachToken, reviewed).andExpect { status { is2xxSuccessful() } }
        val commentedOnly = commentedLog(f, workoutId = f.secondWorkoutId)
        sendComment(f.coachToken, commentedOnly, firstExercise(commentedOnly)).andExpect { status { is2xxSuccessful() } }

        get("/api/v1/coach/profile", f.coachToken).andExpect {
            status { isOk() }
            jsonPath("$.firstName") { value("Test") }
            jsonPath("$.lastName") { value("User") }
            jsonPath("$.coachSince") { value(TODAY.toString()) }
            jsonPath("$.clients") { value(2) }
            jsonPath("$.blocksRunning") { value(1) }
            jsonPath("$.reviewed") { value(1) }
        }
    }

    @Test
    fun `the client sees the details entered at activation`() {
        val coach = createUser()
        val client = activeClient(coach)
        withDetails(client, weightKg = "80")

        get("/api/v1/me/profile", createSession(client.id)).andExpect {
            status { isOk() }
            jsonPath("$.details.email") { value(client.email) }
            jsonPath("$.details.dateOfBirth") { value("1996-03-04") }
            jsonPath("$.details.heightCm") { value(182) }
            jsonPath("$.details.weightKg") { value(80.0) }
            jsonPath("$.details.phone") { value("+420777123456") }
            jsonPath("$.details.enteredAt") { value("2026-07-14") }
        }
    }

    @Test
    fun `a client without a phone gets null and the coach's profile has no details`() {
        val coach = createUser()
        val client = activeClient(coach)
        withDetails(client, phone = null)

        get("/api/v1/me/profile", createSession(client.id)).andExpect {
            status { isOk() }
            jsonPath("$.details.weightKg") { value(80.5) }
            jsonPath("$.details.phone") { value(null) }
        }
        get("/api/v1/coach/profile", createSession(coach.id)).andExpect {
            status { isOk() }
            jsonPath("$.details") { doesNotExist() }
        }
    }
}
