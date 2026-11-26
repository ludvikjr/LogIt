package com.logit.backend.feedback.domain

import java.util.UUID

/**
 * Position labels of logged exercises as in the workout ("1", "2a", "2b"): exercises of one
 * superset share a number and get letters; a single exercise has the number only.
 */
object ReviewLabels {
    fun of(supersetKeys: List<UUID?>): List<String> {
        val labels = ArrayList<String>(supersetKeys.size)
        var group = 0
        var i = 0
        while (i < supersetKeys.size) {
            val key = supersetKeys[i]
            var end = i + 1
            if (key != null) while (end < supersetKeys.size && supersetKeys[end] == key) end++
            group++
            if (end - i == 1) labels += "$group" else for (j in i until end) labels += "$group${'a' + (j - i)}"
            i = end
        }
        return labels
    }
}
