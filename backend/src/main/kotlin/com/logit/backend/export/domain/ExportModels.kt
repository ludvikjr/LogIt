package com.logit.backend.export.domain

import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID

/** Period of an export (011 data-model.md `ExportRequest.period`). */
enum class ExportPeriod { CURRENT_BLOCK, ALL_BLOCKS, RANGE }

/** Content switches (data-model.md `ExportRequest.content`). */
enum class ExportContent { SETS, RPE, COMMENTS, VIDEOS }

/** File format (data-model.md `ExportRequest.format`). */
enum class ExportFormat(val extension: String, val contentType: String) {
    XLSX("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    CSV("csv", "text/csv; charset=utf-8"),
}

/**
 * A validated export request (data-model.md `ExportRequest`): [clientId] null means all active
 * clients (UC07 1a); [from] and [to] are set only for [ExportPeriod.RANGE].
 */
data class ExportRequest(
    val clientId: UUID?,
    val period: ExportPeriod,
    val from: LocalDate?,
    val to: LocalDate?,
    val content: Set<ExportContent>,
    val format: ExportFormat,
)

/** The created file; never stored (research R1). */
class ExportFile(val fileName: String, val format: ExportFormat, val bytes: ByteArray) {
    override fun toString() = "ExportFile(format=$format, size=${bytes.size})"
}

/** A cell value of the file (data-model.md `ExportRow`, "Type in XLSX"). */
sealed interface Cell {
    data class Text(val value: String) : Cell {
        override fun toString() = "Text(***)"
    }
    data class Number(val value: BigDecimal) : Cell
    data class Date(val value: LocalDate) : Cell
    data object Empty : Cell

    companion object {
        fun text(value: String?): Cell = value?.trim()?.takeIf { it.isNotEmpty() }?.let(::Text) ?: Empty
        fun number(value: BigDecimal?): Cell = value?.let { Number(plain(it)) } ?: Empty
        fun number(value: Int?): Cell = value?.let { Number(BigDecimal(it)) } ?: Empty

        /** Without trailing zeros and never in exponent form (80.0 → 80, not 8E+1). */
        fun plain(value: BigDecimal): BigDecimal = value.stripTrailingZeros().let { if (it.scale() < 0) it.setScale(0) else it }
    }
}

/** A sheet of the workbook, or the whole CSV table: a header and rows of cells. */
class Table(val name: String, val header: List<String>, val rows: List<List<Cell>>)
