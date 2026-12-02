package com.logit.backend.export.domain

import java.io.ByteArrayOutputStream

/**
 * RFC 4180 CSV for spreadsheet editors (011 research R3): UTF-8 with a byte order mark, commas,
 * CRLF, quoting when needed, ISO dates, decimal points and an apostrophe before text that a
 * spreadsheet would read as a formula.
 */
object CsvWriter {
    private val bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
    private val formulaStarts = setOf('=', '+', '-', '@', '\t', '\r')

    fun write(table: Table): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(bom)
        val text = buildString {
            appendLine(table.header.map(::field))
            table.rows.forEach { row -> appendLine(row.map(::value)) }
        }
        out.write(text.toByteArray(Charsets.UTF_8))
        return out.toByteArray()
    }

    private fun StringBuilder.appendLine(fields: List<String>) {
        append(fields.joinToString(","))
        append("\r\n")
    }

    private fun value(cell: Cell): String = when (cell) {
        is Cell.Text -> field(guard(cell.value))
        is Cell.Number -> cell.value.toPlainString()
        is Cell.Date -> cell.value.toString()
        Cell.Empty -> ""
    }

    /** Text typed by users never starts a formula (CSV injection, OWASP). */
    fun guard(text: String): String = if (text.isNotEmpty() && text[0] in formulaStarts) "'$text" else text

    private fun field(text: String): String =
        if (text.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + text.replace("\"", "\"\"") + "\"" else text
}
