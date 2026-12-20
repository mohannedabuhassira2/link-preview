package com.mohannedabuhassira.metascraperlite.clean

import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * metascraper-helpers `date()` (metascraper-helpers/src/date.js), for text values: an ISO 8601
 * string like "2026-12-08T00:00:00.000Z", or null.
 *
 * Differs:
 * - Text that isn't an ISO date or a four-digit year gives null; metascraper reads it with
 *   chrono-node's natural-language parser ("3 hours ago", "Dec 8 2026").
 * - An ISO date and time without an offset is read as UTC; JavaScript reads it as local time.
 */
internal class DateCleaner {
    fun date(value: String): String? {
        val text = condenseWhitespace(value)
        if (YEAR.matches(text)) {
            return "$text-01-01T00:00:00.000Z"
        }

        val match = ISO_DATE.matchEntire(text) ?: return null
        return parse(toFullIsoDate(match))
    }

    /** Fills in what the isostring package lets a value leave out, e.g. "2026-12-08" -> "…T00:00:00.000Z". */
    private fun toFullIsoDate(match: MatchResult): String {
        val (date, time, seconds, fraction, zone) = match.destructured
        val fullTime = time.ifEmpty { "00:00" }
        val fullSeconds = seconds.ifEmpty { "00" }
        val millis = fraction.padEnd(3, '0').take(3)
        val fullZone = zone.ifEmpty { "Z" }

        return "${date}T$fullTime:$fullSeconds.$millis$fullZone"
    }

    private fun parse(isoDate: String): String? {
        val format = SimpleDateFormat(FULL_ISO_PATTERN, Locale.US)
        format.isLenient = false
        format.timeZone = TimeZone.getTimeZone("UTC")

        return try {
            format.parse(isoDate)?.let { isoStringOf(it.time) }
        } catch (_: ParseException) {
            null
        }
    }

    private companion object {
        val YEAR = Regex("\\d{4}")

        /** The isostring package's pattern, with a group for each part. */
        val ISO_DATE = Regex(
            "(\\d{4}-\\d{2}-\\d{2})(?:T(\\d{2}:\\d{2})(?::(\\d{2}))?(?:\\.(\\d{1,6}))?(Z|[+-]\\d{2}:\\d{2})?)?"
        )

        const val FULL_ISO_PATTERN = "yyyy-MM-dd'T'HH:mm:ss.SSSXXX"
    }
}
