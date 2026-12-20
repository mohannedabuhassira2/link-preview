package com.mohannedabuhassira.metascraperlite.clean

/**
 * Port of metascraper's `smartquotes` helper (metascraper-helpers/src/smartquotes.js).
 *
 * Character classes are spelled out instead of using `\w`, `\b` and `$`, because Android's
 * ICU regex engine makes those Unicode-aware while JavaScript keeps them ASCII-only.
 */
internal class SmartQuotes {
    fun apply(input: String): String =
        replacements.fold(input) { acc, replace -> replace(acc) }

    private val replacements: List<(String) -> String> = listOf(
        rule("'''", "‴"),
        rule("($NON_WORD|^)\"($WORD)", "$1“$2"),
        rule("(“[^“\"]*)\"([^\"]*$END|[^“\"]*“)", "$1”$2"),
        rule("([^0-9])\"", "$1”"),
        rule("''", "″"),
        rule("($NON_WORD|^)'($NON_SPACE)", "$1‘$2"),
        rule("([A-Za-z0-9])'([A-Za-z])", "$1’$2"),
        ::abbreviatedYears,
        rule("((‘[^‘']*)|[A-Za-z])'([^0-9]|$END)", "$1’$3"),
        rule(
            "($NON_BOUNDARY|^)‘(?=([^‘’]*’$BOUNDARY)*" +
                "([^‘’]*$NON_BOUNDARY$NON_WORD[‘’]$BOUNDARY|[^‘’]*$END))",
            "$1’"
        ),
        rule("\"", "″"),
        rule("'", "′")
    )

    private fun rule(pattern: String, replacement: String): (String) -> String {
        val regex = Regex(pattern)
        return { it.replace(regex, replacement) }
    }

    private fun abbreviatedYears(str: String): String {
        val output = StringBuilder()
        var copied = 0
        var index = str.indexOf(LEFT_SINGLE)
        while (index != -1) {
            var resumeAt = index + 1
            if (isAbbreviatedYearStart(str, index)) {
                val match = matchAbbreviatedYear(str, index)
                if (match.matched) {
                    output.append(str, copied, index).append(RIGHT_SINGLE)
                    copied = index + 1
                }
                resumeAt = match.resumeAt
            }
            index = str.indexOf(LEFT_SINGLE, resumeAt)
        }
        return output.append(str, copied, str.length).toString()
    }

    private fun isAbbreviatedYearStart(str: String, index: Int): Boolean =
        str.getOrNull(index + 1).isDigit() && str.getOrNull(index + 2).isDigit()

    private fun matchAbbreviatedYear(str: String, start: Int): YearMatch {
        val yearEnd = start + 1 + ABBREVIATED_YEAR_DIGITS
        val closing = str.indexOf(RIGHT_SINGLE, yearEnd)
        if (closing == -1) return YearMatch(matched = true, resumeAt = str.length)
        if (str.getOrNull(closing + 1).isAsciiLetter()) {
            return YearMatch(matched = true, resumeAt = closing + 2)
        }
        val quote = lastClosingQuoteBefore(str, yearEnd, closing)
        if (quote == -1) return YearMatch(matched = false, resumeAt = closing)
        return YearMatch(matched = true, resumeAt = quote + 2)
    }

    private fun lastClosingQuoteBefore(str: String, from: Int, to: Int): Int {
        var index = str.lastIndexOf(LEFT_SINGLE, to - 1)
        while (index >= from) {
            if (!str.getOrNull(index + 1).isDigit()) return index
            index = str.lastIndexOf(LEFT_SINGLE, index - 1)
        }
        return -1
    }

    private fun Char?.isDigit(): Boolean = this != null && this in '0'..'9'

    private fun Char?.isAsciiLetter(): Boolean =
        this != null && (this in 'a'..'z' || this in 'A'..'Z')

    private class YearMatch(val matched: Boolean, val resumeAt: Int)

    private companion object {
        const val LEFT_SINGLE = '‘'
        const val RIGHT_SINGLE = '’'
        const val ABBREVIATED_YEAR_DIGITS = 2

        const val WORD = "[A-Za-z0-9_]"
        const val NON_WORD = "[^A-Za-z0-9_]"
        const val BOUNDARY = "(?:(?<=$WORD)(?!$WORD)|(?<!$WORD)(?=$WORD))"
        const val NON_BOUNDARY = "(?:(?<=$WORD)(?=$WORD)|(?<!$WORD)(?!$WORD))"
        const val NON_SPACE = "[^${Whitespace.CLASS_BODY}]"
        const val END = "\\z"
    }
}
