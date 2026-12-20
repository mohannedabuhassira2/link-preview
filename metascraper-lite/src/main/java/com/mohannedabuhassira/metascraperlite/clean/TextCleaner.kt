package com.mohannedabuhassira.metascraperlite.clean

import java.util.Locale

/**
 * metascraper-helpers' text validators (metascraper-helpers/src/text.js), which every rule's value
 * goes through, as metascraper's `toRule` does. Each returns null where metascraper's returns
 * nothing or an empty string, so the next rule is tried.
 */
internal class TextCleaner(private val smartQuotes: SmartQuotes) {
    fun title(value: String): String? =
        titleize(value)
            .ifEmpty { null }

    fun description(value: String): String? =
        titleize(value.replaceFirst(LOCATION_PREFIX, ""))
            .replace(TRAILING_DOTS, ELLIPSIS)
            .ifEmpty { null }

    fun publisher(value: String): String? =
        condenseWhitespace(value)
            .ifEmpty { null }

    /**
     * Differs: rejects a value that starts with "http(s)://" or "www."; metascraper's `isUrl`
     * rejects one only when the whole value is a URL.
     */
    fun author(value: String): String? {
        if (value.isEmpty() || value.length > AUTHOR_MAX_LENGTH || URL_LIKE.containsMatchIn(value)) {
            return null
        }

        return condenseWhitespace(titleize(value)
            .replaceFirst(BY_PREFIX, ""))
            .ifEmpty { null }
    }

    /**
     * Differs: the ISO 639 codes come from [Locale]; metascraper uses the iso-639-3 package's
     * table, which lists the same 2-letter languages.
     */
    fun lang(value: String): String? {
        val key = condenseWhitespace(value).lowercase()
        if (key.length == 3) {
            return LANGUAGE_BY_ISO3[key]
        }

        return key.take(2)
            .takeIf { it in LANGUAGES }
    }

    private fun titleize(value: String): String =
        smartQuotes.apply(condenseWhitespace(value))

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
