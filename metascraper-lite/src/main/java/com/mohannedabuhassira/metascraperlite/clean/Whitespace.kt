package com.mohannedabuhassira.metascraperlite.clean

/** Unicode whitespace characters, for use inside a regex character class. */
internal object Whitespace {
    const val CLASS_BODY =
        " \\t\\n\\x0B\\f\\r\\u00A0\\u1680\\u2000-\\u200A\\u2028\\u2029\\u202F\\u205F\\u3000\\uFEFF"
}

/** Trims [value], then turns each run of whitespace into one space. */
internal fun condenseWhitespace(value: String): String =
    value.replace(TRIM, "")
        .replace(RUN, " ")

private val TRIM = Regex("^[${Whitespace.CLASS_BODY}]+|[${Whitespace.CLASS_BODY}]+\\z")
private val RUN = Regex("[${Whitespace.CLASS_BODY}]+")
