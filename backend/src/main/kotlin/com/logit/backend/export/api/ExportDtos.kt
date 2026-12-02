package com.logit.backend.export.api

import com.logit.backend.common.api.FieldError
import com.logit.backend.common.api.ValidationException
import com.logit.backend.export.domain.ExportContent
import com.logit.backend.export.domain.ExportFormat
import com.logit.backend.export.domain.ExportPeriod
import com.logit.backend.export.domain.ExportRequest
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.UUID

/** Header of the export sheet (011 contracts/export-api.yaml, data-model.md `ExportSummary`). */
data class ExportSummaryDto(
    val clientCount: Int,
    val clientName: String?,
    val blockCount: Int,
    val workoutsLogged: Int,
    val hasCurrentBlock: Boolean,
    val currentBlock: CurrentBlockDto?,
    val firstBlockStart: LocalDate?,
)

data class CurrentBlockDto(val name: String, val startDate: LocalDate, val endDate: LocalDate)

/**
 * Validation of the query parameters into data-model.md `ExportRequest` (`clientId`, `period`,
 * `from`, `to`, `content`, `format`); failures answer `422 VALIDATION_FAILED`.
 */
object ExportRequestParser {

    fun parse(clientId: UUID?, period: String?, from: String?, to: String?, content: List<String>?, format: String?): ExportRequest {
        val errors = mutableListOf<FieldError>()
        val parsedPeriod = enumOrNull<ExportPeriod>(period) ?: null.also { errors += FieldError("period", "INVALID") }
        val parsedFormat = enumOrNull<ExportFormat>(format) ?: null.also { errors += FieldError("format", "INVALID") }
        val items = content.orEmpty().flatMap { it.split(',') }.map { it.trim() }.filter { it.isNotEmpty() }
        val parsedContent = items.mapNotNull { enumOrNull<ExportContent>(it) }.toSet()
        if (parsedContent.size != items.toSet().size || parsedContent.none { it != ExportContent.VIDEOS }) {
            errors += FieldError("content", "INVALID")
        }
        var fromDate: LocalDate? = null
        var toDate: LocalDate? = null
        if (parsedPeriod == ExportPeriod.RANGE) {
            fromDate = date(from) ?: null.also { errors += FieldError("from", "REQUIRED") }
            toDate = date(to) ?: null.also { errors += FieldError("to", "REQUIRED") }
            if (fromDate != null && toDate != null && toDate < fromDate) errors += FieldError("to", "BEFORE_FROM")
        }
        if (errors.isNotEmpty()) throw ValidationException(errors)
        return ExportRequest(clientId, parsedPeriod!!, fromDate, toDate, parsedContent, parsedFormat!!)
    }

    private inline fun <reified T : Enum<T>> enumOrNull(value: String?): T? =
        value?.let { v -> enumValues<T>().firstOrNull { it.name == v } }

    private fun date(value: String?): LocalDate? =
        try {
            value?.let(LocalDate::parse)
        } catch (_: DateTimeParseException) {
            null
        }
}
