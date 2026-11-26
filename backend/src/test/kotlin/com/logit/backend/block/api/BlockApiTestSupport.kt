package com.logit.backend.block.api

import com.logit.backend.auth.persistence.Role
import com.logit.backend.auth.persistence.UserAccount
import com.logit.backend.support.IntegrationTest
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put
import java.time.LocalDate
import java.util.UUID

/** JSON builders and helpers for the block API tests (contracts/blocks-api.yaml). */
abstract class BlockApiTestSupport : IntegrationTest() {

    data class Ex(
        val exerciseId: UUID = SQUAT,
        val sets: Int = 3,
        val amount: String = "10",
        val supersetId: UUID? = null,
        val id: UUID = UUID.randomUUID(),
        val extra: String = "",
    )

    data class W(
        val name: String = "Full body",
        val exercises: List<Ex> = listOf(Ex()),
        val supersets: Map<UUID, Int> = emptyMap(),
        val id: UUID = UUID.randomUUID(),
        val durationMinutes: Int? = null,
    )

    fun blockJson(
        id: UUID = UUID.randomUUID(),
        name: String = "Strength Foundations",
        start: LocalDate = TODAY,
        weeks: Int = 4,
        workouts: List<W> = listOf(W()),
    ): String {
        val ws = workouts.joinToString(",") { w ->
            val ss = w.supersets.entries.joinToString(",") { (sid, rounds) -> """{"id":"$sid","rounds":$rounds}""" }
            val es = w.exercises.joinToString(",") { e ->
                val superset = e.supersetId?.let { "\"$it\"" } ?: "null"
                """{"id":"${e.id}","exerciseId":"${e.exerciseId}","supersetId":$superset,"sets":${e.sets},"unit":"REPS","amount":{"min":${e.amount}}${e.extra}}"""
            }
            val duration = w.durationMinutes?.let { ""","durationMinutes":$it""" }.orEmpty()
            """{"id":"${w.id}","name":"${w.name}"$duration,"supersets":[$ss],"exercises":[$es]}"""
        }
        return """{"id":"$id","name":"$name","startDate":"$start","weeks":$weeks,"workouts":[$ws]}"""
    }

    /** An `ACTIVE` client of [coach]. */
    fun activeClient(coach: UserAccount): UserAccount {
        val client = createUser(email = "client-${UUID.randomUUID()}@example.com", role = Role.CLIENT)
        jdbc.sql("UPDATE user_account SET coach_id = ? WHERE id = ?").param(coach.id).param(client.id).update()
        return client
    }

    fun createBlock(token: String, clientId: UUID, json: String): ResultActionsDsl =
        mockMvc.post("/api/v1/coach/clients/$clientId/blocks") {
            header("Authorization", "Bearer $token"); contentType = MediaType.APPLICATION_JSON; content = json
        }

    fun updateBlock(token: String, blockId: UUID, json: String): ResultActionsDsl =
        mockMvc.put("/api/v1/coach/blocks/$blockId") {
            header("Authorization", "Bearer $token"); contentType = MediaType.APPLICATION_JSON; content = json
        }

    /** Moves the stored dates of [blockId] so that the block started [daysAgo] days before today. */
    fun startedDaysAgo(blockId: UUID, daysAgo: Long) {
        jdbc.sql("UPDATE training_block SET start_date = ? WHERE id = ?").param(TODAY.minusDays(daysAgo)).param(blockId).update()
    }

    companion object {
        /** `MutableClock.START` in Europe/Prague. */
        val TODAY: LocalDate = LocalDate.of(2026, 11, 24)
        val SQUAT: UUID = UUID.fromString("855e1318-63a9-51fe-9dd1-b8fa76c80351") // Barbell back squat
    }
}
