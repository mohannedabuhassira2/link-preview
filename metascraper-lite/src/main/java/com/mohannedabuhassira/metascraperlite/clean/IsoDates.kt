package com.mohannedabuhassira.metascraperlite.clean

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * JavaScript `new Date(epochMillis).toISOString()`. Null outside the range JavaScript dates
 * support, where `toISOString` throws. Uses `java.text` because `java.time` needs Android 8.
 */
internal fun isoStringOf(epochMillis: Long): String? {
    if (epochMillis !in -MAX_JS_DATE_MILLIS..MAX_JS_DATE_MILLIS) {
        return null
    }

    val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
    format.timeZone = TimeZone.getTimeZone("UTC")
    return format.format(Date(epochMillis))
}

private const val MAX_JS_DATE_MILLIS = 8_640_000_000_000_000L
