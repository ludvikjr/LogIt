package com.logit.app.core.format

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** Dates as written in Figma ("Nov 25", "Nov 25, 2026"), in the device's time zone. English, prepared for localization. */
object Dates {
    val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    fun parse(iso: String): Instant? = runCatching { Instant.parse(iso) }.getOrNull()

    fun short(instant: Instant, zone: TimeZone = TimeZone.currentSystemDefault()): String =
        instant.toLocalDateTime(zone).date.let { "${MONTHS[it.month.ordinal]} ${it.day}" }

    fun long(date: LocalDate): String = "${MONTHS[date.month.ordinal]} ${date.day}, ${date.year}"

    fun long(instant: Instant, zone: TimeZone = TimeZone.currentSystemDefault()): String =
        long(instant.toLocalDateTime(zone).date)

    /** Short date of an ISO timestamp from the API, or an empty string when it cannot be read. */
    fun shortIso(iso: String): String = parse(iso)?.let { short(it) }.orEmpty()

    fun longIso(iso: String): String = parse(iso)?.let { long(it) }.orEmpty()
}
