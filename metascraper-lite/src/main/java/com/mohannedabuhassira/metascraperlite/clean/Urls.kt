package com.mohannedabuhassira.metascraperlite.clean

import okhttp3.HttpUrl
import java.net.URI
import java.net.URISyntaxException

/**
 * metascraper-helpers `url()`: [value] resolved against [pageUrl] as an http(s) URL, else [value]
 * itself when it's a URI with another scheme (like "mailto:"), else null.
 *
 * Differs: normalize-url's cleanup (stripping credentials, lowercasing the host, dropping the
 * default port) is OkHttp's.
 */
internal fun toUrl(value: String?, pageUrl: HttpUrl): String? {
    if (value.isNullOrEmpty() || value.trimStart().startsWith(JAVASCRIPT_SCHEME, ignoreCase = true)) {
        return null
    }

    val resolved = pageUrl.resolve(value)
        ?.newBuilder()
        ?.username("")
        ?.password("")
        ?.build()
    if (resolved != null) {
        return resolved.toString()
    }

    return value.takeIf(::isUri)
}

private fun isUri(value: String): Boolean =
    try {
        URI(value).scheme != null
    } catch (_: URISyntaxException) {
        false
    }

private const val JAVASCRIPT_SCHEME = "javascript:"
