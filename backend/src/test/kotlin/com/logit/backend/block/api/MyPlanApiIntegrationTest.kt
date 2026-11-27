package com.logit.backend.block.api

import com.logit.backend.auth.persistence.Role
import org.junit.jupiter.api.Test
import org.springframework.test.web.servlet.get
import java.util.UUID
import kotlin.test.assertEquals

/** The caller's own plan (005 contracts/plan-api.yaml; FR-001, FR-021, FR-023; research R1). */
class MyPlanApiIntegrationTest : BlockApiTestSupport() {

    private fun get(path: String, token: String?) = mockMvc.get(path) { token?.let { header("Authorization", "Bearer $it") } }

    private fun rowCount(): Int = jdbc.sql(
        "SELECT (SELECT count(*) FROM training_block) + (SELECT count(*) FROM workout) + (SELECT count(*) FROM planned_exercise)",
    ).query(Int::class.java).single()

    @Test
    fun `plan needs a session`() {
        get("/api/v1/me/plan", null).andExpect { status { isUnauthorized() } }
        get("/api/v1/me/blocks/${UUID.randomUUID()}", null).andExpect { status { isUnauthorized() } }
        get("/api/v1/me/workouts/${UUID.randomUUID()}", null).andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `a client without a block has nothing scheduled`() {
        val coach = createUser()
        val client = activeClient(coach)
        get("/api/v1/me/plan", createSession(client.id)).andExpect {
            status { isOk() }
            jsonPath("$.today") { value(TODAY.toString()) }
            jsonPath("$.coach.firstName") { value(coach.firstName) }
            jsonPath("$.currentBlock") { value(null as Any?) }
            jsonPath("$.nextBlock") { value(null as Any?) }
        }
    }

    @Test
    fun `a client sees their current and next block only, and reading changes nothing`() {
        val coach = createUser()
        val coachToken = createSession(coach.id)
        val client = activeClient(coach)
        val other = activeClient(coach)
        val superset = UUID.randomUUID()
        val current = UUID.randomUUID()
        createBlock(
            coachToken, client.id,
            blockJson(
                id = current, weeks = 3,
                workouts = listOf(
                    W("Full body strength", listOf(Ex(sets = 4, supersetId = superset), Ex(sets = 4, supersetId = superset), Ex()), mapOf(superset to 4), durationMinutes = 45),
                    W("Conditioning"),
                ),
            ),
        ).andExpect { status { isCreated() } }
        startedDaysAgo(current, 7)
        val next = UUID.randomUUID()
        createBlock(coachToken, client.id, blockJson(id = next, name = "Hypertrophy", start = TODAY.plusDays(14), weeks = 4)).andExpect { status { isCreated() } }
        createBlock(coachToken, other.id, blockJson(name = "Other")).andExpect { status { isCreated() } }

        val before = rowCount()
        get("/api/v1/me/plan", createSession(client.id)).andExpect {
            status { isOk() }
            jsonPath("$.currentBlock.id") { value(current.toString()) }
            jsonPath("$.currentBlock.status") { value("CURRENT") }
            jsonPath("$.currentBlock.currentWeek") { value(2) }
            jsonPath("$.currentBlock.weekOverview.length()") { value(3) }
            jsonPath("$.currentBlock.weekOverview[0].status") { value("PAST") }
            jsonPath("$.currentBlock.weekOverview[1].done") { value(0) }
            jsonPath("$.currentBlock.workouts[0].name") { value("Full body strength") }
            jsonPath("$.currentBlock.workouts[0].durationMinutes") { value(45) }
            jsonPath("$.currentBlock.workouts[0].exerciseCount") { value(3) }
            jsonPath("$.currentBlock.workouts[0].supersetCount") { value(1) }
            jsonPath("$.currentBlock.workouts[0].doneThisWeek") { value(false) }
            jsonPath("$.currentBlock.workouts[1].durationMinutes") { value(null as Any?) }
            jsonPath("$.nextBlock.id") { value(next.toString()) }
            jsonPath("$.nextBlock.status") { value("UPCOMING") }
            jsonPath("$.nextBlock.currentWeek") { value(null as Any?) }
        }
        assertEquals(before, rowCount())
        get("/api/v1/me/blocks/$next", createSession(client.id)).andExpect {
            status { isOk() }
            jsonPath("$.name") { value("Hypertrophy") }
            jsonPath("$.weekOverview[0].status") { value("UPCOMING") }
        }
    }

    @Test
    fun `the workout preview returns the prescription as the coach saved it`() {
        val coach = createUser()
        val client = activeClient(coach)
        val superset = UUID.randomUUID()
        val workout = UUID.randomUUID()
        val blockId = UUID.randomUUID()
        val exercises = listOf(
            Ex(sets = 4, amount = "6", supersetId = superset, extra = ""","rpe":{"min":7,"max":8},"weight":{"kg":80,"mode":"GOAL"},"note":"Brace before each rep""""),
            Ex(sets = 4, amount = "8", supersetId = superset),
            Ex(sets = 3, amount = """1,"max":3""", extra = ""","rpe":{"min":7,"max":9},"weight":{"kg":180,"mode":"CAP"}"""),
        )
        createBlock(createSession(coach.id), client.id, blockJson(id = blockId, workouts = listOf(W("Full body strength", exercises, mapOf(superset to 4), id = workout, durationMinutes = 45))))
            .andExpect { status { isCreated() } }
        get("/api/v1/me/workouts/$workout", createSession(client.id)).andExpect {
            status { isOk() }
            jsonPath("$.name") { value("Full body strength") }
            jsonPath("$.durationMinutes") { value(45) }
            jsonPath("$.block.id") { value(blockId.toString()) }
            jsonPath("$.block.status") { value("CURRENT") }
            jsonPath("$.block.currentWeek") { value(1) }
            jsonPath("$.coach.firstName") { value(coach.firstName) }
            jsonPath("$.supersets[0].rounds") { value(4) }
            jsonPath("$.exercises.length()") { value(3) }
            jsonPath("$.exercises[0].exerciseName") { value("Barbell back squat") }
            jsonPath("$.exercises[0].supersetId") { value(superset.toString()) }
            jsonPath("$.exercises[0].amount.min") { value(6) }
            jsonPath("$.exercises[0].rpe.max") { value(8) }
            jsonPath("$.exercises[0].weight.mode") { value("GOAL") }
            jsonPath("$.exercises[0].note") { value("Brace before each rep") }
            jsonPath("$.exercises[2].amount.max") { value(3) }
            jsonPath("$.exercises[2].weight.kg") { value(180) }
            jsonPath("$.exercises[2].weight.mode") { value("CAP") }
            jsonPath("$.exercises[2].supersetId") { value(null as Any?) }
        }
    }

    @Test
    fun `nobody else reads a client's block or workout, and finished blocks are shown read-only`() {
        val coach = createUser()
        val client = activeClient(coach)
        val workout = UUID.randomUUID()
        val blockId = UUID.randomUUID()
        createBlock(createSession(coach.id), client.id, blockJson(id = blockId, workouts = listOf(W(id = workout)))).andExpect { status { isCreated() } }
        val strangers = listOf(
            createSession(activeClient(coach).id), // another client of the same coach
            createSession(coach.id), // the client's coach (coach views are under /coach)
            createSession(createUser(role = Role.COACH).id), // a coach without own training
        )
        for (token in strangers) {
            get("/api/v1/me/blocks/$blockId", token).andExpect { status { isNotFound() } }
            get("/api/v1/me/workouts/$workout", token).andExpect { status { isNotFound() } }
            get("/api/v1/me/plan", token).andExpect { jsonPath("$.currentBlock") { value(null as Any?) } }
        }
        startedDaysAgo(blockId, 28) // the 4-week block ended yesterday
        val own = createSession(client.id)
        // 008 FR-005: a finished block is shown in the history; its workouts can no longer be started.
        get("/api/v1/me/blocks/$blockId", own).andExpect { jsonPath("$.status") { value("FINISHED") } }
        get("/api/v1/me/workouts/$workout", own).andExpect { status { isNotFound() } }
        get("/api/v1/me/plan", own).andExpect { jsonPath("$.currentBlock") { value(null as Any?) } }
    }

    @Test
    fun `a coach with own training sees their own block as a client`() {
        val coach = createUser(ownTraining = true)
        createBlock(createSession(coach.id), coach.id, blockJson(name = "My block")).andExpect { status { isCreated() } }
        get("/api/v1/me/plan", createSession(coach.id)).andExpect {
            jsonPath("$.currentBlock.name") { value("My block") }
            jsonPath("$.coach.firstName") { value(coach.firstName) }
        }
    }

    @Test
    fun `the coach sets, changes and clears the workout duration`() {
        val coach = createUser()
        val token = createSession(coach.id)
        val client = activeClient(coach)
        val blockId = UUID.randomUUID()
        val workout = UUID.randomUUID()
        createBlock(token, client.id, blockJson(id = blockId, workouts = listOf(W(id = workout, durationMinutes = 4))))
            .andExpect {
                status { isUnprocessableEntity() }
                jsonPath("$.errors[0].field") { value("workouts[0].durationMinutes") }
                jsonPath("$.errors[0].code") { value("VALUE_OUT_OF_RANGE") }
            }
        createBlock(token, client.id, blockJson(id = blockId, workouts = listOf(W(id = workout, durationMinutes = 45)))).andExpect {
            status { isCreated() }
            jsonPath("$.workouts[0].durationMinutes") { value(45) }
        }
        updateBlock(token, blockId, blockJson(id = blockId, workouts = listOf(W(id = workout, durationMinutes = 300)))).andExpect {
            jsonPath("$.workouts[0].durationMinutes") { value(300) }
        }
        updateBlock(token, blockId, blockJson(id = blockId, workouts = listOf(W(id = workout)))).andExpect {
            jsonPath("$.workouts[0].durationMinutes") { value(null as Any?) }
        }
    }
}
