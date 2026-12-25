package com.mohannedabuhassira.linkpreview.clean.date

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** [epochMillis] as an ISO 8601 string in UTC. Uses `java.text` because `java.time` needs Android 8. */
internal fun isoStringOf(epochMillis: Long): String {
    val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
    format.timeZone = TimeZone.getTimeZone("UTC")
    return format.format(Date(epochMillis))
}
