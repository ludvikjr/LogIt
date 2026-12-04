package com.logit.app.export

import com.logit.app.block.BlockTexts
import kotlinx.datetime.LocalDate

/** The coach's choices in the export sheet (011 FR-003 – FR-006). */
data class ExportChoices(
    val period: ExportPeriod,
    val from: LocalDate? = null,
    val to: LocalDate? = null,
    val content: Set<ExportContent> = ExportRules.DEFAULT_CONTENT,
    val format: ExportFormat = ExportFormat.XLSX,
)

/** Rules and texts of the export sheet (011 FR-002 – FR-006, research R5; Figma 184:11927, 407:15872, 407:15999). */
object ExportRules {
    val DEFAULT_CONTENT = setOf(ExportContent.SETS, ExportContent.RPE, ExportContent.COMMENTS)

    const val NOTHING_TO_EXPORT = "No workouts logged in this period."
    const val EXPORT_FAILED = "Can't create the file. Check your connection and try again."
    const val LOAD_FAILED = "Can't load the export. Check your connection and try again."
    const val SHARE_NOTE = "Opens the share sheet: email it, save to Files…"
    const val PICK_RANGE = "Pick a start and end date"
    const val DONE = "Done"

    /** Shown when the share menu reports the file was sent or saved (FR-016, Figma 415:15884). */
    fun exported(fileName: String) = "Results exported: $fileName"

    private val MONTH_NAMES = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December",
    )

    /** "Current block" is offered only when there is one (spec, Edge Cases). */
    fun periods(summary: ExportSummary): List<ExportPeriod> =
        if (summary.hasCurrentBlock) ExportPeriod.entries else listOf(ExportPeriod.ALL_BLOCKS, ExportPeriod.RANGE)

    fun defaults(summary: ExportSummary): ExportChoices =
        ExportChoices(if (summary.hasCurrentBlock) ExportPeriod.CURRENT_BLOCK else ExportPeriod.ALL_BLOCKS)

    /** At least one of the first three switches is on (FR-005) and a custom range is valid (FR-004). */
    fun canExport(choices: ExportChoices): Boolean =
        choices.content.any { it != ExportContent.VIDEOS } && (choices.period != ExportPeriod.RANGE || rangeValid(choices))

    fun rangeValid(choices: ExportChoices): Boolean {
        val from = choices.from ?: return false
        val to = choices.to ?: return false
        return from <= to
    }

    fun request(clientId: String?, choices: ExportChoices) = ExportRequest(
        clientId = clientId,
        period = choices.period,
        from = choices.from.takeIf { choices.period == ExportPeriod.RANGE },
        to = choices.to.takeIf { choices.period == ExportPeriod.RANGE },
        content = choices.content,
        format = choices.format,
    )

    fun buttonLabel(format: ExportFormat) = "Export ${format.name}"

    /** "3 blocks · 46 workouts logged" / "4 clients · 132 workouts logged" (FR-002, FR-011). */
    fun headerLine(summary: ExportSummary, allClients: Boolean): String {
        val first = if (allClients) plural(summary.clientCount, "client") else plural(summary.blockCount, "block")
        return "$first · ${plural(summary.workoutsLogged, "workout")} logged"
    }

    fun title(period: ExportPeriod) = when (period) {
        ExportPeriod.CURRENT_BLOCK -> "Current block"
        ExportPeriod.ALL_BLOCKS -> "All blocks"
        ExportPeriod.RANGE -> "Custom range"
    }

    /** Subtitles of the period rows (FR-003). */
    fun subtitle(period: ExportPeriod, summary: ExportSummary, allClients: Boolean, choices: ExportChoices): String = when (period) {
        ExportPeriod.CURRENT_BLOCK ->
            if (allClients) {
                "Each client's current block"
            } else {
                summary.currentBlock?.let { "${it.name} · ${BlockTexts.dateRange(it.startDate, it.endDate)}" }.orEmpty()
            }
        ExportPeriod.ALL_BLOCKS ->
            listOfNotNull(summary.firstBlockStart?.let { "Since ${monthYear(it)}" }, plural(summary.blockCount, "block")).joinToString(" · ")
        ExportPeriod.RANGE ->
            if (choices.period == ExportPeriod.RANGE && choices.from != null && choices.to != null) rangeText(choices.from, choices.to) else PICK_RANGE
    }

    /** "Nov 16 – Dec 2, 2026" (Figma 407:15872). */
    fun rangeText(from: LocalDate, to: LocalDate): String {
        val start = BlockTexts.shortDate(from) + if (from.year != to.year) ", ${from.year}" else ""
        return "$start – ${BlockTexts.shortDate(to)}, ${to.year}"
    }

    fun monthYear(date: LocalDate) = "${MONTH_NAMES[date.month.ordinal]} ${date.year}"

    fun plural(n: Int, word: String) = "$n ${if (n == 1) word else word + "s"}"
}
