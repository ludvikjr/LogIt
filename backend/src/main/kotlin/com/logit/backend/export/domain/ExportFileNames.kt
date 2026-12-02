package com.logit.backend.export.domain

import java.net.URLEncoder
import java.text.Normalizer
import java.time.LocalDate

/**
 * File names of exports (011 research R7): `logit-{client}-{period}.{ext}` as an ASCII slug, sent in
 * `Content-Disposition` with `filename` and `filename*`.
 */
object ExportFileNames {

    fun name(client: String?, period: String, format: ExportFormat): String =
        listOf("logit", client?.let(::slug)?.ifEmpty { "client" } ?: "all-clients", period).joinToString("-") + "." + format.extension

    fun period(period: ExportPeriod, from: LocalDate?, to: LocalDate?): String = when {
        from != null && to != null -> "$from-$to"
        period == ExportPeriod.ALL_BLOCKS -> "all-blocks"
        period == ExportPeriod.CURRENT_BLOCK -> "current-block"
        else -> "range"
    }

    fun slug(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')

    fun contentDisposition(fileName: String): String {
        val ascii = fileName.filter { it.code in 0x20..0x7E && it != '"' && it != '\\' }
        val encoded = URLEncoder.encode(fileName, Charsets.UTF_8).replace("+", "%20")
        return "attachment; filename=\"$ascii\"; filename*=UTF-8''$encoded"
    }
}
