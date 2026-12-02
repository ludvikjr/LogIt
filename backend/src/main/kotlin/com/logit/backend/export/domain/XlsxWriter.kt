package com.logit.backend.export.domain

import org.dhatim.fastexcel.Workbook
import java.io.ByteArrayOutputStream

/**
 * Excel workbook with one sheet per table (011 research R2, FR-008): typed date and number cells,
 * text always as string cells (never formulas), a bold, frozen and filtered header row.
 */
object XlsxWriter {
    private const val DATE_FORMAT = "yyyy-mm-dd"
    private const val MAX_WIDTH = 50.0

    fun write(tables: List<Table>): ByteArray {
        val out = ByteArrayOutputStream()
        val workbook = Workbook(out, "LogIt", "1.0")
        tables.forEach { table ->
            val sheet = workbook.newWorksheet(table.name)
            table.header.forEachIndexed { column, name ->
                sheet.value(0, column, name)
                sheet.style(0, column).bold().set()
            }
            table.rows.forEachIndexed { index, row ->
                val r = index + 1
                row.forEachIndexed { column, cell ->
                    when (cell) {
                        is Cell.Text -> sheet.value(r, column, cell.value)
                        is Cell.Number -> sheet.value(r, column, cell.value)
                        is Cell.Date -> {
                            sheet.value(r, column, cell.value)
                            sheet.style(r, column).format(DATE_FORMAT).set()
                        }
                        Cell.Empty -> Unit
                    }
                }
            }
            table.header.indices.forEach { column ->
                val longest = (listOf(table.header[column].length) + table.rows.map { width(it.getOrNull(column)) }).max()
                sheet.width(column, (longest + 2.0).coerceAtMost(MAX_WIDTH))
            }
            sheet.freezePane(0, 1)
            if (table.header.isNotEmpty()) sheet.setAutoFilter(0, 0, table.header.size - 1)
            sheet.finish()
        }
        workbook.finish()
        return out.toByteArray()
    }

    private fun width(cell: Cell?): Int = when (cell) {
        is Cell.Text -> cell.value.lines().maxOf { it.length }
        is Cell.Number -> cell.value.toPlainString().length
        is Cell.Date -> 10
        else -> 0
    }
}
