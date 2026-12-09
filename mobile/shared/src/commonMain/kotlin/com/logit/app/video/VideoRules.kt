package com.logit.app.video

import com.logit.app.block.BlockTexts
import com.logit.app.log.ActiveExercise

/** Rules and texts of exercise videos (010 FR-020, FR-023; research R2). */
enum class VideoRowState { PLAYABLE, UPLOADING, UNAVAILABLE }

object VideoRules {
    /** UC08 limit (spec, Clarifications). */
    const val MAX_SECONDS = 180
    const val TOO_LONG = "Videos can be at most 3 minutes long."

    fun allowed(durationSeconds: Int) = durationSeconds in 1..MAX_SECONDS

    /** The last filled set, else the first set (FR-023). */
    fun preselectedSet(e: ActiveExercise): Int =
        e.sets.indexOfLast { it.filled }.takeIf { it >= 0 }?.plus(1) ?: 1

    fun label(setNumber: Int) = "Set $setNumber video"

    /** "Set 2 · 80 kg × 6" from the logged set, or "Set 2" without one (Figma 190:12239). */
    fun playerLabel(setNumber: Int, amount: Double?, weightKg: Double?): String {
        val values = listOfNotNull(weightKg?.let { "${BlockTexts.number(it)} kg" }, amount?.let { BlockTexts.number(it) }).joinToString(" × ")
        return if (values.isEmpty()) "Set $setNumber" else "Set $setNumber · $values"
    }

    /** How a saved video is listed: playable, still uploading, or deleted (010 Edge Cases, Figma 425:16470, 395:16236). */
    fun rowState(video: Video): VideoRowState = when {
        video.available -> VideoRowState.PLAYABLE
        video.status != UPLOADED -> VideoRowState.UPLOADING
        else -> VideoRowState.UNAVAILABLE
    }

    const val UPLOADED = "UPLOADED"

    /** "0:24", "2:05". */
    fun duration(seconds: Int) = "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}
