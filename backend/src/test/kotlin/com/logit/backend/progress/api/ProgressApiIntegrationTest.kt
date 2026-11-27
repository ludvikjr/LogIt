package com.logit.backend.progress.api

import org.junit.jupiter.api.Test
import java.util.UUID

/** 008 FR-001 – FR-026: finished blocks, exercise progress, the coach's overview and activity. */
class ProgressApiIntegrationTest : ProgressTestSupport() {

    @Test
    fun `finished blocks give the totals and stay readable but closed`() {
        val f = fixture()
        get("/api/v1/me/progress", f.clientToken).andExpect {
            jsonPath("$.blocksFinished") { value(0) }
            jsonPath("$.blocks.length()") { value(0) }
        }
        squatLog(f, "80")
        shiftBack(f.blockId, 35) // four weeks ended a week ago
        get("/api/v1/me/progress", f.clientToken).andExpect {
            jsonPath("$.blocksFinished") { value(1) }
            jsonPath("$.workoutsDone") { value(1) }
            jsonPath("$.averageCompletion") { value(13) } // 1 of 2 workouts × 4 weeks = 12.5 %
            jsonPath("$.blocks[0].planned") { value(8) }
            jsonPath("$.blocks[0].done") { value(1) }
        }
        get("/api/v1/me/blocks/${f.blockId}", f.clientToken).andExpect {
            status { isOk() }
            jsonPath("$.status") { value("FINISHED") }
            jsonPath("$.weekOverview[3].status") { value("PAST") }
            jsonPath("$.weekOverview[0].logs.length()") { value(1) }
        }
        postLog(f.clientToken, f.workoutId, simpleLog(f)).andExpect { status { is4xxClientError() } }
        get("/api/v1/coach/clients/${f.client.id}", f.coachToken).andExpect {
            jsonPath("$.pastBlocks[0].id") { value(f.blockId.toString()) }
        }
        get("/api/v1/coach/blocks/${f.blockId}/history", f.coachToken).andExpect { jsonPath("$.status") { value("FINISHED") } }
    }

    @Test
    fun `the progress of an exercise has sessions, the 1RM and records`() {
        val f = fixture()
        squatLog(f, "80")
        shiftBack(f.blockId, 7)
        squatLog(f, "85")
        val path = "/api/v1/me/exercises/$SQUAT/progress?plannedExerciseId=${f.planned[0]}"
        get(path, f.clientToken).andExpect {
            status { isOk() }
            jsonPath("$.exerciseName") { value("Barbell back squat") }
            jsonPath("$.sessions.length()") { value(2) }
            jsonPath("$.sessions[0].personalRecord") { value(false) }
            jsonPath("$.sessions[1].personalRecord") { value(true) }
            jsonPath("$.sessions[1].topSet.weightKg") { value(85) }
            jsonPath("$.sessions[1].estimatedOneRepMax") { value(99) } // 85 × (1 + 5/30)
            jsonPath("$.blockStarts.length()") { value(1) }
        }
        get("/api/v1/coach/clients/${f.client.id}/exercises/$SQUAT/progress", f.coachToken).andExpect { jsonPath("$.sessions.length()") { value(2) } }
        get("/api/v1/me/exercises/$PLANK/progress", f.clientToken).andExpect { jsonPath("$.sessions.length()") { value(0) } }
        get("/api/v1/me/exercises/${UUID.randomUUID()}/progress", f.clientToken).andExpect { status { isNotFound() } }
    }

    @Test
    fun `the coach's month counts block weeks starting in it, weeks, clients and records`() {
        val f = fixture()
        squatLog(f, "80")
        shiftBack(f.blockId, 7) // weeks 1 (Nov 17) and 2 (Nov 24) start in November
        squatLog(f, "85")
        get("/api/v1/coach/progress", f.coachToken).andExpect {
            status { isOk() }
            jsonPath("$.month") { value("2026-11") }
            jsonPath("$.planned") { value(4) }
            jsonPath("$.done") { value(2) }
            jsonPath("$.activeClients") { value(1) }
            jsonPath("$.clients[0].weeks") { value(2) }
            jsonPath("$.weeks.length()") { value(6) }
            jsonPath("$.weeks[5].current") { value(true) }
            jsonPath("$.weeks[5].workouts") { value(1) }
            jsonPath("$.newRecords") { value(1) }
            jsonPath("$.records[0].gain") { value(5) }
        }
    }

    @Test
    fun `activity lists logged, commented, rated and swapped items but not the coach's logs`() {
        val f = fixture()
        postLog(f.clientToken, f.workoutId, logJson(exercises = listOf(
            LoggedEx(f.planned[0], exerciseId = FRONT_SQUAT, prescription = """{"sets":3,"unit":"REPS","amount":{"min":5}}""",
                extra = ""","feedbackComment":"Knee felt odd","actualRpe":9"""),
        ))).andExpect { status { isCreated() } }
        get("/api/v1/coach/activity", f.coachToken).andExpect {
            jsonPath("$.total") { value(4) }
            jsonPath("$.items[0].type") { value("LOGGED") }
            jsonPath("$.items[0].reviewState") { value("WAITING") }
            jsonPath("$.items[1].type") { value("COMMENTED") }
            jsonPath("$.items[1].comment") { value("Knee felt odd") }
            jsonPath("$.items[2].actualRpe") { value(9) }
            jsonPath("$.items[3].type") { value("SWAPPED") }
            jsonPath("$.items[3].originalExerciseName") { value("Barbell back squat") }
        }
        get("/api/v1/coach/activity?limit=2", f.coachToken).andExpect {
            jsonPath("$.total") { value(4) }
            jsonPath("$.items.length()") { value(2) }
        }
        postCoachLog(f.coachToken, f.client.id, f.secondWorkoutId, logJson(exercises = listOf(LoggedEx(null, originalId = PLANK, extra = ""","feedbackComment":"Coach note""""))))
            .andExpect { status { isCreated() } }
        get("/api/v1/coach/activity", f.coachToken).andExpect { jsonPath("$.total") { value(4) } }
    }
}
