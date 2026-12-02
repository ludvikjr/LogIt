package com.logit.backend.export.domain

import com.logit.backend.block.persistence.AmountUnit
import com.logit.backend.block.persistence.WeightMode
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

/**
 * One performed set with everything the export may show (011 data-model.md `ExportRow`). Health
 * data and comments are masked in [toString] (constitution III).
 */
class ExportRecord(
    val clientId: UUID,
    val clientName: String,
    val date: LocalDate,
    val block: String,
    val week: Int,
    val workout: String,
    val loggedByCoach: Boolean,
    val exercise: String,
    val plannedExercise: String?,
    val setNumber: Int,
    val plannedAmountMin: BigDecimal,
    val plannedAmountMax: BigDecimal?,
    val plannedWeightKg: BigDecimal?,
    val weightMode: WeightMode?,
    val amount: BigDecimal,
    val unit: AmountUnit,
    val weightKg: BigDecimal?,
    val plannedRpeMin: Int?,
    val plannedRpeMax: Int?,
    val actualRpe: Int?,
    val exerciseComment: String?,
    val coachComment: String?,
    val workoutFeedback: String?,
    val sleepHours: BigDecimal?,
    val pain: String?,
    val otherFactors: String?,
    val videoIds: List<UUID>,
) {
    override fun toString() = "ExportRecord(date=$date, set=$setNumber)"
}

/** Columns and cell values of the export (research R4, data-model.md `ExportRow`). */
object ExportRows {

    private class Column(val header: String, val group: ExportContent?, val value: (ExportRecord, String) -> Cell)

    private val columns = listOf(
        Column("Client", null) { r, _ -> Cell.text(r.clientName) },
        Column("Date", null) { r, _ -> Cell.Date(r.date) },
        Column("Block", null) { r, _ -> Cell.text(r.block) },
        Column("Week", null) { r, _ -> Cell.number(r.week) },
        Column("Workout", null) { r, _ -> Cell.text(r.workout) },
        Column("Logged by coach", null) { r, _ -> if (r.loggedByCoach) Cell.Text("Yes") else Cell.Empty },
        Column("Exercise", null) { r, _ -> Cell.text(r.exercise) },
        Column("Planned exercise", null) { r, _ -> Cell.text(r.plannedExercise) },
        Column("Set", null) { r, _ -> Cell.number(r.setNumber) },
        Column("Planned amount", ExportContent.SETS) { r, _ -> range(r.plannedAmountMin, r.plannedAmountMax) },
        Column("Planned weight (kg)", ExportContent.SETS) { r, _ -> plannedWeight(r.plannedWeightKg, r.weightMode) },
        Column("Amount", ExportContent.SETS) { r, _ -> Cell.number(r.amount) },
        Column("Unit", ExportContent.SETS) { r, _ -> Cell.Text(unitLabel(r.unit)) },
        Column("Weight (kg)", ExportContent.SETS) { r, _ -> Cell.number(r.weightKg) },
        Column("Planned RPE", ExportContent.RPE) { r, _ ->
            r.plannedRpeMin?.let { range(BigDecimal(it), r.plannedRpeMax?.let(::BigDecimal)) } ?: Cell.Empty
        },
        Column("Actual RPE", ExportContent.RPE) { r, _ -> Cell.number(r.actualRpe) },
        Column("Exercise comment", ExportContent.COMMENTS) { r, _ -> Cell.text(r.exerciseComment) },
        Column("Coach comment", ExportContent.COMMENTS) { r, _ -> Cell.text(r.coachComment) },
        Column("Workout feedback", ExportContent.COMMENTS) { r, _ -> Cell.text(r.workoutFeedback) },
        Column("Sleep (h)", ExportContent.COMMENTS) { r, _ -> Cell.number(r.sleepHours) },
        Column("Pain", ExportContent.COMMENTS) { r, _ -> Cell.text(r.pain) },
        Column("Other factors", ExportContent.COMMENTS) { r, _ -> Cell.text(r.otherFactors) },
        Column("Video links", ExportContent.VIDEOS) { r, base ->
            Cell.text(r.videoIds.joinToString("\n") { videoLink(base, it) })
        },
    )

    /** Column names for the switched-on content, in the order of data-model.md `ExportRow`. */
    fun header(content: Set<ExportContent>): List<String> = selected(content).map { it.header }

    /** Cells of [record] for the switched-on content; video links use [publicBaseUrl]. */
    fun cells(record: ExportRecord, content: Set<ExportContent>, publicBaseUrl: String): List<Cell> =
        selected(content).map { it.value(record, publicBaseUrl) }

    /** App link of a video (research R8, contracts/deep-links.md). */
    fun videoLink(publicBaseUrl: String, videoId: UUID): String = "${publicBaseUrl.trimEnd('/')}/r/video#id=$videoId"

    /** A single value as a number, a range as text "8–10" (research R4). */
    fun range(min: BigDecimal, max: BigDecimal?): Cell =
        if (max == null || max.compareTo(min) == 0) {
            Cell.number(min)
        } else {
            Cell.Text("${plain(min)}–${plain(max)}")
        }

    /** A weight goal as a number, a weight limit as text "max 80" (research R4). */
    fun plannedWeight(weightKg: BigDecimal?, mode: WeightMode?): Cell = when {
        weightKg == null -> Cell.Empty
        mode == WeightMode.CAP -> Cell.Text("max ${plain(weightKg)}")
        else -> Cell.number(weightKg)
    }

    fun unitLabel(unit: AmountUnit): String = when (unit) {
        AmountUnit.REPS -> "reps"
        AmountUnit.S -> "s"
        AmountUnit.MIN -> "min"
        AmountUnit.M -> "m"
        AmountUnit.KM -> "km"
        AmountUnit.KCAL -> "kcal"
    }

    private fun plain(value: BigDecimal): String = value.stripTrailingZeros().toPlainString()

    private fun selected(content: Set<ExportContent>) = columns.filter { it.group == null || it.group in content }
}
