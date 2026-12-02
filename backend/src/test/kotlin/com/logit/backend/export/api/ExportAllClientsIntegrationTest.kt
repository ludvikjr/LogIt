package com.logit.backend.export.api

import com.logit.backend.block.api.BlockApiTestSupport.Companion.TODAY
import com.logit.backend.video.api.VideoTestSupport
import org.dhatim.fastexcel.reader.ReadableWorkbook
import org.junit.jupiter.api.Test
import java.util.UUID
import kotlin.test.assertEquals

/** 011 US2 (FR-011, FR-012): all active clients in one file. */
class ExportAllClientsIntegrationTest : VideoTestSupport() {

    @Test
    fun `all active clients in one file, clients without logs left out`() {
        val f = fixture()
        // Second client of the same coach with the same name (sheet names must be unique).
        val second = activeClient(f.coach)
        val secondBlock = UUID.randomUUID()
        createBlock(f.coachToken, second.id, blockJson(id = secondBlock, weeks = 4, workouts = listOf(W("Legs")))).andExpect { status { isCreated() } }
        val secondWorkout = jdbc.sql("SELECT id FROM workout WHERE block_id = ?").param(secondBlock).query(UUID::class.java).single()
        // Third client without logs; another coach's client with logs.
        activeClient(f.coach)
        val other = fixture()
        postLog(other.clientToken, other.workoutId, simpleLog(other)).andExpect { status { isCreated() } }
        // Own training of the coach is never part of "all clients".
        jdbc.sql("UPDATE user_account SET coach_id = id WHERE id = ?").param(f.coach.id).update()

        jdbc.sql("UPDATE user_account SET first_name = 'Anna', last_name = 'Adams' WHERE id = ?").param(second.id).update()
        jdbc.sql("UPDATE user_account SET first_name = 'Anna', last_name = 'Adams' WHERE id = ?").param(f.client.id).update()
        postLog(f.clientToken, f.workoutId, simpleLog(f)).andExpect { status { isCreated() } }
        postLog(createSession(second.id), secondWorkout, logJson(exercises = listOf(LoggedEx(null)))).andExpect { status { isCreated() } }

        get("/api/v1/coach/exports/summary", f.coachToken).andExpect {
            status { isOk() }
            jsonPath("$.clientCount") { value(3) }
            jsonPath("$.workoutsLogged") { value(2) }
            jsonPath("$.blockCount") { value(2) }
            jsonPath("$.hasCurrentBlock") { value(true) }
            jsonPath("$.clientName") { doesNotExist() }
            jsonPath("$.currentBlock") { doesNotExist() }
        }

        val csv = get("/api/v1/coach/exports/file?period=CURRENT_BLOCK&content=SETS&format=CSV", f.coachToken).andReturn()
        assertEquals(200, csv.response.status)
        val bytes = csv.response.contentAsByteArray
        val lines = String(bytes, 3, bytes.size - 3, Charsets.UTF_8).trimEnd().split("\r\n").map(ExportApiIntegrationTest::parseCsvLine)
        assertEquals(2, lines.size - 1) // one performed set in each client's log
        assertEquals(setOf("Anna Adams"), lines.drop(1).map { it[0] }.toSet())
        assertEquals("attachment; filename=\"logit-all-clients-current-block.csv\"; filename*=UTF-8''logit-all-clients-current-block.csv", csv.response.getHeader("Content-Disposition"))

        val xlsx = get("/api/v1/coach/exports/file?period=RANGE&from=$TODAY&to=$TODAY&content=SETS&format=XLSX", f.coachToken).andReturn()
        ReadableWorkbook(xlsx.response.contentAsByteArray.inputStream()).use { workbook ->
            assertEquals(listOf("Anna Adams", "Anna Adams (2)"), workbook.sheets.toList().map { it.name })
        }
    }

    @Test
    fun `nothing to export when no client has logs`() {
        val f = fixture()
        get("/api/v1/coach/exports/file?period=ALL_BLOCKS&content=SETS&format=XLSX", f.coachToken).andExpect {
            status { isUnprocessableEntity() }
            jsonPath("$.code") { value("NOTHING_TO_EXPORT") }
        }
    }
}
