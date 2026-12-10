package com.logit.backend.feedback.api

import org.junit.jupiter.api.Test
import java.util.UUID
import kotlin.test.assertEquals

/** 007 FR-011 – FR-025, FR-031 – FR-033; research R3, R4, R6, R8: sending comments and feedback, the client's view. */
class FeedbackApiIntegrationTest : FeedbackTestSupport() {

    @Test
    fun `overall feedback is sent once and a second device is refused`() {
        val f = fixture()
        val log = commentedLog(f)
        val id = UUID.randomUUID()
        sendFeedback(f.coachToken, log, text(id, "  ")).andExpect { status { isUnprocessableEntity() } }
        sendFeedback(f.coachToken, log, text(id)).andExpect {
            status { isCreated() }
            jsonPath("$.coachFirstName") { value(f.coach.firstName) }
        }
        sendFeedback(f.coachToken, log, text(id)).andExpect { status { isOk() } }
        sendFeedback(f.coachToken, log, text()).andExpect {
            status { isConflict() }
            jsonPath("$.code") { value("WORKOUT_ALREADY_REVIEWED") }
        }
        assertEquals(1, jdbc.sql("SELECT count(*) FROM workout_feedback").query(Int::class.java).single())
        get("/api/v1/coach/logs/$log/review", f.coachToken).andExpect { jsonPath("$.state") { value("REVIEWED") } }
    }

    @Test
    fun `a comment is sent once per exercise, only to an exercise awaiting feedback and before the review`() {
        val f = fixture()
        val log = commentedLog(f)
        val exercise = firstExercise(log)
        val id = UUID.randomUUID()
        sendComment(f.coachToken, log, exercise, text(id, "Push the knees out")).andExpect {
            status { isCreated() }
            jsonPath("$.logExerciseId") { value(exercise.toString()) }
        }
        sendComment(f.coachToken, log, exercise, text(id, "Push the knees out")).andExpect { status { isOk() } }
        sendComment(f.coachToken, log, exercise).andExpect { jsonPath("$.code") { value("COMMENT_EXISTS") } }
        assertEquals(1, jdbc.sql("SELECT count(*) FROM exercise_comment").query(Int::class.java).single())

        val other = commentedLog(f, workoutId = f.secondWorkoutId)
        sendFeedback(f.coachToken, other).andExpect { status { isCreated() } }
        sendComment(f.coachToken, other, firstExercise(other)).andExpect { jsonPath("$.code") { value("WORKOUT_ALREADY_REVIEWED") } }
    }

    @Test
    fun `an exercise without a comment or request does not await feedback`() {
        val f = fixture()
        val log = UUID.randomUUID()
        postLog(f.clientToken, f.workoutId, logJson(log, exercises = listOf(
            LoggedEx(f.planned[0], extra = ""","feedbackComment":"Grind""""),
            LoggedEx(f.planned[1], originalId = PLANK),
        ))).andExpect { status { isCreated() } }
        val second = jdbc.sql("SELECT id FROM workout_log_exercise WHERE log_id = ? AND position = 1").param(log).query(UUID::class.java).single()
        sendComment(f.coachToken, log, second).andExpect { jsonPath("$.code") { value("EXERCISE_NOT_AWAITING_FEEDBACK") } }
    }

    @Test
    fun `the comment answers the change request and the plan stays the same`() {
        val f = fixture()
        val log = commentedLog(f, request = true)
        sendComment(f.coachToken, log, firstExercise(log)).andExpect { status { isCreated() } }
        assertEquals("ANSWERED", jdbc.sql("SELECT status FROM change_request").query(String::class.java).single())
        assertEquals(SQUAT, jdbc.sql("SELECT exercise_id FROM planned_exercise WHERE id = ?").param(f.planned[0]).query(UUID::class.java).single())
        get("/api/v1/me/logs/$log/feedback", f.clientToken).andExpect {
            jsonPath("$.exercises[0].changeRequest.status") { value("ANSWERED") }
            jsonPath("$.exercises[0].coachComment.text") { value("Push the knees out") }
        }
    }

    @Test
    fun `the client sees comments before the overall feedback and the summary entry follows the state`() {
        val f = fixture()
        val log = commentedLog(f)
        get("/api/v1/me/logs/$log/feedback", f.clientToken).andExpect { status { isNotFound() } }
        get("/api/v1/me/logs/$log", f.clientToken).andExpect { jsonPath("$.feedback") { doesNotExist() } }

        sendComment(f.coachToken, log, firstExercise(log)).andExpect { status { isCreated() } }
        get("/api/v1/me/logs/$log/feedback", f.clientToken).andExpect {
            status { isOk() }
            jsonPath("$.feedback") { doesNotExist() }
            jsonPath("$.coachFirstName") { value(f.coach.firstName) }
            jsonPath("$.exercises.length()") { value(1) }
            jsonPath("$.exercises[0].label") { value("1") }
            jsonPath("$.exercises[0].clientComment") { value("Last set was a grind") }
        }
        get("/api/v1/me/logs/$log", f.clientToken).andExpect {
            jsonPath("$.feedback.state") { value("COMMENTED") }
            jsonPath("$.feedback.commentCount") { value(1) }
        }

        sendFeedback(f.coachToken, log).andExpect { status { isCreated() } }
        get("/api/v1/me/logs/$log", f.clientToken).andExpect { jsonPath("$.feedback.state") { value("REVIEWED") } }
        get("/api/v1/me/logs/$log/feedback", f.clientToken).andExpect { jsonPath("$.feedback.text") { value("Great session") } }
    }

    @Test
    fun `the review appears in recent activity as new until the client opens it`() {
        val f = fixture()
        val log = commentedLog(f)
        sendFeedback(f.coachToken, log).andExpect { status { isCreated() } }
        get("/api/v1/me/activity", f.clientToken).andExpect {
            jsonPath("$[0].type") { value("WORKOUT_REVIEWED") }
            jsonPath("$[0].logId") { value(log.toString()) }
            jsonPath("$[0].coachName") { value(f.coach.firstName) }
            jsonPath("$[0].isNew") { value(true) }
            jsonPath("$[1].type") { value("WORKOUT_LOGGED") }
        }
        postJson("/api/v1/me/logs/$log/feedback/seen", f.clientToken).andExpect { status { isNoContent() } }
        get("/api/v1/me/activity", f.clientToken).andExpect { jsonPath("$[0].isNew") { value(false) } }
    }

    @Test
    fun `the client detail marks waiting and reviewed workouts of this week`() {
        val f = fixture()
        val log = commentedLog(f)
        get("/api/v1/coach/clients/${f.client.id}", f.coachToken).andExpect {
            jsonPath("$.thisWeek.workouts[0].reviewState") { value("WAITING") }
            jsonPath("$.thisWeek.workouts[1].reviewState") { value("NONE") }
        }
        sendFeedback(f.coachToken, log).andExpect { status { isCreated() } }
        get("/api/v1/coach/clients/${f.client.id}", f.coachToken).andExpect { jsonPath("$.thisWeek.workouts[0].reviewState") { value("REVIEWED") } }
    }

    @Test
    fun `the block detail marks workouts with coach feedback`() {
        val f = fixture()
        val log = commentedLog(f)
        val path = "/api/v1/me/blocks/${f.blockId}"
        get(path, f.clientToken).andExpect { jsonPath("$.workouts[0].hasFeedback") { value(false) } }
        sendComment(f.coachToken, log, firstExercise(log)).andExpect { status { isCreated() } }
        get(path, f.clientToken).andExpect {
            jsonPath("$.workouts[0].hasFeedback") { value(true) }
            jsonPath("$.weekOverview[0].logs[0].hasFeedback") { value(true) }
        }
    }

    @Test
    fun `the overall feedback waits until every change request is answered`() {
        val f = fixture()
        val log = commentedLog(f, request = true)
        sendFeedback(f.coachToken, log).andExpect {
            status { isConflict() }
            jsonPath("$.code") { value("CHANGE_REQUEST_PENDING") }
        }
        assertEquals(0, jdbc.sql("SELECT count(*) FROM workout_feedback").query(Int::class.java).single())
        sendComment(f.coachToken, log, firstExercise(log)).andExpect { status { isCreated() } }
        sendFeedback(f.coachToken, log).andExpect { status { isCreated() } }
    }

    @Test
    fun `a change request left pending in a reviewed workout can still be answered`() {
        val f = fixture()
        val log = commentedLog(f, request = true)
        // A workout reviewed before the overall feedback required answered requests.
        jdbc.sql("INSERT INTO workout_feedback (id, log_id, coach_id, text, sent_at) VALUES (?, ?, ?, 'Great session', now())")
            .params(UUID.randomUUID(), log, f.coach.id).update()
        sendComment(f.coachToken, log, firstExercise(log)).andExpect { status { isCreated() } }
        assertEquals("ANSWERED", jdbc.sql("SELECT status FROM change_request").query(String::class.java).single())
        sendComment(f.coachToken, log, firstExercise(log)).andExpect { jsonPath("$.code") { value("COMMENT_EXISTS") } }
    }

    @Test
    fun `a video review counts as coach feedback in the summary and the block detail`() {
        val f = fixture()
        val log = commentedLog(f)
        jdbc.sql(
            """
            INSERT INTO exercise_video (id, client_id, log_exercise_id, set_number, duration_seconds, status, storage_key, created_at,
                uploaded_at, review_id, review_text, reviewed_by, reviewed_at)
            VALUES (?, ?, ?, 1, 30, 'UPLOADED', 'videos/test', now(), now(), ?, 'Knees out', ?, now())
            """,
        ).params(UUID.randomUUID(), f.client.id, firstExercise(log), UUID.randomUUID(), f.coach.id).update()
        get("/api/v1/me/logs/$log", f.clientToken).andExpect {
            jsonPath("$.feedback.state") { value("COMMENTED") }
            jsonPath("$.feedback.coachFirstName") { value(f.coach.firstName) }
            jsonPath("$.feedback.commentCount") { value(1) }
        }
        get("/api/v1/me/blocks/${f.blockId}", f.clientToken).andExpect {
            jsonPath("$.workouts[0].hasFeedback") { value(true) }
            jsonPath("$.weekOverview[0].logs[0].hasFeedback") { value(true) }
        }
    }

    @Test
    fun `the logs of a block tell the coach which ones open the review`() {
        val f = fixture()
        val log = commentedLog(f)
        val path = "/api/v1/coach/blocks/${f.blockId}/history"
        get(path, f.coachToken).andExpect { jsonPath("$.weekOverview[0].logs[0].reviewState") { value("WAITING") } }
        sendFeedback(f.coachToken, log).andExpect { status { isCreated() } }
        get(path, f.coachToken).andExpect { jsonPath("$.weekOverview[0].logs[0].reviewState") { value("REVIEWED") } }
    }
}
