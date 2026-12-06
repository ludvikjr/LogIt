package com.logit.backend.export.api

import com.logit.backend.block.api.BlockApiTestSupport.Companion.TODAY
import com.logit.backend.log.api.LogApiTestSupport.Companion.FRONT_SQUAT
import com.logit.backend.log.api.LogFixture
import com.logit.backend.video.api.VideoTestSupport
import org.dhatim.fastexcel.reader.ReadableWorkbook
import org.junit.jupiter.api.Test
import org.springframework.test.web.servlet.MvcResult
import java.math.BigDecimal
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** 011 US1 (FR-002 – FR-010, FR-013, FR-015): export of one client in both formats. */
class ExportApiIntegrationTest : VideoTestSupport() {

    private class Data(val f: LogFixture, val video: UUID, val deletedVideo: UUID, val swappedLog: UUID)

    /**
     * A client "Jana Nováková" with a swapped exercise, a check-in, a comment, the coach's comment
     * and feedback, two videos (one deleted later) and a workout logged by the coach.
     */
    private fun data(): Data {
        val f = fixture()
        jdbc.sql("UPDATE user_account SET first_name = 'Jana', last_name = 'Nováková' WHERE id = ?").param(f.client.id).update()
        val video = uploaded(f, set = 1)
        val deleted = uploaded(f, set = 2)
        val logId = UUID.randomUUID()
        val prescription = """{"sets":3,"unit":"REPS","amount":{"min":8,"max":10},"rpe":{"min":7,"max":8}}"""
        val extra = ""","feedbackComment":"=cmd|calc","actualRpe":8,"videos":[{"id":"$video","setNumber":1},{"id":"$deleted","setNumber":2}]"""
        postLog(
            f.clientToken, f.workoutId,
            logJson(logId, exercises = listOf(LoggedEx(f.planned[0], exerciseId = FRONT_SQUAT, sets = listOf("8" to "60", "9" to "62.5"), prescription = prescription, extra = extra))),
        ).andExpect { status { isCreated() } }
        sendComment(f.coachToken, logId, firstExercise(logId), text(text = "Knees out")).andExpect { status { isCreated() } }
        sendFeedback(f.coachToken, logId, text(text = "Solid, well done")).andExpect { status { isCreated() } }
        jdbc.sql("UPDATE exercise_video SET deleted_at = now() WHERE id = ?").param(deleted).update()
        postCoachLog(f.coachToken, f.client.id, f.secondWorkoutId, logJson(exercises = listOf(LoggedEx(null)), pain = null)).andExpect { status { isCreated() } }
        return Data(f, video, deleted, logId)
    }

    private fun file(token: String, query: String): MvcResult =
        get("/api/v1/coach/exports/file?$query", token).andReturn()

    private fun csvLines(result: MvcResult): List<List<String>> {
        val bytes = result.response.contentAsByteArray
        assertEquals(listOf(0xEF, 0xBB, 0xBF), bytes.take(3).map { it.toInt() and 0xFF })
        return String(bytes, 3, bytes.size - 3, Charsets.UTF_8).trimEnd().split("\r\n").map(::parseCsvLine)
    }

    @Test
    fun `summary of one client`() {
        val d = data()
        get("/api/v1/coach/exports/summary?clientId=${d.f.client.id}", d.f.coachToken).andExpect {
            status { isOk() }
            jsonPath("$.clientCount") { value(1) }
            jsonPath("$.clientName") { value("Jana Nováková") }
            jsonPath("$.blockCount") { value(1) }
            jsonPath("$.workoutsLogged") { value(2) }
            jsonPath("$.hasCurrentBlock") { value(true) }
            jsonPath("$.currentBlock.startDate") { value(TODAY.toString()) }
            jsonPath("$.firstBlockStart") { value(TODAY.toString()) }
        }
    }

    @Test
    fun `csv with all content of the current block`() {
        val d = data()
        val before = jdbc.sql("SELECT count(*) FROM workout_log_set").query(Long::class.java).single()
        val result = file(d.f.coachToken, "clientId=${d.f.client.id}&period=CURRENT_BLOCK&content=SETS,RPE,COMMENTS,VIDEOS&format=CSV")
        assertEquals(200, result.response.status)
        assertEquals("text/csv;charset=utf-8", result.response.contentType?.replace(" ", "")?.lowercase())
        assertTrue(result.response.getHeader("Content-Disposition")!!.startsWith("attachment; filename=\"logit-jana-novakova-2026-11-24-"))
        assertTrue("no-store" in result.response.getHeader("Cache-Control")!!)

        val lines = csvLines(result)
        val header = lines[0]
        val rows = lines.drop(1)
        val col = { row: List<String>, name: String -> row[header.indexOf(name)] }
        assertEquals(3, rows.size) // two sets of the client's log, one of the coach's log
        val first = rows.first { col(it, "Exercise") == "Front squat" }
        assertEquals("Jana Nováková", col(first, "Client"))
        assertEquals(TODAY.toString(), col(first, "Date"))
        assertEquals("Barbell back squat", col(first, "Planned exercise"))
        assertEquals("8–10", col(first, "Planned amount"))
        assertEquals("", col(first, "Planned weight (kg)")) // a swap carries no weight target (006)
        assertEquals("7–8", col(first, "Planned RPE"))
        assertEquals("8", col(first, "Actual RPE"))
        assertEquals("'=cmd|calc", col(first, "Exercise comment"))
        assertEquals("Knees out", col(first, "Coach comment"))
        assertEquals("Solid, well done", col(first, "Workout feedback"))
        assertEquals("7.5", col(first, "Sleep (h)"))
        assertEquals("Lower back is tight", col(first, "Pain"))
        assertEquals("http://localhost:8080/r/video#id=${d.video}", col(first, "Video links"))
        val second = rows.first { col(it, "Exercise") == "Front squat" && col(it, "Set") == "2" }
        assertEquals("", col(second, "Video links")) // the deleted video has no link
        assertEquals("62.5", col(second, "Weight (kg)"))
        val coachLogged = rows.single { col(it, "Logged by coach") == "Yes" }
        assertEquals("", col(coachLogged, "Pain"))
        assertEquals(before, jdbc.sql("SELECT count(*) FROM workout_log_set").query(Long::class.java).single())
    }

    @Test
    fun `the export never contains the client's details`() {
        val d = data()
        withDetails(d.f.client)
        val all = "clientId=${d.f.client.id}&period=ALL_BLOCKS&content=SETS,RPE,COMMENTS,VIDEOS"
        val csv = String(file(d.f.coachToken, "$all&format=CSV").response.contentAsByteArray, Charsets.UTF_8)
        val xlsx = ReadableWorkbook(file(d.f.coachToken, "$all&format=XLSX").response.contentAsByteArray.inputStream()).use { workbook ->
            workbook.sheets.toList().flatMap { sheet -> sheet.read().flatMap { row -> row.stream().map { it?.rawValue.orEmpty() }.toList() } }.joinToString("\n")
        }
        for (content in listOf(csv, xlsx)) {
            for (value in listOf("1996-03-04", "182", "80.5", "+420777123456", "777123456")) {
                assertFalse(value in content, "the export contains $value")
            }
        }
    }

    @Test
    fun `switched off content is not exported`() {
        val d = data()
        val header = csvLines(file(d.f.coachToken, "clientId=${d.f.client.id}&period=ALL_BLOCKS&content=SETS&format=CSV"))[0]
        assertFalse(header.any { it in listOf("Actual RPE", "Planned RPE", "Exercise comment", "Coach comment", "Workout feedback", "Sleep (h)", "Pain", "Video links") })
        assertTrue("Amount" in header)
    }

    @Test
    fun `xlsx has one sheet named after the client with typed cells`() {
        val d = data()
        val result = file(d.f.coachToken, "clientId=${d.f.client.id}&period=ALL_BLOCKS&content=SETS,RPE&format=XLSX")
        assertEquals(200, result.response.status)
        assertEquals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", result.response.contentType)
        ReadableWorkbook(result.response.contentAsByteArray.inputStream()).use { workbook ->
            val sheets = workbook.sheets.toList()
            assertEquals(listOf("Jana Nováková"), sheets.map { it.name })
            val rows = sheets[0].read()
            val header = rows[0].stream().map { it.rawValue }.toList()
            assertEquals(4, rows.size)
            val set = rows.drop(1).first { it.getCell(header.indexOf("Weight (kg)")).rawValue == "62.5" }
            assertEquals(BigDecimal("9"), set.getCell(header.indexOf("Amount")).asNumber())
            assertEquals("reps", set.getCell(header.indexOf("Unit")).rawValue)
        }
    }

    @Test
    fun `custom range filters by the logged date`() {
        val d = data()
        val inside = csvLines(file(d.f.coachToken, "clientId=${d.f.client.id}&period=RANGE&from=$TODAY&to=$TODAY&content=SETS&format=CSV"))
        assertEquals(4, inside.size)
        get("/api/v1/coach/exports/file?clientId=${d.f.client.id}&period=RANGE&from=${TODAY.plusDays(1)}&to=${TODAY.plusDays(7)}&content=SETS&format=CSV", d.f.coachToken)
            .andExpect {
                status { isUnprocessableEntity() }
                jsonPath("$.code") { value("NOTHING_TO_EXPORT") }
            }
    }

    @Test
    fun `invalid requests are rejected`() {
        val d = data()
        val base = "/api/v1/coach/exports/file?clientId=${d.f.client.id}"
        get("$base&period=RANGE&content=SETS&format=CSV", d.f.coachToken).andExpect {
            status { isUnprocessableEntity() }
            jsonPath("$.code") { value("VALIDATION_FAILED") }
        }
        get("$base&period=RANGE&from=$TODAY&to=${TODAY.minusDays(1)}&content=SETS&format=CSV", d.f.coachToken).andExpect { status { isUnprocessableEntity() } }
        get("$base&period=ALL_BLOCKS&content=VIDEOS&format=CSV", d.f.coachToken).andExpect { status { isUnprocessableEntity() } }
        get("$base&period=ALL_BLOCKS&content=SETS&format=PDF", d.f.coachToken).andExpect { status { isUnprocessableEntity() } }
    }

    @Test
    fun `a client without logs has nothing to export`() {
        val f = fixture()
        get("/api/v1/coach/exports/file?clientId=${f.client.id}&period=ALL_BLOCKS&content=SETS&format=XLSX", f.coachToken).andExpect {
            status { isUnprocessableEntity() }
            jsonPath("$.code") { value("NOTHING_TO_EXPORT") }
        }
    }

    companion object {
        /** Minimal RFC 4180 line parser for the tests. */
        fun parseCsvLine(line: String): List<String> {
            val fields = mutableListOf<String>()
            val current = StringBuilder()
            var quoted = false
            var i = 0
            while (i < line.length) {
                val c = line[i]
                when {
                    quoted && c == '"' && i + 1 < line.length && line[i + 1] == '"' -> { current.append('"'); i++ }
                    c == '"' -> quoted = !quoted
                    c == ',' && !quoted -> { fields += current.toString(); current.clear() }
                    else -> current.append(c)
                }
                i++
            }
            fields += current.toString()
            return fields
        }
    }
}
