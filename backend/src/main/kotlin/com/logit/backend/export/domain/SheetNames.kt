package com.logit.backend.export.domain

/**
 * Excel sheet names from client names (011 research R7): without `[ ] : * ? / \`, no leading or
 * trailing apostrophe, at most 31 characters and unique (case-insensitive) with a " (2)" suffix.
 */
object SheetNames {
    const val MAX_LENGTH = 31
    private val forbidden = Regex("""[\[\]:*?/\\]""")

    fun unique(names: List<String>): List<String> {
        val used = mutableSetOf<String>()
        return names.map { name ->
            val base = clean(name)
            var candidate = base
            var n = 2
            while (candidate.lowercase() in used) {
                val suffix = " ($n)"
                candidate = base.take(MAX_LENGTH - suffix.length).trimEnd() + suffix
                n++
            }
            used += candidate.lowercase()
            candidate
        }
    }

    fun clean(name: String): String {
        val cleaned = forbidden.replace(name, "").trim().trim('\'').trim()
        return cleaned.take(MAX_LENGTH).trimEnd().ifEmpty { "Client" }
    }
}
