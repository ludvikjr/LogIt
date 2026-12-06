package com.logit.backend.block.api

import com.logit.backend.auth.persistence.Role
import org.junit.jupiter.api.Test
import org.springframework.test.web.servlet.get
import java.util.UUID
import kotlin.test.assertEquals

/** Library, client detail, creating blocks and the client list (004 US1, US2, US6; research R1 – R9). */
class BlockApiIntegrationTest : BlockApiTestSupport() {

    @Test
    fun `the library is loaded from the data changelog`() {
        val token = createSession(createUser().id)
        mockMvc.get("/api/v1/coach/exercises") { header("Authorization", "Bearer $token") }.andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(152) }
            jsonPath("$[?(@.name == 'Deadlift')].type") { value("COMPOUND") }
            jsonPath("$[?(@.name == 'Dead bug')].muscleGroups[0]") { value("CORE") }
        }
        val types = jdbc.sql("SELECT type, count(*) FROM exercise GROUP BY type").query { rs, _ -> rs.getString(1) to rs.getInt(2) }.list().toMap()
        assertEquals(mapOf("COMPOUND" to 48, "ISOLATION" to 36, "CALISTHENICS" to 22, "CONDITIONING" to 18, "POWER" to 12, "MOBILITY" to 16), types)
        val withoutGroup = jdbc.sql("SELECT count(*) FROM exercise e WHERE NOT EXISTS (SELECT 1 FROM exercise_muscle_group g WHERE g.exercise_id = e.id)")
            .query(Int::class.java).single()
        assertEquals(0, withoutGroup)
    }

    @Test
    fun `client detail of a client without a block`() {
        val coach = createUser()
        val client = activeClient(coach)
        mockMvc.get("/api/v1/coach/clients/${client.id}") { header("Authorization", "Bearer ${createSession(coach.id)}") }.andExpect {
            status { isOk() }
            jsonPath("$.self") { value(false) }
            jsonPath("$.plan.currentBlock") { doesNotExist() }
            jsonPath("$.plan.suggestedStartDate") { value(TODAY.toString()) }
            jsonPath("$.plan.attention") { value("NONE") }
        }
    }

    @Test
    fun `a valid block is stored with all its parts in order`() {
        val coach = createUser()
        val client = activeClient(coach)
        val token = createSession(coach.id)
        val superset = UUID.randomUUID()
        val id = UUID.randomUUID()
        val workouts = listOf(
            W("Upper body", listOf(Ex(sets = 4, supersetId = superset), Ex(sets = 4, supersetId = superset), Ex(extra = ""","rpe":{"min":7,"max":9},"weight":{"kg":180,"mode":"CAP"},"note":"Reset between reps"""")), mapOf(superset to 4)),
            W("Lower body"),
        )
        createBlock(token, client.id, blockJson(id = id, workouts = workouts)).andExpect {
            status { isCreated() }
            jsonPath("$.status") { value("CURRENT") }
            jsonPath("$.endDate") { value(TODAY.plusDays(27).toString()) }
        }
        mockMvc.get("/api/v1/coach/blocks/$id") { header("Authorization", "Bearer $token") }.andExpect {
            status { isOk() }
            jsonPath("$.workouts[0].name") { value("Upper body") }
            jsonPath("$.workouts[1].name") { value("Lower body") }
            jsonPath("$.workouts[0].supersets[0].rounds") { value(4) }
            jsonPath("$.workouts[0].exercises[0].supersetId") { value(superset.toString()) }
            jsonPath("$.workouts[0].exercises[2].rpe.max") { value(9) }
            jsonPath("$.workouts[0].exercises[2].weight.mode") { value("CAP") }
            jsonPath("$.workouts[0].exercises[2].exercise.name") { value("Barbell back squat") }
            jsonPath("$.weekOverview.length()") { value(4) }
            jsonPath("$.weekOverview[0].status") { value("CURRENT") }
            jsonPath("$.weekOverview[0].planned") { value(2) }
        }
        mockMvc.get("/api/v1/coach/clients") { header("Authorization", "Bearer $token") }.andExpect {
            jsonPath("$.active[0].plan.currentBlock.name") { value("Strength Foundations") }
            jsonPath("$.active[0].plan.currentBlock.currentWeek") { value(1) }
            jsonPath("$.active[0].plan.currentBlock.workoutsLeft") { value(8) }
            jsonPath("$.ownTraining") { doesNotExist() }
        }
    }

    @Test
    fun `an invalid block stores nothing`() {
        val coach = createUser()
        val client = activeClient(coach)
        val superset = UUID.randomUUID()
        val mismatch = listOf(W(exercises = listOf(Ex(sets = 4, supersetId = superset), Ex(sets = 3, supersetId = superset)), supersets = mapOf(superset to 4)))
        createBlock(createSession(coach.id), client.id, blockJson(name = "", workouts = mismatch)).andExpect {
            status { isUnprocessableContent() }
            jsonPath("$.code") { value("VALIDATION_FAILED") }
            jsonPath("$.errors[?(@.field == 'name')].code") { value("BLOCK_NAME_REQUIRED") }
            jsonPath("$.errors[?(@.field == 'workouts[0].exercises[1].sets')].code") { value("SUPERSET_SETS_MISMATCH") }
        }
        assertEquals(0, jdbc.sql("SELECT count(*) FROM training_block").query(Int::class.java).single())
    }

    @Test
    fun `blocks of one client do not overlap and a repeated request is refused`() {
        val coach = createUser()
        val client = activeClient(coach)
        val token = createSession(coach.id)
        val id = UUID.randomUUID()
        createBlock(token, client.id, blockJson(id = id)).andExpect { status { isCreated() } }
        createBlock(token, client.id, blockJson(id = id)).andExpect { status { isConflict() }; jsonPath("$.code") { value("BLOCK_EXISTS") } }
        createBlock(token, client.id, blockJson(start = TODAY.plusDays(27))).andExpect {
            status { isUnprocessableContent() }
            jsonPath("$.errors[0].code") { value("START_DATE_OVERLAP") }
        }
        createBlock(token, client.id, blockJson(start = TODAY.plusDays(28))).andExpect { status { isCreated() } }
        mockMvc.get("/api/v1/coach/clients/${client.id}") { header("Authorization", "Bearer $token") }.andExpect {
            jsonPath("$.plan.nextBlock.startDate") { value(TODAY.plusDays(28).toString()) }
            jsonPath("$.plan.suggestedStartDate") { value(TODAY.plusDays(56).toString()) }
        }
    }

    @Test
    fun `the coach's own training has its own plan status and is never among the clients`() {
        val coach = createUser(ownTraining = true)
        val token = createSession(coach.id)
        createBlock(token, coach.id, blockJson()).andExpect { status { isCreated() } }
        mockMvc.get("/api/v1/coach/clients") { header("Authorization", "Bearer $token") }.andExpect {
            jsonPath("$.active.length()") { value(0) }
            jsonPath("$.ownTraining.plan.currentBlock.name") { value("Strength Foundations") }
        }
        mockMvc.get("/api/v1/coach/clients/${coach.id}") { header("Authorization", "Bearer $token") }
            .andExpect { jsonPath("$.self") { value(true) } }
    }

    @Test
    fun `a client whose block ended needs attention`() {
        val coach = createUser()
        val client = activeClient(coach)
        val token = createSession(coach.id)
        val id = UUID.randomUUID()
        createBlock(token, client.id, blockJson(id = id, weeks = 1)).andExpect { status { isCreated() } }
        startedDaysAgo(id, 10)
        mockMvc.get("/api/v1/coach/clients") { header("Authorization", "Bearer $token") }.andExpect {
            jsonPath("$.active[0].plan.attention") { value("ENDED") }
            jsonPath("$.active[0].plan.currentBlock") { doesNotExist() }
        }
    }

    @Test
    fun `endpoints require a coach session`() {
        val client = createUser(role = Role.CLIENT)
        val token = createSession(client.id)
        val id = UUID.randomUUID()
        mockMvc.get("/api/v1/coach/exercises").andExpect { status { isUnauthorized() } }
        for (url in listOf("/api/v1/coach/exercises", "/api/v1/coach/clients/$id", "/api/v1/coach/blocks/$id")) {
            mockMvc.get(url) { header("Authorization", "Bearer $token") }.andExpect { status { isForbidden() }; jsonPath("$.code") { value("FORBIDDEN") } }
        }
        createBlock(token, id, blockJson()).andExpect { status { isForbidden() } }
        updateBlock(token, id, blockJson(id = id)).andExpect { status { isForbidden() } }
    }

    @Test
    fun `another coach's client, an invited client and own training without it are not found`() {
        val coach = createUser()
        val other = createUser()
        val client = activeClient(coach)
        val invited = createInvitedClient("invited@example.com", coach.id)
        val coachToken = createSession(coach.id)
        val otherToken = createSession(other.id)
        val blockId = UUID.randomUUID()
        createBlock(coachToken, client.id, blockJson(id = blockId)).andExpect { status { isCreated() } }

        mockMvc.get("/api/v1/coach/clients/${client.id}") { header("Authorization", "Bearer $otherToken") }.andExpect { status { isNotFound() } }
        mockMvc.get("/api/v1/coach/blocks/$blockId") { header("Authorization", "Bearer $otherToken") }.andExpect { status { isNotFound() } }
        createBlock(otherToken, client.id, blockJson()).andExpect { status { isNotFound() } }
        updateBlock(otherToken, blockId, blockJson(id = blockId)).andExpect { status { isNotFound() } }
        mockMvc.get("/api/v1/coach/clients/${invited.id}") { header("Authorization", "Bearer $coachToken") }.andExpect { status { isNotFound() } }
        createBlock(coachToken, invited.id, blockJson()).andExpect { status { isNotFound() } }
        mockMvc.get("/api/v1/coach/clients/${coach.id}") { header("Authorization", "Bearer $coachToken") }.andExpect { status { isNotFound() } }
    }

    @Test
    fun `the client detail carries the client's details only for the active coach`() {
        val coach = createUser(ownTraining = true)
        val other = createUser()
        val client = activeClient(coach)
        withDetails(client)
        val token = createSession(coach.id)

        mockMvc.get("/api/v1/coach/clients/${client.id}") { header("Authorization", "Bearer $token") }.andExpect {
            status { isOk() }
            jsonPath("$.details.email") { value(client.email) }
            jsonPath("$.details.dateOfBirth") { value("1996-03-04") }
            jsonPath("$.details.heightCm") { value(182) }
            jsonPath("$.details.weightKg") { value(80.5) }
            jsonPath("$.details.phone") { value("+420777123456") }
            jsonPath("$.details.enteredAt") { value("2026-07-14") }
        }
        mockMvc.get("/api/v1/coach/clients/${coach.id}") { header("Authorization", "Bearer $token") }.andExpect {
            status { isOk() }
            jsonPath("$.details") { doesNotExist() }
        }
        mockMvc.get("/api/v1/coach/clients/${client.id}") { header("Authorization", "Bearer ${createSession(other.id)}") }
            .andExpect { status { isNotFound() } }

        jdbc.sql("UPDATE user_account SET coach_id = ? WHERE id = ?").param(other.id).param(client.id).update() // no longer this coach's client
        mockMvc.get("/api/v1/coach/clients/${client.id}") { header("Authorization", "Bearer $token") }
            .andExpect { status { isNotFound() } }
    }
}
