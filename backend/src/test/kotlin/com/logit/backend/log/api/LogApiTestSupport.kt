package com.logit.backend.log.api

import com.logit.backend.auth.persistence.UserAccount
import com.logit.backend.block.api.BlockApiTestSupport
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.time.LocalDate
import java.util.UUID

/** A coach, an active client and a current block with one workout of two exercises. */
data class LogFixture(
    val coach: UserAccount,
    val coachToken: String,
    val client: UserAccount,
    val clientToken: String,
    val blockId: UUID,
    val workoutId: UUID,
    val secondWorkoutId: UUID,
    val planned: List<UUID>,
)

/** JSON builders and helpers for the log API tests (006 contracts/logging-api.yaml). */
abstract class LogApiTestSupport : BlockApiTestSupport() {

    data class LoggedEx(
        val plannedId: UUID?,
        val originalId: UUID = SQUAT,
        val exerciseId: UUID = originalId,
        val sets: List<Pair<String, String?>> = listOf("5" to "80"),
        val prescription: String = """{"sets":3,"unit":"REPS","amount":{"min":5},"weight":{"kg":80,"mode":"GOAL"}}""",
        val extra: String = "",
    )

    fun fixture(startedDaysAgo: Long = 0): LogFixture {
        val coach = createUser()
        val coachToken = createSession(coach.id)
        val client = activeClient(coach)
        val blockId = UUID.randomUUID()
        val workout = UUID.randomUUID()
        val second = UUID.randomUUID()
        createBlock(
            coachToken, client.id,
            blockJson(id = blockId, weeks = 4, workouts = listOf(W("Full body", listOf(Ex(), Ex(exerciseId = PLANK)), id = workout), W("Conditioning", id = second))),
        ).andExpect { status { isCreated() } }
        if (startedDaysAgo > 0) startedDaysAgo(blockId, startedDaysAgo)
        val planned = jdbc.sql("SELECT id FROM planned_exercise WHERE workout_id = ? ORDER BY position").param(workout).query(UUID::class.java).list().filterNotNull()
        return LogFixture(coach, coachToken, client, createSession(client.id), blockId, workout, second, planned)
    }

    fun logJson(
        id: UUID = UUID.randomUUID(),
        date: LocalDate = TODAY,
        exercises: List<LoggedEx>,
        sleep: String? = "7.5",
        pain: String? = "Lower back is tight",
        durationSeconds: Int = 2852,
        manual: Boolean = false,
    ): String {
        val es = exercises.joinToString(",") { e ->
            val planned = e.plannedId?.let { "\"$it\"" } ?: "null"
            val sets = e.sets.mapIndexed { i, (amount, kg) -> """{"number":${i + 1},"amount":$amount,"weightKg":${kg ?: "null"}}""" }.joinToString(",")
            """{"plannedExerciseId":$planned,"originalExerciseId":"${e.originalId}","exerciseId":"${e.exerciseId}","prescription":${e.prescription},"sets":[$sets]${e.extra}}"""
        }
        val painJson = pain?.let { "\"$it\"" } ?: "null"
        return """{"id":"$id","date":"$date","startedAt":"2026-11-24T08:00:00Z","finishedAt":"2026-11-24T08:47:32Z",
            "durationSeconds":$durationSeconds,"durationManual":$manual,"checkIn":{"sleepHours":${sleep ?: "null"},"pain":$painJson,"otherFactors":null},"exercises":[$es]}"""
    }

    fun postLog(token: String?, workoutId: UUID, json: String): ResultActionsDsl =
        mockMvc.post("/api/v1/me/workouts/$workoutId/logs") {
            token?.let { header("Authorization", "Bearer $it") }; contentType = MediaType.APPLICATION_JSON; content = json
        }

    fun postCoachLog(token: String, clientId: UUID, workoutId: UUID, json: String): ResultActionsDsl =
        mockMvc.post("/api/v1/coach/clients/$clientId/workouts/$workoutId/logs") {
            header("Authorization", "Bearer $token"); contentType = MediaType.APPLICATION_JSON; content = json
        }

    fun get(path: String, token: String?): ResultActionsDsl = mockMvc.get(path) { token?.let { header("Authorization", "Bearer $it") } }

    fun simpleLog(f: LogFixture, id: UUID = UUID.randomUUID(), date: LocalDate = TODAY) =
        logJson(id, date, listOf(LoggedEx(f.planned[0]), LoggedEx(f.planned[1], originalId = PLANK, sets = emptyList(), prescription = """{"sets":3,"unit":"S","amount":{"min":45}}""")))

    companion object {
        val FRONT_SQUAT: UUID = UUID.fromString("4606dc63-d0dd-55f5-8d97-454a7aa5cc3e")
        val PLANK: UUID = UUID.fromString("2ef12602-125c-5b1e-bf0e-d49498f77fe3")
    }
}
