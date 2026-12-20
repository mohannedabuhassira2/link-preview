package com.mohannedabuhassira.metascraperlite.clean

import java.util.Locale

/**
 * Cleans the text rules find: collapses whitespace, and returns null for a value that can't be
 * used, so the next rule is tried.
 */
internal class TextCleaner {
    fun title(value: String): String? =
        condenseWhitespace(value)
            .ifEmpty { null }

    fun description(value: String): String? =
        condenseWhitespace(value.replaceFirst(LOCATION_PREFIX, ""))
            .replace(TRAILING_DOTS, ELLIPSIS)
            .ifEmpty { null }

    fun publisher(value: String): String? =
        condenseWhitespace(value)
            .ifEmpty { null }

    /** Rejects a value that starts with "http(s)://" or "www.", or is over [AUTHOR_MAX_LENGTH]. */
    fun author(value: String): String? {
        if (value.isEmpty() || value.length > AUTHOR_MAX_LENGTH || URL_LIKE.containsMatchIn(value)) {
            return null
        }

        return condenseWhitespace(value)
            .replaceFirst(BY_PREFIX, "")
            .let(::condenseWhitespace)
            .ifEmpty { null }
    }

    /** A two-letter ISO 639 code from [Locale]; three-letter codes are mapped to theirs. */
    fun lang(value: String): String? {
        val key = condenseWhitespace(value).lowercase()
        if (key.length == 3) {
            return LANGUAGE_BY_ISO3[key]
        }

        return key.take(2)
            .takeIf { it in LANGUAGES }
    }

    private companion object {
        const val WS = Whitespace.CLASS_BODY

        val LOCATION_PREFIX = Regex("^[A-Z$WS]+[$WS][-—–][$WS]")
        val TRAILING_DOTS = Regex("[$WS]?\\.\\.\\.?\\z")
        const val ELLIPSIS = "…"

        /** Java still reports a few languages by their withdrawn codes. */
        val CURRENT_CODES = mapOf("iw" to "he", "in" to "id", "ji" to "yi")

        val LANGUAGES: Set<String> = Locale.getISOLanguages()
            .map { CURRENT_CODES[it] ?: it }
            .toSet()

        val LANGUAGE_BY_ISO3: Map<String, String> = LANGUAGES.associateBy { Locale.forLanguageTag(it).isO3Language }

        const val AUTHOR_MAX_LENGTH = 128
        val URL_LIKE = Regex("^(?:https?://|www\\.)", RegexOption.IGNORE_CASE)
        val BY_PREFIX = Regex("^[$WS]*by[$WS]+|@[$WS]*", RegexOption.IGNORE_CASE)
    }
}
