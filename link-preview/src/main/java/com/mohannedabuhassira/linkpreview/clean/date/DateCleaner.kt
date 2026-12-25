package com.mohannedabuhassira.linkpreview.clean.date

import com.mohannedabuhassira.linkpreview.clean.text.condenseWhitespace

/**
 * Turns an ISO 8601 date or a four-digit year into a full UTC date like "2026-12-08T00:00:00.000Z".
 * Anything else, like "3 hours ago", gives null. A time without an offset is read as UTC.
 */
internal class DateCleaner {
    fun date(value: String): String? {
        val text = condenseWhitespace(value)
        if (text.length == 4 && text.all { it in '0'..'9' }) {
            return "$text-01-01T00:00:00.000Z"
        }

        return isoStringOf(toFullIsoDate(text))
    }

    /** Fills in the parts an ISO date may leave out, e.g. "2026-12-08" -> "2026-12-08T00:00:00Z". */
    private fun toFullIsoDate(text: String): String {
        if (text.length == DATE_LENGTH) {
            return "${text}T00:00:00Z"
        }

        val date = text.take(DATE_LENGTH)
        val time = text.drop(DATE_LENGTH).replaceFirst(' ', 'T')
        val zoneStart = time.indexOfAny(charArrayOf('Z', 'z', '+', '-'))
        if (zoneStart == -1) {
            return date + withSeconds(time) + "Z"
        }

        return date + withSeconds(time.take(zoneStart)) + withColon(time.drop(zoneStart))
    }

    /** "T10:30" -> "T10:30:00". */
    private fun withSeconds(time: String): String =
        if (time.length == "T10:30".length) "$time:00" else time

    /** "+0200" -> "+02:00". */
    private fun withColon(zone: String): String =
        if (zone.length == "+0200".length) "${zone.take(3)}:${zone.drop(3)}" else zone

    private companion object {
        const val DATE_LENGTH = "2026-12-08".length
    }
}
