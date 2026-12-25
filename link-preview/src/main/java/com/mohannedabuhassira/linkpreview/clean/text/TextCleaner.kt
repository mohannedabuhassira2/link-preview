package com.mohannedabuhassira.linkpreview.clean.text

import java.util.Locale

/**
 * Cleans the text rules find: collapses whitespace, and returns null for a value that can't be
 * used, so the next rule is tried.
 */
internal class TextCleaner {
    fun title(value: String): String? =
        condenseWhitespace(value)
            .ifEmpty { null }

    /** Rejects a value that's only dots, which pages leave as a placeholder. */
    fun description(value: String): String? =
        condenseWhitespace(value.replaceFirst(LOCATION_PREFIX, ""))
            .replace(TRAILING_DOTS, ELLIPSIS)
            .takeUnless { text -> text.all { it in DOTS } }

    fun publisher(value: String): String? =
        condenseWhitespace(value)
            .ifEmpty { null }

    /** Rejects a value that starts with "http(s)://" or "www.", or is over [AUTHOR_MAX_LENGTH]. */
    fun author(value: String): String? {
        val text = condenseWhitespace(value)
        if (text.length > AUTHOR_MAX_LENGTH || URL_LIKE.containsMatchIn(text)) {
            return null
        }

        return text.replaceFirst(BY_PREFIX, "")
            .ifEmpty { null }
    }

    /**
     * A two-letter ISO 639 code from [Locale], read from a code like "en", "en-US" or "en_US";
     * three-letter codes are mapped to theirs. Anything else, like "English", is rejected.
     */
    fun lang(value: String): String? {
        val code = condenseWhitespace(value)
            .lowercase()
            .substringBefore('-')
            .substringBefore('_')

        return when (code.length) {
            2 -> code.takeIf { it in Languages.CODES }
            3 -> Languages.BY_ISO3[code]
            else -> null
        }
    }

    private companion object {
        val LOCATION_PREFIX = Regex("^[A-Z$WHITESPACE]+[$WHITESPACE][-—–][$WHITESPACE]")

        /** Runs after whitespace is collapsed, so the only space left before the dots is a plain one. */
        val TRAILING_DOTS = Regex(" ?\\.\\.\\.?\\z")
        const val ELLIPSIS = "…"
        const val DOTS = ".…"

        const val AUTHOR_MAX_LENGTH = 128
        val URL_LIKE = Regex("^(?:https?://|www\\.)", RegexOption.IGNORE_CASE)
        /** Runs after whitespace is collapsed, so a plain space is the only one left. */
        val BY_PREFIX = Regex("^(?:by |@ ?)", RegexOption.IGNORE_CASE)
    }

    /** ISO 639 language codes, as [Locale] reports them. */
    private object Languages {
        val CODES: Set<String> = Locale.getISOLanguages().toSet()
        val BY_ISO3: Map<String, String> = CODES.associateBy { Locale.forLanguageTag(it).isO3Language }
    }
}
