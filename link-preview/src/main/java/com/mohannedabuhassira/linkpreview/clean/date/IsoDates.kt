@file:OptIn(ExperimentalTime::class)

package com.mohannedabuhassira.linkpreview.clean.date

import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * [epochMillis] as an ISO 8601 string in UTC with milliseconds, e.g. "2026-12-08T00:00:00.000Z".
 * Uses `kotlin.time` because `java.time` needs Android 8.
 */
internal fun isoStringOf(epochMillis: Long): String {
    val text = Instant.fromEpochMilliseconds(epochMillis).toString()
    return if ('.' in text) text else text.removeSuffix("Z") + ".000Z"
}

/**
 * [dateTime], a full ISO 8601 date and time with an offset like "2026-12-08T10:00:00+02:00", as
 * an ISO 8601 string in UTC, or null when it isn't a real time (e.g. February 30).
 */
internal fun isoStringOf(dateTime: String): String? =
    Instant.parseOrNull(dateTime)?.let { isoStringOf(it.toEpochMilliseconds()) }
