package com.logit.app.export

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The export sheet (011 FR-002 – FR-006, research R5; Figma 184:11927, 407:15872, 407:15999). */
class ExportRulesTest {
    private val block = CurrentBlock("Strength Foundations", LocalDate(2026, 11, 2), LocalDate(2026, 12, 13))
    private val summary = ExportSummary(1, "Jana Nováková", 3, 46, true, block, LocalDate(2026, 7, 6))

    @Test
    fun defaultsAreTheCurrentBlockThreeSwitchesAndXlsx() {
        val c = ExportRules.defaults(summary)
        assertEquals(ExportPeriod.CURRENT_BLOCK, c.period)
        assertEquals(setOf(ExportContent.SETS, ExportContent.RPE, ExportContent.COMMENTS), c.content)
        assertEquals(ExportFormat.XLSX, c.format)
        assertEquals("Export XLSX", ExportRules.buttonLabel(c.format))
        assertEquals("Export CSV", ExportRules.buttonLabel(ExportFormat.CSV))
    }

    @Test
    fun withoutACurrentBlockAllBlocksIsSelectedAndCurrentBlockNotOffered() {
        val none = summary.copy(hasCurrentBlock = false, currentBlock = null)
        assertEquals(ExportPeriod.ALL_BLOCKS, ExportRules.defaults(none).period)
        assertEquals(listOf(ExportPeriod.ALL_BLOCKS, ExportPeriod.RANGE), ExportRules.periods(none))
        assertEquals(ExportPeriod.entries, ExportRules.periods(summary))
    }

    @Test
    fun oneOfTheFirstThreeSwitchesAndAValidRangeAreNeeded() {
        val c = ExportRules.defaults(summary)
        assertTrue(ExportRules.canExport(c))
        assertFalse(ExportRules.canExport(c.copy(content = setOf(ExportContent.VIDEOS))))
        assertFalse(ExportRules.canExport(c.copy(content = emptySet())))
        val range = c.copy(period = ExportPeriod.RANGE, from = LocalDate(2026, 12, 2), to = LocalDate(2026, 11, 16))
        assertFalse(ExportRules.canExport(range))
        assertTrue(ExportRules.canExport(range.copy(from = LocalDate(2026, 11, 16), to = LocalDate(2026, 11, 16))))
        assertFalse(ExportRules.canExport(range.copy(from = null)))
    }

    @Test
    fun theRequestCarriesDatesOnlyForACustomRange() {
        val c = ExportRules.defaults(summary).copy(from = LocalDate(2026, 11, 16), to = LocalDate(2026, 12, 2))
        val r = ExportRules.request("c1", c)
        assertNull(r.from)
        assertEquals(LocalDate(2026, 11, 16), ExportRules.request("c1", c.copy(period = ExportPeriod.RANGE)).from)
        assertEquals(
            "clientId=c1&period=RANGE&from=2026-11-16&to=2026-12-02&content=SETS,RPE,COMMENTS&format=XLSX",
            KtorExportApi.query(ExportRules.request("c1", c.copy(period = ExportPeriod.RANGE))),
        )
    }

    @Test
    fun textsAsInFigma() {
        val c = ExportRules.defaults(summary)
        assertEquals("3 blocks · 46 workouts logged", ExportRules.headerLine(summary, allClients = false))
        assertEquals("4 clients · 1 workout logged", ExportRules.headerLine(summary.copy(clientCount = 4, workoutsLogged = 1), allClients = true))
        assertEquals("Strength Foundations · Nov 2 – Dec 13", ExportRules.subtitle(ExportPeriod.CURRENT_BLOCK, summary, false, c))
        assertEquals("Each client's current block", ExportRules.subtitle(ExportPeriod.CURRENT_BLOCK, summary, true, c))
        assertEquals("Since July 2026 · 3 blocks", ExportRules.subtitle(ExportPeriod.ALL_BLOCKS, summary, false, c))
        assertEquals("Pick a start and end date", ExportRules.subtitle(ExportPeriod.RANGE, summary, false, c))
        val range = c.copy(period = ExportPeriod.RANGE, from = LocalDate(2026, 11, 16), to = LocalDate(2026, 12, 2))
        assertEquals("Nov 16 – Dec 2, 2026", ExportRules.subtitle(ExportPeriod.RANGE, summary, false, range))
        assertEquals("Dec 28, 2025 – Jan 4, 2026", ExportRules.rangeText(LocalDate(2025, 12, 28), LocalDate(2026, 1, 4)))
    }

    @Test
    fun theFileNameComesFromTheHeader() {
        assertEquals("logit-a.csv", KtorExportApi.fileName("attachment; filename=\"logit-a.csv\"; filename*=UTF-8''logit-a.csv"))
        assertNull(KtorExportApi.fileName("attachment; filename=\"../x\""))
        assertNull(KtorExportApi.fileName(null))
    }
}
