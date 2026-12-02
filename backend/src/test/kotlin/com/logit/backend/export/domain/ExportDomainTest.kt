package com.logit.backend.export.domain

import com.logit.backend.block.persistence.AmountUnit
import com.logit.backend.block.persistence.WeightMode
import org.dhatim.fastexcel.reader.CellType
import org.dhatim.fastexcel.reader.ReadableWorkbook
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** 011 research R3, R4, R7: cell values, CSV, XLSX, sheet and file names. */
class ExportDomainTest {

    private fun record(
        amountMax: BigDecimal? = null,
        weightMode: WeightMode? = WeightMode.GOAL,
        comment: String? = "=HYPERLINK(\"x\")",
        videos: List<UUID> = emptyList(),
    ) = ExportRecord(
        clientId = UUID.randomUUID(), clientName = "Jana Nováková", date = LocalDate.of(2026, 11, 24), block = "Strength, phase 1",
        week = 2, workout = "Full body", loggedByCoach = true, exercise = "Front squat", plannedExercise = "Barbell back squat",
        setNumber = 1, plannedAmountMin = BigDecimal("8.00"), plannedAmountMax = amountMax, plannedWeightKg = BigDecimal("80.0"),
        weightMode = weightMode, amount = BigDecimal("8.00"), unit = AmountUnit.REPS, weightKg = BigDecimal("82.5"),
        plannedRpeMin = 7, plannedRpeMax = 8, actualRpe = 8, exerciseComment = comment, coachComment = null,
        workoutFeedback = "Good, \"solid\" work", sleepHours = BigDecimal("7.5"), pain = null, otherFactors = null, videoIds = videos,
    )

    @Test
    fun `columns follow the content switches`() {
        assertEquals(
            listOf("Client", "Date", "Block", "Week", "Workout", "Logged by coach", "Exercise", "Planned exercise", "Set", "Planned RPE", "Actual RPE"),
            ExportRows.header(setOf(ExportContent.RPE)),
        )
        assertEquals(23, ExportRows.header(ExportContent.entries.toSet()).size)
    }

    @Test
    fun `planned values are numbers, ranges and limits are text`() {
        assertEquals(Cell.Number(BigDecimal("8")), ExportRows.range(BigDecimal("8.00"), null))
        assertEquals(Cell.Number(BigDecimal("8")), ExportRows.range(BigDecimal("8.00"), BigDecimal("8")))
        assertEquals(Cell.Text("8–10"), ExportRows.range(BigDecimal("8.00"), BigDecimal("10.00")))
        assertEquals(Cell.Text("max 80"), ExportRows.plannedWeight(BigDecimal("80.0"), WeightMode.CAP))
        assertEquals(Cell.Number(BigDecimal("80")), ExportRows.plannedWeight(BigDecimal("80.0"), WeightMode.GOAL))
        assertEquals(Cell.Empty, ExportRows.plannedWeight(null, null))
        val cells = ExportRows.cells(record(amountMax = BigDecimal("10")), setOf(ExportContent.SETS, ExportContent.RPE), "https://x")
        assertEquals(Cell.Text("Yes"), cells[5])
        assertEquals(Cell.Text("Barbell back squat"), cells[7])
        assertEquals(Cell.Text("8–10"), cells[9])
        assertEquals(Cell.Text("reps"), cells[12])
        assertEquals(Cell.Text("7–8"), cells[14])
    }

    @Test
    fun `video links are app links, one per line`() {
        val a = UUID.randomUUID()
        val b = UUID.randomUUID()
        val cells = ExportRows.cells(record(videos = listOf(a, b)), setOf(ExportContent.SETS, ExportContent.VIDEOS), "https://logit.test/")
        assertEquals(Cell.Text("https://logit.test/r/video#id=$a\nhttps://logit.test/r/video#id=$b"), cells.last())
    }

    @Test
    fun `csv has a bom, quotes fields and guards formulas`() {
        val header = ExportRows.header(setOf(ExportContent.COMMENTS))
        val bytes = CsvWriter.write(Table("Sets", header, listOf(ExportRows.cells(record(), setOf(ExportContent.COMMENTS), "https://x"))))
        assertEquals(listOf(0xEF, 0xBB, 0xBF), bytes.take(3).map { it.toInt() and 0xFF })
        val text = String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        val lines = text.split("\r\n")
        assertEquals(header.joinToString(","), lines[0])
        assertTrue(lines[1].startsWith("Jana Nováková,2026-11-24,\"Strength, phase 1\",2,Full body,Yes,"), lines[1])
        assertTrue("\"'=HYPERLINK(\"\"x\"\")\"" in lines[1], lines[1])
        assertTrue("\"Good, \"\"solid\"\" work\"" in lines[1], lines[1])
        assertTrue(lines[1].contains(",7.5,,"), lines[1])
        assertEquals("'-5", CsvWriter.guard("-5"))
        assertEquals("plain", CsvWriter.guard("plain"))
    }

    @Test
    fun `xlsx has a sheet per table with typed cells`() {
        val content = setOf(ExportContent.SETS, ExportContent.COMMENTS)
        val header = ExportRows.header(content)
        val bytes = XlsxWriter.write(
            listOf(
                Table("Jana Nováková", header, listOf(ExportRows.cells(record(), content, "https://x"))),
                Table("Petr Novák", header, listOf(ExportRows.cells(record(), content, "https://x"))),
            ),
        )
        ReadableWorkbook(bytes.inputStream()).use { workbook ->
            val sheets = workbook.sheets.toList()
            assertEquals(listOf("Jana Nováková", "Petr Novák"), sheets.map { it.name })
            val rows = sheets[0].read()
            assertEquals(2, rows.size)
            assertEquals(header, rows[0].stream().map { it.rawValue }.toList())
            val row = rows[1]
            assertEquals(CellType.NUMBER, row.getCell(1).type) // date as a serial number with a date format
            assertEquals(CellType.NUMBER, row.getCell(3).type)
            assertEquals(BigDecimal("82.5"), row.getCell(header.indexOf("Weight (kg)")).asNumber())
            assertEquals(CellType.STRING, row.getCell(header.indexOf("Exercise comment")).type)
            assertEquals("=HYPERLINK(\"x\")", row.getCell(header.indexOf("Exercise comment")).rawValue)
        }
    }

    @Test
    fun `sheet names are cleaned, cut and unique`() {
        assertEquals("Jana Nováková", SheetNames.clean("Jana [Nováková]"))
        assertEquals(31, SheetNames.clean("A".repeat(40)).length)
        assertEquals("Client", SheetNames.clean("[]*?"))
        assertEquals(listOf("Test User", "Test User (2)", "test user (3)"), SheetNames.unique(listOf("Test User", "Test User", "test user")))
        val long = SheetNames.unique(listOf("B".repeat(40), "B".repeat(40)))
        assertEquals(31, long[1].length)
        assertTrue(long[1].endsWith(" (2)"))
    }

    @Test
    fun `file names are ascii slugs with the period`() {
        assertEquals(
            "logit-jana-novakova-2026-11-02-2026-12-13.xlsx",
            ExportFileNames.name("Jana Nováková", ExportFileNames.period(ExportPeriod.CURRENT_BLOCK, LocalDate.of(2026, 11, 2), LocalDate.of(2026, 12, 13)), ExportFormat.XLSX),
        )
        assertEquals("logit-all-clients-all-blocks.csv", ExportFileNames.name(null, ExportFileNames.period(ExportPeriod.ALL_BLOCKS, null, null), ExportFormat.CSV))
        assertEquals(
            "attachment; filename=\"logit-a.csv\"; filename*=UTF-8''logit-a.csv",
            ExportFileNames.contentDisposition("logit-a.csv"),
        )
    }
}
