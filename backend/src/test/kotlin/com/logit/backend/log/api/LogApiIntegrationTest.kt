package com.logit.backend.log.api

import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.post
import java.util.UUID
import kotlin.test.assertEquals

/** Logging, reading and completion (006 US1, US2, US4, US7; FR-002, FR-003, FR-018 – FR-024, FR-037 – FR-040). */
class LogApiIntegrationTest : LogApiTestSupport() {

    private fun logCount(): Int = jdbc.sql("SELECT count(*) FROM workout_log").query(Int::class.java).single()

    @Test
    fun `a full log is stored with its prescription copy, and a retry returns it once`() {
        val f = fixture()
        val id = UUID.randomUUID()
        val json = logJson(
            id, exercises = listOf(
                LoggedEx(f.planned[0], sets = listOf("6" to "80", "6" to "82.5"), extra = ""","feedbackComment":"Grind","actualRpe":8"""),
                LoggedEx(f.planned[1], originalId = PLANK, sets = listOf("45" to null), prescription = """{"sets":3,"unit":"S","amount":{"min":45}}"""),
            ), manual = true, durationSeconds = 3120,
        )
        postLog(f.clientToken, f.workoutId, json).andExpect {
            status { isCreated() }
            jsonPath("$.workoutName") { value("Full body") }
            jsonPath("$.loggedByCoach") { value(false) }
            jsonPath("$.durationManual") { value(true) }
            jsonPath("$.checkIn.sleepHours") { value(7.5) }
            jsonPath("$.exercises[0].sets.length()") { value(2) }
            jsonPath("$.exercises[0].sets[1].weightKg") { value(82.5) }
            jsonPath("$.exercises[0].prescription.weight.kg") { value(80) }
            jsonPath("$.exercises[0].actualRpe") { value(8) }
            jsonPath("$.exercises[1].sets[0].weightKg") { value(null as Any?) }
            jsonPath("$.week.number") { value(1) }
            jsonPath("$.week.done") { value(1) }
            jsonPath("$.week.planned") { value(2) }
        }
        postLog(f.clientToken, f.workoutId, json).andExpect { status { isOk() } }
        assertEquals(1, logCount())
        // The plan changes later; the log keeps what was prescribed (SC-004).
        jdbc.sql("UPDATE planned_exercise SET weight_kg = 100 WHERE id = ?").param(f.planned[0]).update()
        get("/api/v1/me/logs/$id", f.clientToken).andExpect {
            status { isOk() }
            jsonPath("$.exercises[0].prescription.weight.kg") { value(80) }
        }
    }

    @Test
    fun `a workout is logged with the check-in skipped`() {
        val f = fixture()
        postLog(f.clientToken, f.workoutId, logJson(exercises = listOf(LoggedEx(f.planned[0], sets = listOf("6" to "80"))), sleep = null, pain = null))
            .andExpect {
                status { isCreated() }
                jsonPath("$.checkIn.sleepHours") { value(null as Any?) }
                jsonPath("$.checkIn.pain") { value(null as Any?) }
            }
    }

    @Test
    fun `a workout is logged once per week, only in the current week and not in the future`() {
        val f = fixture(startedDaysAgo = 9) // week 2 started 2 days ago
        postLog(f.clientToken, f.workoutId, simpleLog(f, date = TODAY.minusDays(3))).andExpect {
            status { isUnprocessableEntity() }
            jsonPath("$.errors[0].code") { value("LOG_DATE_INVALID") }
        }
        postLog(f.clientToken, f.workoutId, simpleLog(f, date = TODAY.plusDays(1))).andExpect { status { isUnprocessableEntity() } }
        postLog(f.clientToken, f.workoutId, simpleLog(f, date = TODAY.minusDays(1))).andExpect { status { isCreated() } }
        postLog(f.clientToken, f.workoutId, simpleLog(f)).andExpect {
            status { isConflict() }
            jsonPath("$.code") { value("WORKOUT_ALREADY_LOGGED") }
        }
    }

    @Test
    fun `a swap is stored with the original exercise`() {
        val f = fixture()
        val json = logJson(
            exercises = listOf(
                LoggedEx(f.planned[0], exerciseId = FRONT_SQUAT, prescription = """{"sets":3,"unit":"REPS","amount":{"min":5}}"""),
            ),
        )
        postLog(f.clientToken, f.workoutId, json).andExpect {
            status { isCreated() }
            jsonPath("$.exercises[0].swapped") { value(true) }
            jsonPath("$.exercises[0].exerciseName") { value("Front squat") }
            jsonPath("$.exercises[0].originalExerciseName") { value("Barbell back squat") }
        }
    }

    @Test
    fun `completion shows in the plan, the preview, the client detail, recent activity and workouts left`() {
        val f = fixture()
        val id = UUID.randomUUID()
        postLog(f.clientToken, f.workoutId, simpleLog(f, id)).andExpect { status { isCreated() } }
        get("/api/v1/me/plan", f.clientToken).andExpect {
            jsonPath("$.currentBlock.weekOverview[0].done") { value(1) }
            jsonPath("$.currentBlock.weekOverview[0].logs[0].logId") { value(id.toString()) }
            jsonPath("$.currentBlock.workouts[0].doneThisWeek") { value(true) }
            jsonPath("$.currentBlock.workouts[0].completedOn") { value(TODAY.toString()) }
            jsonPath("$.currentBlock.workouts[1].doneThisWeek") { value(false) }
        }
        get("/api/v1/me/workouts/${f.workoutId}", f.clientToken).andExpect {
            jsonPath("$.doneThisWeek") { value(true) }
            jsonPath("$.logId") { value(id.toString()) }
        }
        get("/api/v1/me/activity", f.clientToken).andExpect {
            jsonPath("$.length()") { value(1) }
            jsonPath("$[0].workoutName") { value("Full body") }
            jsonPath("$[0].exerciseCount") { value(1) }
            jsonPath("$[0].durationSeconds") { value(2852) }
        }
        get("/api/v1/coach/clients/${f.client.id}", f.coachToken).andExpect {
            jsonPath("$.thisWeek.done") { value(1) }
            jsonPath("$.thisWeek.planned") { value(2) }
            jsonPath("$.thisWeek.workouts[0].logId") { value(id.toString()) }
            jsonPath("$.thisWeek.workouts[1].completedOn") { value(null as Any?) }
            jsonPath("$.plan.currentBlock.workoutsLeft") { value(7) }
        }
        get("/api/v1/coach/logs/$id", f.coachToken).andExpect { status { isOk() } }
    }

    @Test
    fun `recent activity returns the latest five logs`() {
        val coach = createUser(ownTraining = true)
        val token = createSession(coach.id)
        val workouts = (1..6).map { W("W$it", id = UUID.randomUUID()) }
        createBlock(token, coach.id, blockJson(workouts = workouts)).andExpect { status { isCreated() } }
        workouts.forEach { w ->
            val planned = jdbc.sql("SELECT id FROM planned_exercise WHERE workout_id = ?").param(w.id).query(UUID::class.java).single()
            postLog(token, w.id, logJson(exercises = listOf(LoggedEx(planned)))).andExpect { status { isCreated() } }
        }
        get("/api/v1/me/activity", token).andExpect { jsonPath("$.length()") { value(5) } }
    }

    @Test
    fun `the coach logs a workout for a client and the client sees who logged it`() {
        val f = fixture()
        val id = UUID.randomUUID()
        postCoachLog(f.coachToken, f.client.id, f.workoutId, simpleLog(f, id)).andExpect {
            status { isCreated() }
            jsonPath("$.loggedByCoach") { value(true) }
            jsonPath("$.loggedByName") { value(f.coach.firstName) }
        }
        get("/api/v1/me/logs/$id", f.clientToken).andExpect { jsonPath("$.loggedByCoach") { value(true) } }
        get("/api/v1/me/activity", f.clientToken).andExpect { jsonPath("$[0].loggedByCoach") { value(true) } }
        postLog(f.clientToken, f.workoutId, simpleLog(f)).andExpect { status { isConflict() } }
    }

    @Test
    fun `nobody else logs or reads a client's workouts`() {
        val f = fixture()
        val id = UUID.randomUUID()
        postLog(null, f.workoutId, simpleLog(f)).andExpect { status { isUnauthorized() } }
        val otherClient = createSession(activeClient(f.coach).id)
        postLog(otherClient, f.workoutId, simpleLog(f)).andExpect { status { isNotFound() } }
        postLog(f.coachToken, f.workoutId, simpleLog(f)).andExpect { status { isNotFound() } } // the coach is not the client
        val otherCoach = createSession(createUser().id)
        postCoachLog(otherCoach, f.client.id, f.workoutId, simpleLog(f)).andExpect { status { isNotFound() } }
        postCoachLog(f.clientToken, f.client.id, f.workoutId, simpleLog(f)).andExpect { status { isForbidden() } }
        assertEquals(0, logCount())

        postLog(f.clientToken, f.workoutId, simpleLog(f, id)).andExpect { status { isCreated() } }
        get("/api/v1/me/logs/$id", otherClient).andExpect { status { isNotFound() } }
        get("/api/v1/me/logs/$id", f.coachToken).andExpect { status { isNotFound() } }
        get("/api/v1/coach/logs/$id", otherCoach).andExpect { status { isNotFound() } }
        get("/api/v1/coach/logs/$id", f.clientToken).andExpect { status { isForbidden() } }
        get("/api/v1/me/activity", otherClient).andExpect { jsonPath("$.length()") { value(0) } }
    }

    @Test
    fun `change requests are sent once, to the coach, and never change the plan`() {
        val f = fixture()
        val id = UUID.randomUUID()
        fun send(token: String, json: String) = mockMvc.post("/api/v1/me/change-requests") {
            header("Authorization", "Bearer $token"); contentType = MediaType.APPLICATION_JSON; content = json
        }
        fun body(proposed: UUID = FRONT_SQUAT, reason: String = "Back squats bother my lower back", requestId: UUID = id) =
            """{"id":"$requestId","workoutId":"${f.workoutId}","plannedExerciseId":"${f.planned[0]}","originalExerciseId":"$SQUAT","proposedExerciseId":"$proposed","reason":"$reason"}"""
        send(f.clientToken, body()).andExpect {
            status { isCreated() }
            jsonPath("$.status") { value("PENDING") }
            jsonPath("$.proposedExerciseName") { value("Front squat") }
        }
        send(f.clientToken, body()).andExpect { status { isOk() } }
        send(f.clientToken, body(proposed = SQUAT, requestId = UUID.randomUUID())).andExpect {
            status { isUnprocessableEntity() }
            jsonPath("$.errors[0].code") { value("SAME_EXERCISE") }
        }
        send(f.clientToken, body(reason = " ", requestId = UUID.randomUUID())).andExpect { status { isUnprocessableEntity() } }
        send(createSession(activeClient(f.coach).id), body(requestId = UUID.randomUUID())).andExpect { status { isNotFound() } }
        assertEquals(f.coach.id, jdbc.sql("SELECT coach_id FROM change_request WHERE id = ?").param(id).query(UUID::class.java).single())
        assertEquals(SQUAT, jdbc.sql("SELECT exercise_id FROM planned_exercise WHERE id = ?").param(f.planned[0]).query(UUID::class.java).single())
    }
}
