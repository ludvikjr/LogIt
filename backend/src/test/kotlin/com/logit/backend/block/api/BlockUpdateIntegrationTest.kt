package com.logit.backend.block.api

import org.junit.jupiter.api.Test
import org.springframework.test.web.servlet.get
import java.util.UUID
import kotlin.test.assertEquals

/** Editing a block (004 US3; research R5, R6; spec FR-029 – FR-032). */
class BlockUpdateIntegrationTest : BlockApiTestSupport() {

    @Test
    fun `changes keep ids of unchanged rows and insert, update and delete the rest`() {
        val coach = createUser()
        val client = activeClient(coach)
        val token = createSession(coach.id)
        val blockId = UUID.randomUUID()
        val kept = Ex()
        val removed = Ex()
        val superset = UUID.randomUUID()
        val workout = W(exercises = listOf(kept, removed))
        createBlock(token, client.id, blockJson(id = blockId, workouts = listOf(workout))).andExpect { status { isCreated() } }

        val linkedA = Ex(sets = 4, supersetId = superset)
        val linkedB = kept.copy(sets = 4, supersetId = superset)
        val changed = workout.copy(name = "Full body strength", exercises = listOf(linkedB, linkedA), supersets = mapOf(superset to 4))
        val conditioning = W("Conditioning")
        updateBlock(token, blockId, blockJson(id = blockId, name = "Renamed", weeks = 6, workouts = listOf(changed, conditioning))).andExpect {
            status { isOk() }
            jsonPath("$.name") { value("Renamed") }
            jsonPath("$.weeks") { value(6) }
            jsonPath("$.workouts[0].name") { value("Full body strength") }
            jsonPath("$.workouts[0].exercises[0].id") { value(kept.id.toString()) }
            jsonPath("$.workouts[0].exercises[0].sets") { value(4) }
            jsonPath("$.workouts[0].exercises[1].id") { value(linkedA.id.toString()) }
            jsonPath("$.workouts[0].exercises.length()") { value(2) }
            jsonPath("$.workouts[1].name") { value("Conditioning") }
        }
        assertEquals(0, jdbc.sql("SELECT count(*) FROM planned_exercise WHERE id = ?").param(removed.id).query(Int::class.java).single())

        // Unlinking deletes the superset.
        val unlinked = changed.copy(exercises = listOf(linkedB.copy(supersetId = null), linkedA.copy(supersetId = null)), supersets = emptyMap())
        updateBlock(token, blockId, blockJson(id = blockId, name = "Renamed", weeks = 6, workouts = listOf(unlinked, conditioning))).andExpect { status { isOk() } }
        assertEquals(0, jdbc.sql("SELECT count(*) FROM superset").query(Int::class.java).single())
    }

    @Test
    fun `a workout cannot be removed and a failed update changes nothing`() {
        val coach = createUser()
        val client = activeClient(coach)
        val token = createSession(coach.id)
        val blockId = UUID.randomUUID()
        val first = W("First")
        createBlock(token, client.id, blockJson(id = blockId, workouts = listOf(first, W("Second")))).andExpect { status { isCreated() } }
        updateBlock(token, blockId, blockJson(id = blockId, name = "Changed", workouts = listOf(first))).andExpect {
            status { isUnprocessableContent() }
            jsonPath("$.errors[0].code") { value("WORKOUT_MISSING") }
        }
        mockMvc.get("/api/v1/coach/blocks/$blockId") { header("Authorization", "Bearer $token") }.andExpect {
            jsonPath("$.name") { value("Strength Foundations") }
            jsonPath("$.workouts.length()") { value(2) }
        }
    }

    @Test
    fun `a current block keeps its start date and cannot be shortened below the current week`() {
        val coach = createUser()
        val client = activeClient(coach)
        val token = createSession(coach.id)
        val blockId = UUID.randomUUID()
        val workout = W()
        createBlock(token, client.id, blockJson(id = blockId, weeks = 6, workouts = listOf(workout))).andExpect { status { isCreated() } }
        startedDaysAgo(blockId, 14) // week 3
        val start = TODAY.minusDays(14)
        updateBlock(token, blockId, blockJson(id = blockId, start = start, weeks = 2, workouts = listOf(workout))).andExpect {
            jsonPath("$.errors[0].code") { value("WEEKS_BELOW_CURRENT") }
        }
        updateBlock(token, blockId, blockJson(id = blockId, start = TODAY, weeks = 6, workouts = listOf(workout))).andExpect {
            jsonPath("$.errors[0].code") { value("START_DATE_LOCKED") }
        }
        updateBlock(token, blockId, blockJson(id = blockId, start = start, weeks = 3, workouts = listOf(workout))).andExpect { status { isOk() } }
    }

    @Test
    fun `an upcoming block can move to a later free start date`() {
        val coach = createUser()
        val client = activeClient(coach)
        val token = createSession(coach.id)
        val blockId = UUID.randomUUID()
        val workout = W()
        createBlock(token, client.id, blockJson(id = blockId, start = TODAY.plusDays(7), workouts = listOf(workout))).andExpect { status { isCreated() } }
        updateBlock(token, blockId, blockJson(id = blockId, start = TODAY.plusDays(14), workouts = listOf(workout))).andExpect {
            status { isOk() }
            jsonPath("$.startDate") { value(TODAY.plusDays(14).toString()) }
            jsonPath("$.status") { value("UPCOMING") }
        }
    }

    @Test
    fun `a finished block is read-only`() {
        val coach = createUser()
        val client = activeClient(coach)
        val token = createSession(coach.id)
        val blockId = UUID.randomUUID()
        createBlock(token, client.id, blockJson(id = blockId, weeks = 1)).andExpect { status { isCreated() } }
        startedDaysAgo(blockId, 10)
        updateBlock(token, blockId, blockJson(id = blockId, start = TODAY.minusDays(10), weeks = 1)).andExpect {
            status { isConflict() }
            jsonPath("$.code") { value("BLOCK_FINISHED") }
        }
    }
}
