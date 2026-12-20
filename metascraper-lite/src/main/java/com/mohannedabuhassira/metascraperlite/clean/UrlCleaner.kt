package com.mohannedabuhassira.metascraperlite.clean

import okhttp3.HttpUrl

/**
 * Turns a URL found on a page into an absolute http(s) URL, or null when it isn't one.
 *
 * Relative URLs are resolved against the page. Credentials, `utm_*` tracking parameters and
 * text fragments (`#:~:text=`) are removed. Values a page's broken script leaves behind, like
 * "undefined", are rejected.
 */
internal class UrlCleaner {

    fun clean(value: String?, pageUrl: HttpUrl): String? = resolve(value, pageUrl)?.toString()

    fun resolve(value: String?, pageUrl: HttpUrl): HttpUrl? {
        val trimmed = value?.trim()
        if (trimmed.isNullOrEmpty() || trimmed in NULLISH_VALUES) {
            return null
        }

        val url = pageUrl.resolve(trimmed) ?: return null
        val builder = url.newBuilder()
            .username("")
            .password("")
            .fragment(url.fragment?.substringBefore(TEXT_FRAGMENT)?.ifEmpty { null })
        url.queryParameterNames
            .filter { it.startsWith(UTM_PREFIX, ignoreCase = true) }
            .forEach(builder::removeAllQueryParameters)

        return builder.build()
    }

    private companion object {
        val NULLISH_VALUES = setOf("undefined", "null")
        const val TEXT_FRAGMENT = ":~:text="
        const val UTM_PREFIX = "utm_"
    }
}
