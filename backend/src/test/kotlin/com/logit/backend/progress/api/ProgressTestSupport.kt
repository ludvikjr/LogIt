package com.logit.backend.progress.api

import com.logit.backend.log.api.LogApiTestSupport
import com.logit.backend.log.api.LogFixture
import java.util.UUID

/** Helpers for the history and progress tests (008 contracts/progress-api.yaml). */
abstract class ProgressTestSupport : LogApiTestSupport() {

    /** Moves a block and its logs [days] back, keeping their week numbers. */
    fun shiftBack(blockId: UUID, days: Long) {
        jdbc.sql("UPDATE training_block SET start_date = start_date - CAST(? AS integer) WHERE id = ?").param(days).param(blockId).update()
        jdbc.sql("UPDATE workout_log SET log_date = log_date - CAST(? AS integer) WHERE block_id = ?").param(days).param(blockId).update()
    }

    /** A log of the fixture's first workout with the back squat at [kg] for [reps]. */
    fun squatLog(f: LogFixture, kg: String, reps: String = "5", extra: String = ""): UUID {
        val id = UUID.randomUUID()
        postLog(f.clientToken, f.workoutId, logJson(id, exercises = listOf(LoggedEx(f.planned[0], sets = listOf(reps to kg, reps to kg), extra = extra))))
            .andExpect { status { isCreated() } }
        return id
    }
}
